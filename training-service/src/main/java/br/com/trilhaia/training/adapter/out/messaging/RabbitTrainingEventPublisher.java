package br.com.trilhaia.training.adapter.out.messaging;

import br.com.trilhaia.training.application.port.out.TrainingEventPublisherPort;
import br.com.trilhaia.training.config.RabbitConfig;
import br.com.trilhaia.training.domain.TrainingRequest;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/** Adaptador de saida: publica "treinamento solicitado" no RabbitMQ. */
@Component
public class RabbitTrainingEventPublisher implements TrainingEventPublisherPort {

    private final RabbitTemplate rabbitTemplate;

    public RabbitTrainingEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void publishRequested(TrainingRequest request) {
        TrainingRequestedMessage message = new TrainingRequestedMessage(
                request.getId(), request.getModelName(), request.getRequestedBy(), request.getCreatedAt());
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.REQUESTED_ROUTING_KEY, message);
        } catch (AmqpException e) {
            throw new EventPublicationException("Falha ao publicar no RabbitMQ", e);
        }
    }

    /** Contrato da mensagem (JSON) consumido pelo ml-service. */
    public record TrainingRequestedMessage(UUID requestId, String modelName, String requestedBy, Instant requestedAt) { }
}
