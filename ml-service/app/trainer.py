"""Treinamento do modelo de classificacao de nivel de competencia (base do RF02).

Os dados sao sinteticos (nao ha dataset real no escopo da AF). O foco desta parte e o
fluxo assincrono de treinamento e seu acompanhamento, nao a qualidade do modelo.
"""
import time
from pathlib import Path
from typing import Callable

import joblib
import numpy as np
from sklearn.ensemble import RandomForestClassifier
from sklearn.model_selection import train_test_split

LEVELS = ["INICIANTE", "INTERMEDIARIO", "AVANCADO"]

ProgressCallback = Callable[[int, str], None]


def generate_dataset(n: int = 1500, seed: int = 42):
    """Features: nota media em avaliacoes (0-10), horas de estudo/mes, anos de experiencia."""
    rng = np.random.default_rng(seed)
    score = rng.uniform(0, 10, n)
    hours = rng.uniform(0, 60, n)
    years = rng.uniform(0, 15, n)
    index = 0.5 * score + 0.03 * hours + 0.15 * years + rng.normal(0, 0.4, n)
    labels = np.digitize(index, bins=[3.0, 5.5])  # 0, 1 ou 2
    X = np.column_stack([score, hours, years])
    return X, labels


def train_model(
    request_id: str,
    models_dir: str,
    on_progress: ProgressCallback,
    step_delay: float = 0.0,
):
    """Treina, avalia e salva o modelo. Retorna (caminho_do_arquivo, acuracia)."""

    def step(percent: int, message: str):
        on_progress(percent, message)
        if step_delay > 0:
            time.sleep(step_delay)

    step(15, "Gerando e preparando o conjunto de dados")
    X, y = generate_dataset()
    X_train, X_test, y_train, y_test = train_test_split(X, y, test_size=0.2, random_state=42, stratify=y)

    step(40, "Treinando o modelo (RandomForest)")
    model = RandomForestClassifier(n_estimators=150, random_state=42, n_jobs=1)
    model.fit(X_train, y_train)

    step(75, "Avaliando o modelo")
    accuracy = float(round(model.score(X_test, y_test), 4))

    step(90, "Salvando o modelo")
    Path(models_dir).mkdir(parents=True, exist_ok=True)
    path = Path(models_dir) / f"{request_id}.joblib"
    joblib.dump({"model": model, "levels": LEVELS, "accuracy": accuracy}, path)

    return str(path), accuracy
