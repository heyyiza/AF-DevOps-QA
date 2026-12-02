package br.com.trilhaia.training.application.port.in;

/** Porta de entrada: reenviar ao broker as solicitacoes que ainda nao foram entregues (RNF02). */
public interface RepublishPendingUseCase {

    /** @return quantidade de solicitacoes reenviadas com sucesso */
    int republishPending();
}
