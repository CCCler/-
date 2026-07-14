import numpy as np
import pytest

from app.engine import ExtractedFace, FaceEngine, FaceProcessingError


class FakeDetector:
    def __init__(self, faces):
        self.faces = np.asarray(faces, dtype=np.float32)
    def setInputSize(self, size):
        self.size = size
    def detect(self, image):
        return None, self.faces


def face(x, y, width, height, score=.99):
    return [x, y, width, height, x+30, y+30, x+70, y+30, x+50, y+50,
            x+35, y+70, x+65, y+70, score]


def test_tiny_background_detection_is_not_treated_as_second_face():
    engine=FaceEngine.__new__(FaceEngine);engine.secondary_face_area_ratio=.35
    engine.detector=FakeDetector([face(120,60,180,180),face(10,10,35,35)])
    selected=engine._primary_face(np.zeros((360,480,3),dtype=np.uint8))
    assert selected[2] == 180


def test_two_significant_faces_are_rejected():
    engine=FaceEngine.__new__(FaceEngine);engine.secondary_face_area_ratio=.35
    engine.detector=FakeDetector([face(80,60,150,150),face(260,80,120,120)])
    with pytest.raises(FaceProcessingError,match="multiple_faces"):
        engine._primary_face(np.zeros((360,480,3),dtype=np.uint8))


def test_turn_uses_nose_landmark_change_after_two_baseline_frames():
    engine=FaceEngine.__new__(FaceEngine);engine.liveness_turn_change=.12;engine.liveness_region_change=5
    neutral=np.zeros((96,96),dtype=np.uint8)
    offsets=[0,0,.02,.08,.14,.18]
    engine.decode=lambda content: content
    engine._observation=lambda image:(offsets[image],neutral,100.0,np.zeros(15))
    engine._extract_from_image=lambda image,face:ExtractedFace(1,True,[1.0,0.0])
    result=engine.verify_liveness(list(range(6)),"TURN_LEFT")
    assert result.passed is True


def test_action_specific_failure_reason_is_returned():
    engine=FaceEngine.__new__(FaceEngine);engine.liveness_turn_change=.12;engine.liveness_region_change=5
    neutral=np.zeros((96,96),dtype=np.uint8)
    engine.decode=lambda content: content
    engine._observation=lambda image:(0.0,neutral,100.0,np.zeros(15))
    engine._extract_from_image=lambda image,face:ExtractedFace(1,True,[1.0,0.0])
    result=engine.verify_liveness(list(range(6)),"OPEN_MOUTH")
    assert result.passed is False
    assert result.failure_reason == "mouth_open_not_detected"
