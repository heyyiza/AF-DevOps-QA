import logging
from contextlib import asynccontextmanager
from pathlib import Path

from fastapi import FastAPI

from . import settings
from .messaging import MessageBus

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s %(message)s")

bus = MessageBus()


@asynccontextmanager
async def lifespan(_: FastAPI):
    await bus.start()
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
