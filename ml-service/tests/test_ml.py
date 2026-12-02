import asyncio

import joblib
import pytest
from fastapi.testclient import TestClient

from app.handler import TrainingHandler
from app.trainer import generate_dataset, train_model


def test_dataset_tem_tres_classes():
    X, y = generate_dataset(600)
    assert X.shape == (600, 3)
    assert set(y.tolist()) == {0, 1, 2}


def test_treino_gera_modelo_com_boa_acuracia(tmp_path):
    steps = []
    path, accuracy = train_model("abc", str(tmp_path), lambda p, m: steps.append(p))

    assert accuracy > 0.8
    assert steps == sorted(steps) and steps[-1] == 90
    saved = joblib.load(path)
    assert saved["accuracy"] == accuracy


@pytest.mark.asyncio
async def test_handler_publica_processando_e_concluido(tmp_path):
    events = []

    async def publish(rid, status, progress, message, accuracy):
        events.append((rid, status, progress, accuracy))

    handler = TrainingHandler(publish, models_dir=str(tmp_path), step_delay=0)
    await handler.handle({"requestId": "r1", "modelName": "m"})

    statuses = [e[1] for e in events]
    assert statuses[0] == "PROCESSING"
    assert statuses[-1] == "COMPLETED"
    assert events[-1][2] == 100 and events[-1][3] > 0.8
    progresses = [e[2] for e in events]
    assert progresses == sorted(progresses)


@pytest.mark.asyncio
async def test_handler_ignora_mensagem_duplicada(tmp_path):
    events = []

    async def publish(*args):
        events.append(args)

    handler = TrainingHandler(publish, models_dir=str(tmp_path), step_delay=0)
    await handler.handle({"requestId": "dup"})
    first = len(events)
    await handler.handle({"requestId": "dup"})

    assert len(events) == first


@pytest.mark.asyncio
async def test_handler_ignora_mensagem_sem_id(tmp_path):
    events = []

    async def publish(*args):
        events.append(args)

    handler = TrainingHandler(publish, models_dir=str(tmp_path), step_delay=0)
    await handler.handle({"modelName": "sem id"})

    assert events == []


@pytest.mark.asyncio
async def test_handler_publica_failed_quando_treino_quebra(tmp_path, monkeypatch):
    events = []

    async def publish(rid, status, progress, message, accuracy):
        events.append(status)

    def boom(*args, **kwargs):
        raise ValueError("dados corrompidos")

    monkeypatch.setattr("app.handler.train_model", boom)
    handler = TrainingHandler(publish, models_dir=str(tmp_path), step_delay=0)
    await handler.handle({"requestId": "r2"})

    assert events[-1] == "FAILED"


def test_health_responde_up_mesmo_sem_broker(monkeypatch):
    # RNF02: o servico nao pode morrer so porque o broker esta fora; /health continua respondendo.
    from app import main

    async def fake_start():
        return None

    async def fake_stop():
        return None

    monkeypatch.setattr(main.bus, "start", fake_start)
    monkeypatch.setattr(main.bus, "stop", fake_stop)
    with TestClient(main.app) as client:
        body = client.get("/health").json()
    assert body == {"status": "UP", "consumer": False}
