from fastapi.testclient import TestClient

from app.engine import ExtractedFace, FaceProcessingError, LivenessResult
from app.main import app, engine


class FakeEngine:
    def extract(self, content):
        return ExtractedFace(1, True, [1.0, 0.0])
    def cosine(self, left, right):
        return 1.0 if left == right else 0.0
    def verify_liveness(self, contents, action):
        return LivenessResult(action == "BLINK", self.extract(contents[-1]),
                              None if action == "BLINK" else "liveness_action_not_detected")


client = TestClient(app)


def test_extract_returns_embedding(monkeypatch):
    monkeypatch.setattr("app.main.engine", lambda: FakeEngine())
    response = client.post("/extract", files={"image": ("face.jpg", b"jpeg", "image/jpeg")})
    assert response.status_code == 200
    assert response.json()["embedding"] == [1.0, 0.0]


def test_verify_matches_reference(monkeypatch):
    monkeypatch.setattr("app.main.engine", lambda: FakeEngine())
    response = client.post("/verify", data={"referenceEmbedding": "[1.0,0.0]", "threshold": "0.5"},
                           files={"image": ("face.jpg", b"jpeg", "image/jpeg")})
    assert response.json()["matched"] is True


def test_verify_rejects_different_reference(monkeypatch):
    monkeypatch.setattr("app.main.engine", lambda: FakeEngine())
    response = client.post("/verify", data={"referenceEmbedding": "[0.0,1.0]", "threshold": "0.5"},
                           files={"image": ("face.jpg", b"jpeg", "image/jpeg")})
    assert response.json()["failureReason"] == "similarity_below_threshold"


def test_liveness_runs_before_face_comparison(monkeypatch):
    monkeypatch.setattr("app.main.engine", lambda: FakeEngine())
    files = [("frames", (f"frame-{index}.jpg", b"jpeg", "image/jpeg")) for index in range(6)]
    response = client.post("/verify-liveness",
                           data={"referenceEmbedding": "[1.0,0.0]", "threshold": "0.5", "action": "BLINK"},
                           files=files)
    assert response.json()["livenessPassed"] is True
    assert response.json()["matched"] is True


def test_failed_liveness_does_not_match(monkeypatch):
    monkeypatch.setattr("app.main.engine", lambda: FakeEngine())
    files = [("frames", (f"frame-{index}.jpg", b"jpeg", "image/jpeg")) for index in range(6)]
    response = client.post("/verify-liveness",
                           data={"referenceEmbedding": "[1.0,0.0]", "action": "TURN_LEFT"}, files=files)
    assert response.json()["livenessPassed"] is False
    assert response.json()["matched"] is False


def test_multiple_faces_are_reported(monkeypatch):
    class MultipleFaceEngine(FakeEngine):
        def verify_liveness(self, contents, action):
            raise FaceProcessingError("multiple_faces", 2)
    monkeypatch.setattr("app.main.engine", lambda: MultipleFaceEngine())
    files = [("frames", (f"frame-{index}.jpg", b"jpeg", "image/jpeg")) for index in range(6)]
    response = client.post("/verify-liveness",
                           data={"referenceEmbedding": "[1.0,0.0]", "action": "BLINK"}, files=files)
    assert response.json()["detectedFaceCount"] == 2
    assert response.json()["failureReason"] == "multiple_faces"
