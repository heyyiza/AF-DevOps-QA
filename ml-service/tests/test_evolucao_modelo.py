import importlib

from ..app import settings, classifier

def test_deve_alternar_estrategia_de_modelo_sem_alterar_contrato(monkeypatch):
    monkeypatch.setenv("MODEL_STRATEGY", "v2")
    monkeypatch.setenv("MODEL_VERSION", "v2-mlops")
    importlib.reload(settings)
    importlib.reload(classifier)

    modelo = classifier.get_classifier()
    resultado = modelo.predict({"colaborador_id": 1})

    assert resultado["model_version"] == "v2-mlops"
    assert "trilha" in resultado
