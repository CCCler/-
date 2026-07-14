import json
import os
from dataclasses import dataclass
from pathlib import Path

import cv2
import numpy as np


class FaceProcessingError(Exception):
    def __init__(self, reason: str, face_count: int = 0, quality_passed: bool = False):
        super().__init__(reason)
        self.reason, self.face_count, self.quality_passed = reason, face_count, quality_passed


@dataclass
class ExtractedFace:
    detected_face_count: int
    quality_passed: bool
    embedding: list[float]


@dataclass
class LivenessResult:
    passed: bool
    extracted: ExtractedFace
    failure_reason: str | None = None


class FaceEngine:
    def __init__(self):
        detector_path = Path(os.environ.get("FACE_DETECTOR_MODEL", "models/face_detection_yunet_2023mar.onnx"))
        recognizer_path = Path(os.environ.get("FACE_RECOGNIZER_MODEL", "models/face_recognition_sface_2021dec.onnx"))
        if not detector_path.is_file() or not recognizer_path.is_file():
            raise RuntimeError("face model files are missing")
        self.detector_score = float(os.environ.get("FACE_DETECTOR_SCORE_THRESHOLD", "0.90"))
        self.detector = cv2.FaceDetectorYN.create(str(detector_path), "", (320, 320), self.detector_score, 0.3, 5000)
        self.recognizer = cv2.FaceRecognizerSF.create(str(recognizer_path), "")
        self.min_blur = float(os.environ.get("FACE_MIN_BLUR_VARIANCE", "60"))
        self.min_face_pixels = int(os.environ.get("FACE_MIN_FACE_PIXELS", "80"))
        self.liveness_region_change = float(os.environ.get("FACE_LIVENESS_REGION_CHANGE", "5.0"))
        self.liveness_turn_change = float(os.environ.get("FACE_LIVENESS_TURN_CHANGE", "0.12"))
        self.secondary_face_area_ratio = float(os.environ.get("FACE_SECONDARY_FACE_AREA_RATIO", "0.35"))

    def decode(self, content: bytes) -> np.ndarray:
        image = cv2.imdecode(np.frombuffer(content, np.uint8), cv2.IMREAD_COLOR)
        if image is None:
            raise FaceProcessingError("invalid_image")
        return image

    def extract(self, content: bytes) -> ExtractedFace:
        image = self.decode(content)
        face = self._primary_face(image)
        return self._extract_from_image(image, face)

    def _extract_from_image(self, image: np.ndarray, face: np.ndarray) -> ExtractedFace:
        if min(face[2], face[3]) < self.min_face_pixels:
            raise FaceProcessingError("face_too_small", 1)
        x, y, w, h = [max(0, int(v)) for v in face[:4]]
        crop = image[y:y + h, x:x + w]
        if crop.size == 0 or cv2.Laplacian(cv2.cvtColor(crop, cv2.COLOR_BGR2GRAY), cv2.CV_64F).var() < self.min_blur:
            raise FaceProcessingError("image_quality_too_low", 1)
        aligned = self.recognizer.alignCrop(image, face)
        feature = self.recognizer.feature(aligned).flatten().astype(float)
        norm = np.linalg.norm(feature)
        if norm == 0:
            raise FaceProcessingError("feature_extraction_failed", 1, True)
        return ExtractedFace(1, True, (feature / norm).tolist())

    def verify_liveness(self, contents: list[bytes], action: str) -> LivenessResult:
        if len(contents) < 6 or len(contents) > 12:
            raise FaceProcessingError("invalid_frame_count")
        images = [self.decode(content) for content in contents]
        observations = [self._observation(image) for image in images]
        baseline_count = 2
        nose_offsets = [item[0] for item in observations]
        regions = [item[1] for item in observations]
        baseline_nose = float(np.mean(nose_offsets[:baseline_count]))
        action_noses = nose_offsets[baseline_count:]
        if action == "TURN_LEFT":
            passed = max(action_noses) - baseline_nose >= self.liveness_turn_change
        elif action == "TURN_RIGHT":
            passed = baseline_nose - min(action_noses) >= self.liveness_turn_change
        elif action == "BLINK":
            passed = self._region_variation(regions, baseline_count, 0.18, 0.48) >= self.liveness_region_change
        elif action == "OPEN_MOUTH":
            passed = self._region_variation(regions, baseline_count, 0.58, 0.88) >= self.liveness_region_change
        else:
            passed = False
        failure_reasons = {"BLINK":"blink_not_detected","TURN_LEFT":"turn_left_not_detected",
                           "TURN_RIGHT":"turn_right_not_detected","OPEN_MOUTH":"mouth_open_not_detected"}
        best_index = max(range(baseline_count, len(observations)), key=lambda index: observations[index][2])
        extracted = self._extract_from_image(images[best_index], observations[best_index][3])
        return LivenessResult(passed, extracted, None if passed else failure_reasons.get(action,"liveness_action_not_detected"))

    def _observation(self, image: np.ndarray) -> tuple[float, np.ndarray, float, np.ndarray]:
        face = self._primary_face(image)
        height, width = image.shape[:2]
        x, y, w, h = [int(value) for value in face[:4]]
        x, y = max(0, x), max(0, y)
        crop = image[y:min(height, y + h), x:min(width, x + w)]
        if crop.size == 0:
            raise FaceProcessingError("image_quality_too_low", 1)
        crop_gray = cv2.cvtColor(crop, cv2.COLOR_BGR2GRAY)
        gray = cv2.resize(crop_gray, (96, 96))
        right_eye=np.asarray(face[4:6],dtype=np.float32);left_eye=np.asarray(face[6:8],dtype=np.float32)
        nose=np.asarray(face[8:10],dtype=np.float32);eye_midpoint=(right_eye+left_eye)/2
        eye_distance=max(float(np.linalg.norm(left_eye-right_eye)),1.0)
        nose_offset=float((nose[0]-eye_midpoint[0])/eye_distance)
        blur=float(cv2.Laplacian(crop_gray,cv2.CV_64F).var())
        return nose_offset,gray,blur,face

    def _primary_face(self,image:np.ndarray)->np.ndarray:
        height,width=image.shape[:2]
        self.detector.setInputSize((width,height));_,faces=self.detector.detect(image)
        if faces is None or len(faces)==0:raise FaceProcessingError("no_face",0)
        candidates=[]
        for face in faces:
            x,y,w,h=face[:4];center_x=(x+w/2)/width;center_y=(y+h/2)/height
            if .12<=center_x<=.88 and .08<=center_y<=.92:candidates.append(face)
        if not candidates:raise FaceProcessingError("face_outside_guide",len(faces))
        candidates.sort(key=lambda face:float(face[2]*face[3]),reverse=True)
        primary=candidates[0];primary_area=float(primary[2]*primary[3])
        significant=[face for face in candidates if float(face[2]*face[3])>=primary_area*self.secondary_face_area_ratio]
        if len(significant)>1:raise FaceProcessingError("multiple_faces",len(significant))
        return primary

    @staticmethod
    def _region_variation(regions: list[np.ndarray], baseline_count:int, start: float, end: float) -> float:
        top, bottom = int(96 * start), int(96 * end)
        reference=np.mean([region[top:bottom].astype(np.float32) for region in regions[:baseline_count]],axis=0)
        return max(float(np.mean(np.abs(reference-region[top:bottom].astype(np.float32)))) for region in regions[baseline_count:])

    @staticmethod
    def cosine(left: list[float], right: list[float]) -> float:
        a, b = np.asarray(left, dtype=np.float32), np.asarray(right, dtype=np.float32)
        if a.shape != b.shape or a.size == 0:
            raise FaceProcessingError("embedding_shape_mismatch", 1, True)
        return float(np.dot(a, b) / (np.linalg.norm(a) * np.linalg.norm(b)))
