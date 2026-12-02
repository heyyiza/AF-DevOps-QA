package br.com.trilhaia.training.adapter.in.web;

import br.com.trilhaia.training.domain.TrainingRequest;
import br.com.trilhaia.training.domain.TrainingStatus;

import java.time.Instant;
import java.util.UUID;

public record TrainingResponse(UUID id, String modelName, String requestedBy, TrainingStatus status,
                               int progress, String message, Double accuracy,
                               boolean queued, Instant createdAt, Instant updatedAt) {

    /** queued = a mensagem ja esta guardada no broker (false = ainda aguardando reenvio, RNF02). */
    static TrainingResponse from(TrainingRequest r) {
        return new TrainingResponse(r.getId(), r.getModelName(), r.getRequestedBy(), r.getStatus(),
                r.getProgress(), r.getMessage(), r.getAccuracy(), r.isPublished(),
                r.getCreatedAt(), r.getUpdatedAt());
    }
}
