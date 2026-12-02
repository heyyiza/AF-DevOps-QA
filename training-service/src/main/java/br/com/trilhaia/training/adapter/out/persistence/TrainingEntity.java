package br.com.trilhaia.training.adapter.out.persistence;

import br.com.trilhaia.training.domain.TrainingStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Modelo de persistencia (JPA). Fica fora do dominio de proposito. */
@Entity
@Table(name = "training_request")
public class TrainingEntity {

    @Id
    private UUID id;

    @Column(name = "model_name", nullable = false)
    private String modelName;

    @Column(name = "requested_by", nullable = false)
    private String requestedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TrainingStatus status;

    @Column(nullable = false)
    private int progress;

    @Column(length = 500)
    private String message;

    private Double accuracy;

    @Column(nullable = false)
    private boolean published;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected TrainingEntity() { }

    public TrainingEntity(UUID id, String modelName, String requestedBy, TrainingStatus status, int progress,
                          String message, Double accuracy, boolean published, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.modelName = modelName;
        this.requestedBy = requestedBy;
        this.status = status;
        this.progress = progress;
        this.message = message;
        this.accuracy = accuracy;
        this.published = published;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() { return id; }
    public String getModelName() { return modelName; }
    public String getRequestedBy() { return requestedBy; }
    public TrainingStatus getStatus() { return status; }
    public int getProgress() { return progress; }
    public String getMessage() { return message; }
    public Double getAccuracy() { return accuracy; }
    public boolean isPublished() { return published; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
