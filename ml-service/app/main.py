import asyncio
import logging
import time
from contextlib import asynccontextmanager
from pathlib import Path

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

from . import settings
from .classifier import ModelRegistry
from .messaging import MessageBus

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s %(message)s")

bus = MessageBus()
registry = ModelRegistry(settings.MODELS_DIR)


@asynccontextmanager
async def lifespan(_: FastAPI):
    await bus.start()
    try:
        # Aquece o modelo antes de aceitar trafego (RNF01); falha aqui nao derruba o servico.
        await asyncio.to_thread(registry.warm_up)
    except Exception:  # noqa: BLE001
        logging.getLogger("ml.main").exception("Falha ao aquecer o modelo de classificacao")
    yield
    await bus.stop()


app = FastAPI(title="TrilhaIA - ml-service", version="1.0.0", lifespan=lifespan)


@app.get("/health")
async def health():
    """UP quando a API responde. 'consumer' indica se a fila de treinamentos esta sendo consumida."""
    return {"status": "UP", "consumer": bus.connected}


@app.get("/modelos")
async def modelos():
    """Lista os modelos ja treinados (arquivos salvos)."""
    path = Path(settings.MODELS_DIR)
    files = sorted(path.glob("*.joblib")) if path.exists() else []
    return [{"requestId": f.stem, "arquivo": f.name} for f in files]


class ClassificacaoRequest(BaseModel):
    """Features do colaborador (as mesmas usadas no treino)."""
    nota_media: float = Field(ge=0, le=10, description="Nota media nas avaliacoes (0-10)")
    horas_estudo_mes: float = Field(ge=0, le=300, description="Horas de estudo por mes")
    anos_experiencia: float = Field(ge=0, le=60, description="Anos de experiencia")


class ClassificacaoResponse(BaseModel):
    nivel: str
    confianca: float
    probabilidades: dict[str, float]
    modelo: str
    latencia_ms: float


@app.post("/classificar", response_model=ClassificacaoResponse)
def classificar(body: ClassificacaoRequest):
    """RF02 - classifica o nivel de competencia. Resposta sincrona (RNF01: p95 <= 2 s).

    Endpoint `def` (nao `async def`): o FastAPI o executa no threadpool, entao a inferencia
    (CPU) nao bloqueia o event loop e varias requisicoes progridem em paralelo.
    """
    inicio = time.perf_counter()
    if not registry.ready:
        raise HTTPException(status_code=503, detail="Modelo ainda nao carregado; tente em instantes")
    pred = registry.predict(body.nota_media, body.horas_estudo_mes, body.anos_experiencia)
    return ClassificacaoResponse(
        nivel=pred.nivel,
        confianca=pred.confianca,
        probabilidades=pred.probabilidades,
        modelo=pred.modelo,
        latencia_ms=round((time.perf_counter() - inicio) * 1000, 2),
    )
