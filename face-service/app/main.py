import json
import os
from functools import lru_cache

from fastapi import FastAPI, File, Form, UploadFile
from pydantic import BaseModel

from .engine import FaceEngine, FaceProcessingError

app = FastAPI(title="HD Lab Face Service", version="1.0.0")


class FaceResult(BaseModel):
    detectedFaceCount: int
    qualityPassed: bool
    similarityScore: float | None = None
    matched: bool = False
    livenessPassed: bool = False
    failureReason: str | None = None
    embedding: list[float] | None = None
    modelName: str = "SFace"
    modelVersion: str = "2021dec"


@lru_cache
def engine() -> FaceEngine:
    return FaceEngine()


@app.get("/health")
def health():
    try:
        engine()
        return {"status": "UP", "modelsLoaded": True}
    except RuntimeError as exc:
        return {"status": "DOWN", "modelsLoaded": False, "reason": str(exc)}


@app.post("/extract", response_model=FaceResult)
async def extract(image: UploadFile = File(...)):
    try:
        result = engine().extract(await image.read())
        return FaceResult(detectedFaceCount=result.detected_face_count, qualityPassed=result.quality_passed,
                          embedding=result.embedding)
    except FaceProcessingError as exc:
        return FaceResult(detectedFaceCount=exc.face_count, qualityPassed=exc.quality_passed, failureReason=exc.reason)


@app.post("/verify", response_model=FaceResult)
async def verify(image: UploadFile = File(...), referenceEmbedding: str = Form(...),
                 threshold: float = Form(default=0.363)):
    try:
        result = engine().extract(await image.read())
        score = engine().cosine(result.embedding, json.loads(referenceEmbedding))
        matched = score >= threshold
        return FaceResult(detectedFaceCount=1, qualityPassed=True, similarityScore=score, matched=matched,
                          failureReason=None if matched else "similarity_below_threshold")
    except (FaceProcessingError, ValueError, json.JSONDecodeError) as exc:
        if isinstance(exc, FaceProcessingError):
            return FaceResult(detectedFaceCount=exc.face_count, qualityPassed=exc.quality_passed, failureReason=exc.reason)
        return FaceResult(detectedFaceCount=0, qualityPassed=False, failureReason="invalid_reference_embedding")


@app.post("/verify-liveness", response_model=FaceResult)
async def verify_liveness(frames: list[UploadFile] = File(...), referenceEmbedding: str = Form(...),
                          action: str = Form(...), threshold: float = Form(default=0.363)):
    try:
        liveness = engine().verify_liveness([await frame.read() for frame in frames], action)
        if not liveness.passed:
            return FaceResult(detectedFaceCount=1, qualityPassed=True, livenessPassed=False,
                              failureReason=liveness.failure_reason)
        score = engine().cosine(liveness.extracted.embedding, json.loads(referenceEmbedding))
        matched = score >= threshold
        return FaceResult(detectedFaceCount=1, qualityPassed=True, similarityScore=score, matched=matched,
                          livenessPassed=True, failureReason=None if matched else "similarity_below_threshold")
    except (FaceProcessingError, ValueError, json.JSONDecodeError) as exc:
        if isinstance(exc, FaceProcessingError):
            return FaceResult(detectedFaceCount=exc.face_count, qualityPassed=exc.quality_passed,
                              failureReason=exc.reason)
        return FaceResult(detectedFaceCount=0, qualityPassed=False, failureReason="invalid_reference_embedding")
