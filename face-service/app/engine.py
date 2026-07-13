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
        self.detector = cv2.FaceDetectorYN.create(str(detector_path), "", (320, 320), 0.85, 0.3, 5000)
        self.recognizer = cv2.FaceRecognizerSF.create(str(recognizer_path), "")
        self.min_blur = float(os.environ.get("FACE_MIN_BLUR_VARIANCE", "60"))
        self.min_face_pixels = int(os.environ.get("FACE_MIN_FACE_PIXELS", "80"))
        self.liveness_region_change = float(os.environ.get("FACE_LIVENESS_REGION_CHANGE", "5.0"))
        self.liveness_turn_change = float(os.environ.get("FACE_LIVENESS_TURN_CHANGE", "0.035"))

    def decode(self, content: bytes) -> np.ndarray:
        image = cv2.imdecode(np.frombuffer(content, np.uint8), cv2.IMREAD_COLOR)
        if image is None:
            raise FaceProcessingError("invalid_image")
        return image

    def extract(self, content: bytes) -> ExtractedFace:
        image = self.decode(content)
        height, width = image.shape[:2]
        self.detector.setInputSize((width, height))
        _, faces = self.detector.detect(image)
        count = 0 if faces is None else len(faces)
        if count != 1:
            raise FaceProcessingError("no_face" if count == 0 else "multiple_faces", count)
        face = faces[0]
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
        if len(contents) < 3 or len(contents) > 8:
            raise FaceProcessingError("invalid_frame_count")
        images = [self.decode(content) for content in contents]
        extracted = [self.extract(content) for content in contents]
        observations = [self._observation(image) for image in images]
        centers = [item[0] for item in observations]
        regions = [item[1] for item in observations]
        horizontal_change = centers[-1] - centers[0]
        if action == "TURN_LEFT":
            passed = horizontal_change < -self.liveness_turn_change
        elif action == "TURN_RIGHT":
            passed = horizontal_change > self.liveness_turn_change
        elif action == "BLINK":
            passed = self._region_variation(regions, 0.18, 0.48) >= self.liveness_region_change
        elif action == "OPEN_MOUTH":
            passed = self._region_variation(regions, 0.58, 0.88) >= self.liveness_region_change
        else:
            passed = False
        return LivenessResult(passed, extracted[-1], None if passed else "liveness_action_not_detected")

    def _observation(self, image: np.ndarray) -> tuple[float, np.ndarray]:
        height, width = image.shape[:2]
        self.detector.setInputSize((width, height))
        _, faces = self.detector.detect(image)
        count = 0 if faces is None else len(faces)
        if count != 1:
            raise FaceProcessingError("no_face" if count == 0 else "multiple_faces", count)
        x, y, w, h = [int(value) for value in faces[0][:4]]
        x, y = max(0, x), max(0, y)
        crop = image[y:min(height, y + h), x:min(width, x + w)]
        if crop.size == 0:
            raise FaceProcessingError("image_quality_too_low", 1)
        gray = cv2.resize(cv2.cvtColor(crop, cv2.COLOR_BGR2GRAY), (96, 96))
        return (x + w / 2) / width, gray

    @staticmethod
    def _region_variation(regions: list[np.ndarray], start: float, end: float) -> float:
        top, bottom = int(96 * start), int(96 * end)
        reference = regions[0][top:bottom]
        return max(float(np.mean(cv2.absdiff(reference, region[top:bottom]))) for region in regions[1:])

    @staticmethod
    def cosine(left: list[float], right: list[float]) -> float:
        a, b = np.asarray(left, dtype=np.float32), np.asarray(right, dtype=np.float32)
        if a.shape != b.shape or a.size == 0:
            raise FaceProcessingError("embedding_shape_mismatch", 1, True)
        return float(np.dot(a, b) / (np.linalg.norm(a) * np.linalg.norm(b)))
