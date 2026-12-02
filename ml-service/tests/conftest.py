"""Isola os testes: o modelo padrao e treinado em um diretorio temporario, nunca em /models."""
import os
import tempfile

os.environ.setdefault("MODELS_DIR", tempfile.mkdtemp(prefix="trilhaia-models-"))
