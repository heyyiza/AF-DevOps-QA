package br.com.trilhaia.training.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * Entidade de dominio (sem anotacoes de framework): uma solicitacao de treinamento de modelo.
 */
public class TrainingRequest {

    private final UUID id;
    private final String modelName;
    private final String requestedBy;
    private final Instant createdAt;

    private TrainingStatus status;
    private int progress;
    private String message;
    private Double accuracy;
    /** true quando a mensagem ja foi entregue ao broker (RabbitMQ). Base do RNF02. */
    private boolean published;
    private Instant updatedAt;

    public TrainingRequest(UUID id, String modelName, String requestedBy, TrainingStatus status,
                           int progress, String message, Double accuracy, boolean published,
                           Instant createdAt, Instant updatedAt) {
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

    public static TrainingRequest newRequest(String modelName, String requestedBy) {
        Instant now = Instant.now();
        return new TrainingRequest(UUID.randomUUID(), modelName, requestedBy, TrainingStatus.PENDING,
                0, "Solicitacao recebida. Aguardando o servico de ML.", null, false, now, now);
    }

    public void markPublished() {
        this.published = true;
        this.updatedAt = Instant.now();
    }

    /**
     * Aplica uma atualizacao de status vinda do servico de ML.
     * Regras: estados terminais sao imutaveis, status nao regride e o progresso so aumenta.
     *
     * @return true se algo mudou
     */
    public boolean applyUpdate(TrainingStatus newStatus, Integer newProgress, String newMessage, Double newAccuracy) {
        if (status.isTerminal() || newStatus.ordinal() < status.ordinal()) {
            return false;
        }
        this.status = newStatus;
        int p = newProgress == null ? progress : Math.max(0, Math.min(100, newProgress));
        this.progress = newStatus == TrainingStatus.COMPLETED ? 100 : Math.max(progress, p);
        if (newMessage != null && !newMessage.isBlank()) {
            this.message = newMessage;
        }
        if (newAccuracy != null) {
            this.accuracy = newAccuracy;
        }
        this.updatedAt = Instant.now();
        return true;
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
