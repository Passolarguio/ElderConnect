"""Treino experimental: SOMENTE exemplos sintéticos, não dados de pessoas reais.

O relatório de métricas mede APENAS generalização sobre rótulos sintéticos gerados
pela mesma regra; não representa desempenho do ElderConnect em uso real.
"""
import json
import math
from pathlib import Path

import joblib
import numpy as np
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import accuracy_score, f1_score, precision_score, recall_score
from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import StandardScaler

from features import FEATURE_NAMES, make_features

MODEL_VERSION = "synthetic-logreg-v0"
BASE = Path(__file__).resolve().parent
OUT = BASE / "models"
CATEGORIES = ["musica", "danca", "bem-estar", "caminhada", "arte", "cultura", "gastronomia", "tecnologia", "leitura", "jardinagem"]
CITIES = ["Aracaju", "Itabaiana", "Lagarto", "Estância", "São Cristóvão"]


def synthetic_data(n=4500, seed=42):
    rng = np.random.default_rng(seed)
    features, labels = [], []
    for _ in range(n):
        interests = list(rng.choice(CATEGORIES, size=int(rng.integers(1, 5)), replace=False))
        city = str(rng.choice(CITIES))
        event = {
            "categoryId": str(rng.choice(CATEGORIES)),
            "city": str(rng.choice(CITIES)),
            "price": float(rng.choice([0, 0, 0, 10, 20, 45, 80])),
            "distanceKm": None if rng.random() < .45 else float(rng.uniform(0, 100)),
        }
        row = make_features(interests, city, event)
        # Comportamento HIPOTÉTICO, escolhido para demonstrar a tubulação de ML.
        logit = -1.4 + 2.5*row[0] + 1.05*row[1] + .35*row[2] \
                - .75*row[3] - .9*row[4]*row[5]
        probability = 1.0 / (1.0 + math.exp(-logit))
        label = int(rng.random() < probability)
        features.append(row)
        labels.append(label)
    return np.asarray(features, dtype=float), np.asarray(labels, dtype=int)


def train():
    X, y = synthetic_data()
    X_train, X_test, y_train, y_test = train_test_split(
        X, y, test_size=.2, stratify=y, random_state=42)
    pipeline = Pipeline([
        ("scale", StandardScaler()),
        ("classifier", LogisticRegression(max_iter=1000, random_state=42)),
    ])
    pipeline.fit(X_train, y_train)
    predicted = pipeline.predict(X_test)
    metrics = {
        "dataset": "SOMENTE_DADOS_SINTETICOS",
        "modelVersion": MODEL_VERSION,
        "samples": len(X),
        "train_samples": len(X_train),
        "test_samples": len(X_test),
        "positive_rate": round(float(y.mean()), 4),
        "synthetic_test_accuracy": round(float(accuracy_score(y_test, predicted)), 4),
        "synthetic_test_precision": round(float(precision_score(y_test, predicted, zero_division=0)), 4),
        "synthetic_test_recall": round(float(recall_score(y_test, predicted, zero_division=0)), 4),
        "synthetic_test_f1": round(float(f1_score(y_test, predicted, zero_division=0)), 4),
        "warning": "Métricas em rótulos simulados NÃO demonstram qualidade com usuários reais.",
    }
    OUT.mkdir(exist_ok=True)
    joblib.dump({"pipeline": pipeline, "feature_names": FEATURE_NAMES,
                 "model_version": MODEL_VERSION, "dataset": "synthetic"}, OUT / "model.joblib")
    (OUT / "training_report.json").write_text(json.dumps(metrics, indent=2, ensure_ascii=False), encoding="utf-8")
    print(json.dumps(metrics, indent=2, ensure_ascii=False))
    return metrics


if __name__ == "__main__":
    train()
