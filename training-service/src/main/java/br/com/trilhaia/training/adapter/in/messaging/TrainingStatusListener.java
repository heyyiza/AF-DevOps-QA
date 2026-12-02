package br.com.trilhaia.training.adapter.in.messaging;

import br.com.trilhaia.training.application.port.in.UpdateTrainingStatusUseCase;
import br.com.trilhaia.training.application.port.in.UpdateTrainingStatusUseCase.UpdateStatusCommand;
import br.com.trilhaia.training.config.RabbitConfig;
import br.com.trilhaia.training.domain.TrainingStatus;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Adaptador de entrada: recebe os eventos de progresso publicados pelo servico de ML. */
@Component
public class TrainingStatusListener {

    private final UpdateTrainingStatusUseCase updateStatus;

    public TrainingStatusListener(UpdateTrainingStatusUseCase updateStatus) {
        this.updateStatus = updateStatus;
    }

    @RabbitListener(queues = RabbitConfig.STATUS_QUEUE)
    public void onStatus(TrainingStatusMessage message) {
        updateStatus.update(new UpdateStatusCommand(
                message.requestId(), message.status(), message.progress(), message.message(), message.accuracy()));
    }

    /** Contrato da mensagem (JSON) publicada pelo ml-service. */
    public record TrainingStatusMessage(UUID requestId, TrainingStatus status, Integer progress,
                                        String message, Double accuracy) { }
}
