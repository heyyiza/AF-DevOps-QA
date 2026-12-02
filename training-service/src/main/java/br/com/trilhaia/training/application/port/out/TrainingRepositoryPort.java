package br.com.trilhaia.training.application.port.out;

import br.com.trilhaia.training.domain.TrainingRequest;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Porta de saida: persistencia. O nucleo nao sabe que existe JPA/PostgreSQL. */
public interface TrainingRepositoryPort {

    TrainingRequest save(TrainingRequest request);

    Optional<TrainingRequest> findById(UUID id);

    List<TrainingRequest> findAllNewestFirst();

    /** Solicitacoes gravadas cuja mensagem ainda nao chegou ao broker. */
    List<TrainingRequest> findNotPublished();
}
