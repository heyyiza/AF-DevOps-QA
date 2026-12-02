package br.com.trilhaia.training.domain;

/**
 * Ciclo de vida de uma solicitacao de treinamento.
 * A ordem dos valores importa: um status nunca pode "voltar" para um anterior.
 */
public enum TrainingStatus {
    PENDING,      // aceita e gravada; aguardando o servico de ML
    PROCESSING,   // servico de ML esta treinando
    COMPLETED,    // modelo treinado com sucesso
    FAILED;       // erro no treinamento

    public boolean isTerminal() {
        return this == COMPLETED || this == FAILED;
    }
}
