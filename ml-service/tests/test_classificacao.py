import time

import pytest
from fastapi.testclient import TestClient

from app import main
from app.classifier import DEFAULT_MODEL_ID, ModelRegistry
from app.trainer import LEVELS, train_model


@pytest.fixture()
def registry(tmp_path):
    r = ModelRegistry(str(tmp_path), reload_seconds=0)
    r.warm_up()
    return r


def test_warm_up_treina_modelo_padrao_quando_nao_ha_modelo(tmp_path):
    r = ModelRegistry(str(tmp_path))
    assert not r.ready
    r.warm_up()
    assert r.ready and r.model_name == DEFAULT_MODEL_ID
    assert (tmp_path / f"{DEFAULT_MODEL_ID}.joblib").exists()


def test_classifica_perfis_extremos(registry):
    baixo = registry.predict(1.0, 2, 0.2)
    alto = registry.predict(9.5, 55, 14)
    assert baixo.nivel == "INICIANTE"
    assert alto.nivel == "AVANCADO"
    assert set(alto.probabilidades) <= set(LEVELS)
    assert abs(sum(alto.probabilidades.values()) - 1) < 0.01


def test_usa_modelo_mais_recente_treinado_pelo_fluxo_de_treino(registry, tmp_path):
    assert registry.model_name == DEFAULT_MODEL_ID
    time.sleep(0.05)
    train_model("novo-modelo", str(tmp_path), lambda *_: None, 0.0)
    registry.predict(5, 20, 5)  # reload_seconds=0 -> detecta o arquivo novo
    assert registry.model_name == "novo-modelo"


def test_rnf01_inferencia_individual_e_rapida(registry):
    registry.predict(5, 20, 5)  # aquecimento
    inicio = time.perf_counter()
    for _ in range(50):
        registry.predict(6.0, 30, 6)
    media_ms = (time.perf_counter() - inicio) / 50 * 1000
    # muito abaixo do limite de 2 s: sobra folga para fila/concorrencia sob 300 usuarios
    assert media_ms < 200


def test_endpoint_classificar(monkeypatch, registry):
    async def noop():
        return None

    monkeypatch.setattr(main.bus, "start", noop)
    monkeypatch.setattr(main.bus, "stop", noop)
    monkeypatch.setattr(main, "registry", registry)

    with TestClient(main.app) as client:
        ok = client.post("/classificar", json={"nota_media": 9, "horas_estudo_mes": 50, "anos_experiencia": 12})
        assert ok.status_code == 200
        body = ok.json()
        assert body["nivel"] == "AVANCADO" and 0 < body["confianca"] <= 1
        assert body["latencia_ms"] >= 0

        invalido = client.post("/classificar", json={"nota_media": 11, "horas_estudo_mes": 1, "anos_experiencia": 1})
        assert invalido.status_code == 422
