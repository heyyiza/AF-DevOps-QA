"""Isola os testes: o modelo padrao e treinado em um diretorio temporario, nunca em /models."""
import os
import tempfile

import sys
from pathlib import Path

os.environ.setdefault("MODELS_DIR", tempfile.mkdtemp(prefix="trilhaia-models-"))

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))