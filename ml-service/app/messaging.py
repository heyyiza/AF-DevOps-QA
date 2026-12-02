"""Consumidor/publicador RabbitMQ (aio-pika). Usa conexao 'robust': reconecta sozinha se o broker cair."""
import asyncio
import json
import logging

import aio_pika

from . import settings
from .handler import TrainingHandler

log = logging.getLogger("ml.messaging")


class MessageBus:
    def __init__(self):
        self.connected = False
        self._connection: aio_pika.abc.AbstractRobustConnection | None = None
        self._channel: aio_pika.abc.AbstractChannel | None = None
        self._exchange: aio_pika.abc.AbstractExchange | None = None
        self._task: asyncio.Task | None = None
        self.handler = TrainingHandler(self.publish_status)

    async def start(self) -> None:
        self._task = asyncio.create_task(self._run(), name="rabbit-consumer")

    async def stop(self) -> None:
        if self._task:
            self._task.cancel()
        if self._connection and not self._connection.is_closed:
            await self._connection.close()

    async def _run(self) -> None:
        # Tenta conectar indefinidamente: o ml-service sobe mesmo que o broker ainda nao esteja pronto.
        while True:
            try:
                self._connection = await aio_pika.connect_robust(settings.RABBIT_URL)
                self._channel = await self._connection.channel()
                await self._channel.set_qos(prefetch_count=1)

                # Declaracao identica a do training-service (durável) -> idempotente.
                self._exchange = await self._channel.declare_exchange(
                    settings.EXCHANGE, aio_pika.ExchangeType.TOPIC, durable=True
                )
                requested = await self._channel.declare_queue(settings.REQUESTED_QUEUE, durable=True)
                await requested.bind(self._exchange, settings.REQUESTED_ROUTING_KEY)
                status = await self._channel.declare_queue(settings.STATUS_QUEUE, durable=True)
                await status.bind(self._exchange, settings.STATUS_ROUTING_KEY)

                await requested.consume(self._on_message)
                self.connected = True
                log.info("Consumindo %s", settings.REQUESTED_QUEUE)
                await asyncio.Future()  # fica vivo; connect_robust cuida de reconexoes
            except asyncio.CancelledError:
                raise
            except Exception as exc:  # noqa: BLE001
                self.connected = False
                log.warning("RabbitMQ indisponivel (%s). Nova tentativa em 5s", exc)
                await asyncio.sleep(5)

    async def _on_message(self, message: aio_pika.abc.AbstractIncomingMessage) -> None:
        # ack so depois de concluir: se o ml-service cair no meio, a mensagem volta para a fila.
        async with message.process(requeue=True, ignore_processed=True):
            try:
                payload = json.loads(message.body)
            except json.JSONDecodeError:
                log.warning("Mensagem invalida descartada")
                return
            await self.handler.handle(payload)

    async def publish_status(self, request_id: str, status: str, progress: int,
                             message: str, accuracy: float | None) -> None:
        if self._exchange is None:
            raise RuntimeError("Broker indisponivel")
        body = json.dumps({
            "requestId": request_id,
            "status": status,
            "progress": progress,
            "message": message,
            "accuracy": accuracy,
        }).encode()
        await self._exchange.publish(
            aio_pika.Message(body, content_type="application/json",
                             delivery_mode=aio_pika.DeliveryMode.PERSISTENT),
            routing_key=settings.STATUS_ROUTING_KEY,
        )
