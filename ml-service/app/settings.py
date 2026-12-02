import os

RABBIT_URL = os.getenv("RABBIT_URL", "amqp://guest:guest@localhost:5672/")
MODELS_DIR = os.getenv("MODELS_DIR", "/models")
# Pausa entre as etapas do treino. Serve para o acompanhamento (RF05) ficar visivel no front.
STEP_DELAY_SECONDS = float(os.getenv("STEP_DELAY_SECONDS", "2"))

EXCHANGE = "trilha.events"
REQUESTED_QUEUE = "training.requested.q"
REQUESTED_ROUTING_KEY = "training.requested"
STATUS_QUEUE = "training.status.q"
STATUS_ROUTING_KEY = "training.status"

MODEL_VERSION = os.getenv("MODEL_VERSION", "v1-heuristica")
MODEL_STRATEGY = os.getenv("MODEL_STRATEGY", "v1")
