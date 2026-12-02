package br.com.trilhaia.training.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainingRequestTest {

    @Test
    void novaSolicitacaoNasceComoPendenteENaoPublicada() {
        TrainingRequest r = TrainingRequest.newRequest("modelo-x", "ana");

        assertEquals(TrainingStatus.PENDING, r.getStatus());
        assertEquals(0, r.getProgress());
        assertFalse(r.isPublished());
        assertNull(r.getAccuracy());
    }

    @Test
    void avancaDePendenteParaProcessandoEConcluido() {
        TrainingRequest r = TrainingRequest.newRequest("m", "ana");

        assertTrue(r.applyUpdate(TrainingStatus.PROCESSING, 40, "treinando", null));
        assertEquals(40, r.getProgress());

        assertTrue(r.applyUpdate(TrainingStatus.COMPLETED, 90, "ok", 0.93));
        assertEquals(TrainingStatus.COMPLETED, r.getStatus());
        assertEquals(100, r.getProgress());
        assertEquals(0.93, r.getAccuracy());
    }

    @Test
    void statusNaoRegride() {
        TrainingRequest r = TrainingRequest.newRequest("m", "ana");
        r.applyUpdate(TrainingStatus.PROCESSING, 50, "x", null);

        assertFalse(r.applyUpdate(TrainingStatus.PENDING, 0, "y", null));
        assertEquals(TrainingStatus.PROCESSING, r.getStatus());
    }

    @Test
    void progressoNaoDiminui() {
        TrainingRequest r = TrainingRequest.newRequest("m", "ana");
        r.applyUpdate(TrainingStatus.PROCESSING, 60, "x", null);
        r.applyUpdate(TrainingStatus.PROCESSING, 30, "atrasada", null);

        assertEquals(60, r.getProgress());
    }

    @Test
    void estadoTerminalEImutavel() {
        TrainingRequest r = TrainingRequest.newRequest("m", "ana");
        r.applyUpdate(TrainingStatus.FAILED, 10, "erro", null);

        assertFalse(r.applyUpdate(TrainingStatus.COMPLETED, 100, "tarde demais", 0.9));
        assertEquals(TrainingStatus.FAILED, r.getStatus());
    }

    @Test
    void progressoFicaLimitadoEntreZeroECem() {
        TrainingRequest r = TrainingRequest.newRequest("m", "ana");
        r.applyUpdate(TrainingStatus.PROCESSING, 250, "x", null);

        assertEquals(100, r.getProgress());
    }
}
