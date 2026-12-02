package br.com.trilhaia.training.application.port.in;

import br.com.trilhaia.training.domain.TrainingRequest;

import java.util.List;
import java.util.UUID;

/** Porta de entrada: acompanhar o andamento das solicitacoes (RF05). */
public interface QueryTrainingUseCase {

    TrainingRequest findById(UUID id);

    List<TrainingRequest> findAll();
}
