"""API de inferência experimental para o Spring Boot (não pública na internet)."""
from functools import lru_cache
from pathlib import Path

import joblib
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

from features import FEATURE_NAMES, make_features

MODEL_PATH = Path(__file__).resolve().parent / "models" / "model.joblib"
app = FastAPI(title="ElderConnect ML experimental", version="0.1.0")


class CandidateEvent(BaseModel):
    id: str = Field(min_length=1, max_length=70)
    categoryId: str = Field(min_length=1, max_length=64)
    city: str = Field(default="", max_length=100)
    price: float = Field(default=0, ge=0, le=99999999.99)
    distanceKm: float | None = Field(default=None, ge=0, le=10000)


class PredictionInput(BaseModel):
    userInterests: list[str] = Field(default_factory=list, max_length=30)
    city: str = Field(default="", max_length=100)
    candidateEvents: list[CandidateEvent] = Field(default_factory=list, max_length=100)


@lru_cache(maxsize=1)
def get_model():
    if not MODEL_PATH.is_file():
        raise FileNotFoundError("Modelo ausente. Rode: python train_model.py")
    data = joblib.load(MODEL_PATH)  # Somente artefatos GERADOS LOCALMENTE por código confiável.
    if data.get("feature_names") != FEATURE_NAMES or data.get("dataset") != "synthetic":
        raise ValueError("Modelo ou esquema incompatível com a versão experimental")
    return data


@app.get("/health")
def health():
    try:
        data = get_model()
        return {"status": "ready", "modelVersion": data["model_version"], "trainingData": "synthetic"}
    except (FileNotFoundError, ValueError):
        return {"status": "missing_model", "modelVersion": "unavailable"}


@app.post("/predict")
def predict(payload: PredictionInput):
    try:
        data = get_model()
    except (FileNotFoundError, ValueError) as exc:
        raise HTTPException(status_code=503, detail=str(exc)) from exc
    rows = [make_features(payload.userInterests, payload.city, e.model_dump()) for e in payload.candidateEvents]
    if not rows:
        return {"modelVersion": data["model_version"], "scores": []}
    probs = data["pipeline"].predict_proba(rows)[:, 1]
    return {
        "modelVersion": data["model_version"],
        "scores": [{"eventId": e.id, "probability": round(float(p), 6)}
                   for e, p in zip(payload.candidateEvents, probs)],
    }
