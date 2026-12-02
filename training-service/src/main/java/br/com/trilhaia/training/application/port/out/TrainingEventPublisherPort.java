package br.com.trilhaia.training.application.port.out;

import br.com.trilhaia.training.domain.TrainingRequest;

/** Porta de saida: publicacao do evento "treinamento solicitado". O nucleo nao sabe que existe RabbitMQ. */
public interface TrainingEventPublisherPort {

    /**
     * Publica o evento. Deve lancar {@link EventPublicationException} se o broker nao aceitar a mensagem.
     */
    void publishRequested(TrainingRequest request);

    class EventPublicationException extends RuntimeException {
        public EventPublicationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
