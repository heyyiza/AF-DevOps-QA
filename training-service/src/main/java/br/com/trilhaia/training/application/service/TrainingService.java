package br.com.trilhaia.training.application.service;

import br.com.trilhaia.training.application.port.in.QueryTrainingUseCase;
import br.com.trilhaia.training.application.port.in.RepublishPendingUseCase;
import br.com.trilhaia.training.application.port.in.RequestTrainingUseCase;
import br.com.trilhaia.training.application.port.in.UpdateTrainingStatusUseCase;
import br.com.trilhaia.training.application.port.out.TrainingEventPublisherPort;
import br.com.trilhaia.training.application.port.out.TrainingRepositoryPort;
import br.com.trilhaia.training.domain.TrainingNotFoundException;
import br.com.trilhaia.training.domain.TrainingRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.UUID;

/**
 * Casos de uso do contexto de treinamento. Depende apenas de portas (interfaces).
 *
 * RNF02: a solicitacao e SEMPRE gravada antes de qualquer tentativa de publicar no broker.
 * Se a publicacao falhar, a solicitacao continua aceita (PENDING, published=false) e sera
 * reenviada pelo {@link #republishPending()}.
 */
public class TrainingService implements RequestTrainingUseCase, QueryTrainingUseCase,
        UpdateTrainingStatusUseCase, RepublishPendingUseCase {

    private static final Logger log = LoggerFactory.getLogger(TrainingService.class);

    private final TrainingRepositoryPort repository;
    private final TrainingEventPublisherPort publisher;

    public TrainingService(TrainingRepositoryPort repository, TrainingEventPublisherPort publisher) {
        this.repository = repository;
        this.publisher = publisher;
    }

    @Override
    public TrainingRequest request(RequestTrainingCommand command) {
        // 1) grava (commit proprio) -> a solicitacao esta aceita, aconteca o que acontecer depois
        TrainingRequest saved = repository.save(TrainingRequest.newRequest(command.modelName(), command.requestedBy()));
        // 2) tenta entregar ao broker; falha aqui NAO derruba a solicitacao
        return tryPublish(saved);
    }

    @Override
    public int republishPending() {
        int republished = 0;
        for (TrainingRequest pending : repository.findNotPublished()) {
            if (tryPublish(pending).isPublished()) {
                republished++;
            } else {
                // broker continua fora: nao adianta insistir nas demais neste ciclo
                break;
            }
        }
        if (republished > 0) {
            log.info("{} solicitacao(oes) pendente(s) reenviada(s) ao broker", republished);
        }
        return republished;
    }

    @Override
    public void update(UpdateStatusCommand command) {
        repository.findById(command.requestId()).ifPresentOrElse(request -> {
            if (request.applyUpdate(command.status(), command.progress(), command.message(), command.accuracy())) {
                repository.save(request);
                log.info("Treinamento {} -> {} ({}%)", request.getId(), request.getStatus(), request.getProgress());
            }
        }, () -> log.warn("Atualizacao ignorada: solicitacao {} nao existe", command.requestId()));
    }

    @Override
    public TrainingRequest findById(UUID id) {
        return repository.findById(id).orElseThrow(() -> new TrainingNotFoundException(id));
    }

    @Override
    public List<TrainingRequest> findAll() {
        return repository.findAllNewestFirst();
    }

    private TrainingRequest tryPublish(TrainingRequest request) {
        try {
            publisher.publishRequested(request);
            request.markPublished();
            return repository.save(request);
        } catch (TrainingEventPublisherPort.EventPublicationException e) {
            log.warn("Broker indisponivel; solicitacao {} fica pendente para reenvio: {}", request.getId(), e.getMessage());
            return request;
        }
    }
}
