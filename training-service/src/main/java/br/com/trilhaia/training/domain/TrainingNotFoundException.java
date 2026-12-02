package br.com.trilhaia.training.domain;

import java.util.UUID;

public class TrainingNotFoundException extends RuntimeException {
    public TrainingNotFoundException(UUID id) {
        super("Solicitacao de treinamento nao encontrada: " + id);
    }
}
