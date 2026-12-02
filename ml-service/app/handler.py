"""Logica de tratamento de uma solicitacao de treinamento, independente do RabbitMQ (facilita testar)."""
import asyncio
import logging
from typing import Awaitable, Callable

from . import settings
from .trainer import train_model

from ..app.classifier import get_classifier

log = logging.getLogger("ml.handler")

# publish_status(request_id, status, progress, message, accuracy)
StatusPublisher = Callable[[str, str, int, str, float | None], Awaitable[None]]


class TrainingHandler:
    def __init__(self, publish_status: StatusPublisher, models_dir: str | None = None,
                 step_delay: float | None = None):
        self._publish = publish_status
        self._models_dir = models_dir or settings.MODELS_DIR
        self._step_delay = settings.STEP_DELAY_SECONDS if step_delay is None else step_delay
        # Idempotencia: o RabbitMQ entrega "pelo menos uma vez"; o mesmo id pode chegar duas vezes.
        self._seen: set[str] = set()

    async def handle(self, payload: dict) -> None:
        request_id = str(payload.get("requestId", ""))
        if not request_id:
            log.warning("Mensagem sem requestId descartada: %s", payload)
            return
        if request_id in self._seen:
            log.info("Solicitacao %s duplicada; ignorada", request_id)
            return
        self._seen.add(request_id)

        loop = asyncio.get_running_loop()
        await self._publish(request_id, "PROCESSING", 5, "Treinamento iniciado", None)

        def on_progress(percent: int, message: str) -> None:
            # chamado na thread de treino; agenda a publicacao no loop principal
            asyncio.run_coroutine_threadsafe(
                self._publish(request_id, "PROCESSING", percent, message, None), loop
            ).result(timeout=10)

        try:
            _, accuracy = await asyncio.to_thread(
                train_model, request_id, self._models_dir, on_progress, self._step_delay
            )
            await self._publish(request_id, "COMPLETED", 100, "Modelo treinado com sucesso ({settings.MODEL_VERSION})", accuracy)
        except Exception as exc:  # noqa: BLE001 - qualquer falha vira status FAILED
            log.exception("Falha no treinamento %s", request_id)
            self._seen.discard(request_id)
            await self._publish(request_id, "FAILED", 100, f"Falha no treinamento: {exc}", None)
