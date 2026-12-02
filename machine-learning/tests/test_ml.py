from fastapi.testclient import TestClient
from features import make_features
from serve import app, get_model
from train_model import train


def test_features_respeitam_ausencia_localizacao():
    x = make_features(["arte"], "Aracaju", {"categoryId": "arte", "city": "Aracaju", "price": 0})
    assert x[0] == 1 and x[1] == 1 and x[2] == 1
    assert x[4] == 0 and x[5] == 0


def test_treino_e_inferencia_sinteticos():
    result = train()
    get_model.cache_clear()
    assert result["dataset"] == "SOMENTE_DADOS_SINTETICOS"
    client = TestClient(app)
    health = client.get("/health")
    assert health.status_code == 200 and health.json()["status"] == "ready"
    data = client.post("/predict", json={
        "userInterests": ["arte"], "city": "Aracaju", "candidateEvents": [
            {"id": "a", "categoryId": "arte", "city": "Aracaju", "price": 0},
            {"id": "b", "categoryId": "danca", "city": "Lagarto", "price": 50},
        ],
    })
    assert data.status_code == 200
    body = data.json()
    assert body["modelVersion"].startswith("synthetic-")
    assert len(body["scores"]) == 2
    assert 0 <= body["scores"][0]["probability"] <= 1
    assert body["scores"][0]["probability"] > body["scores"][1]["probability"]


def test_entrada_invalida_rejeitada():
    client = TestClient(app)
    assert client.post("/predict", json={"userInterests": [], "city": "Aracaju",
        "candidateEvents": [{"id": "a", "categoryId": "arte", "price": -3}]}).status_code == 422
