package br.com.trilhaia.training.adapter.out.persistence;

import br.com.trilhaia.training.application.port.out.TrainingRepositoryPort;
import br.com.trilhaia.training.domain.TrainingRequest;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Adaptador de saida: implementa a porta de persistencia usando Spring Data JPA + PostgreSQL. */
@Component
public class JpaTrainingRepositoryAdapter implements TrainingRepositoryPort {

    private final SpringDataTrainingRepository jpa;

    public JpaTrainingRepositoryAdapter(SpringDataTrainingRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public TrainingRequest save(TrainingRequest request) {
        return toDomain(jpa.save(toEntity(request)));
    }

    @Override
    public Optional<TrainingRequest> findById(UUID id) {
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public List<TrainingRequest> findAllNewestFirst() {
        return jpa.findAllByOrderByCreatedAtDesc().stream().map(this::toDomain).toList();
    }

    @Override
    public List<TrainingRequest> findNotPublished() {
        return jpa.findByPublishedFalseOrderByCreatedAtAsc().stream().map(this::toDomain).toList();
    }

    private TrainingEntity toEntity(TrainingRequest r) {
        return new TrainingEntity(r.getId(), r.getModelName(), r.getRequestedBy(), r.getStatus(), r.getProgress(),
                r.getMessage(), r.getAccuracy(), r.isPublished(), r.getCreatedAt(), r.getUpdatedAt());
    }

    private TrainingRequest toDomain(TrainingEntity e) {
        return new TrainingRequest(e.getId(), e.getModelName(), e.getRequestedBy(), e.getStatus(), e.getProgress(),
                e.getMessage(), e.getAccuracy(), e.isPublished(), e.getCreatedAt(), e.getUpdatedAt());
    }
}
