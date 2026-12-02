package br.com.trilhaia.training.application.port.in;

import br.com.trilhaia.training.domain.TrainingStatus;

import java.util.UUID;

/** Porta de entrada: registrar o progresso informado pelo servico de ML. */
public interface UpdateTrainingStatusUseCase {

    void update(UpdateStatusCommand command);

    record UpdateStatusCommand(UUID requestId, TrainingStatus status, Integer progress,
                               String message, Double accuracy) { }
}
