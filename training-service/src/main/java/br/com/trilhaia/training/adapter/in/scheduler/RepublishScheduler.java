package br.com.trilhaia.training.adapter.in.scheduler;

import br.com.trilhaia.training.application.port.in.RepublishPendingUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Adaptador de entrada (gatilho por tempo): reenvia solicitacoes que nao chegaram ao broker. */
@Component
public class RepublishScheduler {

    private static final Logger log = LoggerFactory.getLogger(RepublishScheduler.class);

    private final RepublishPendingUseCase republishPending;

    public RepublishScheduler(RepublishPendingUseCase republishPending) {
        this.republishPending = republishPending;
    }

    @Scheduled(fixedDelayString = "${trilha.republish.delay-ms:10000}")
    public void run() {
        try {
            republishPending.republishPending();
        } catch (RuntimeException e) {
            log.warn("Ciclo de reenvio falhou; tentara novamente: {}", e.getMessage());
        }
    }
}
