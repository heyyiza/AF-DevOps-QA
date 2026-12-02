"""Classificacao em tempo real do nivel de competencia (RF02) - desenhada para o RNF01.

Decisoes de desempenho (p95 <= 2 s com 300 usuarios simultaneos):
  * o modelo fica em MEMORIA (nada de ler arquivo a cada requisicao);
  * a verificacao de "ha modelo mais novo?" e feita no maximo a cada `reload_seconds`;
  * a inferencia e curta (RandomForest, 1 amostra) e roda no threadpool do FastAPI (endpoint `def`),
    sem bloquear o event loop;
  * se nao existir nenhum modelo treinado, treina um modelo padrao UMA vez no startup,
    assim a classificacao funciona mesmo antes de qualquer treinamento solicitado (RF05).
"""
import logging
import threading
import time
from dataclasses import dataclass
from pathlib import Path

import joblib
import numpy as np

from .settings import MODEL_STRATEGY, MODEL_VERSION

from .trainer import LEVELS, train_model

log = logging.getLogger("ml.classifier")

DEFAULT_MODEL_ID = "modelo-padrao"


@dataclass(frozen=True)
class Prediction:
    nivel: str
    confianca: float
    probabilidades: dict[str, float]
    modelo: str


class ModelRegistry:
    """Mantem em memoria o modelo mais recente salvo em `models_dir` (*.joblib)."""

    def __init__(self, models_dir: str, reload_seconds: float = 5.0):
        self._dir = Path(models_dir)
        self._reload_seconds = reload_seconds
        self._lock = threading.Lock()
        self._bundle: dict | None = None
        self._name: str | None = None
        self._mtime: float = 0.0
        self._last_check: float = 0.0

    # ------------------------------------------------------------------ carga
    def _latest_file(self) -> Path | None:
        if not self._dir.exists():
            return None
        files = list(self._dir.glob("*.joblib"))
        return max(files, key=lambda f: f.stat().st_mtime) if files else None

    def _refresh(self, force: bool = False) -> None:
        now = time.monotonic()
        if not force and self._bundle is not None and now - self._last_check < self._reload_seconds:
            return
        with self._lock:
            self._last_check = now
            latest = self._latest_file()
            if latest is None:
                return
            mtime = latest.stat().st_mtime
            if self._bundle is not None and latest.stem == self._name and mtime == self._mtime:
                return
            try:
                self._bundle = joblib.load(latest)
                self._name, self._mtime = latest.stem, mtime
                log.info("Modelo carregado em memoria: %s", latest.name)
            except Exception as exc:  # noqa: BLE001 - arquivo pode estar sendo gravado; mantem o anterior
                log.warning("Nao foi possivel carregar %s (%s); mantendo o modelo atual", latest.name, exc)

    def warm_up(self) -> None:
        """Carrega o modelo mais recente; se nao houver nenhum, treina um padrao (sem pausas)."""
        self._refresh(force=True)
        if self._bundle is None:
            log.info("Nenhum modelo encontrado; treinando o modelo padrao")
            train_model(DEFAULT_MODEL_ID, str(self._dir), lambda *_: None, 0.0)
            self._refresh(force=True)

    @property
    def ready(self) -> bool:
        return self._bundle is not None

    @property
    def model_name(self) -> str | None:
        return self._name

    # ---------------------------------------------------------------- inferencia
    def predict(self, nota_media: float, horas_estudo_mes: float, anos_experiencia: float) -> Prediction:
        self._refresh()
        bundle, name = self._bundle, self._name
        if bundle is None:
            raise RuntimeError("Nenhum modelo disponivel")
        model, levels = bundle["model"], bundle.get("levels", LEVELS)
        x = np.array([[nota_media, horas_estudo_mes, anos_experiencia]], dtype=float)
        proba = model.predict_proba(x)[0]
        classes = [int(c) for c in model.classes_]
        by_level = {levels[c]: float(round(p, 4)) for c, p in zip(classes, proba)}
        best = max(by_level, key=by_level.get)
        return Prediction(best, by_level[best], by_level, name or "desconhecido")


class ClassifierStrategy:
    def predict(self, payload: dict) -> dict:
        raise NotImplementedError

class ClassifierV1(ClassifierStrategy):
    def predict(self, payload: dict) -> dict:
        # Lógica atual v1
        return {
            "trilha": "Fundamentos de IA e Dados",
            "model_version": MODEL_VERSION
        }

class ClassifierV2(ClassifierStrategy):
    def predict(self, payload: dict) -> dict:
        # Evolução independente v2 (ex.: novo algoritmo ML)
        return {
            "trilha": "Arquitetura Cloud & MLOps Avançado",
            "model_version": MODEL_VERSION
        }

def get_classifier() -> ClassifierStrategy:
    if MODEL_STRATEGY == "v2":
        return ClassifierV2()
    return ClassifierV1()
