package br.com.trilhaia.training.application;

import br.com.trilhaia.training.application.port.in.RequestTrainingUseCase.RequestTrainingCommand;
import br.com.trilhaia.training.application.port.in.UpdateTrainingStatusUseCase.UpdateStatusCommand;
import br.com.trilhaia.training.application.port.out.TrainingEventPublisherPort;
import br.com.trilhaia.training.application.port.out.TrainingRepositoryPort;
import br.com.trilhaia.training.application.service.TrainingService;
import br.com.trilhaia.training.domain.TrainingNotFoundException;
import br.com.trilhaia.training.domain.TrainingRequest;
import br.com.trilhaia.training.domain.TrainingStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Testa o nucleo da aplicacao com adaptadores falsos (sem Spring, sem banco, sem broker). */
class TrainingServiceTest {

    private InMemoryRepository repository;
    private FakePublisher publisher;
    private TrainingService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryRepository();
        publisher = new FakePublisher();
        service = new TrainingService(repository, publisher);
    }

    @Test
    void solicitacaoComBrokerNoArFicaPublicada() {
        TrainingRequest r = service.request(new RequestTrainingCommand("modelo", "ana"));

        assertTrue(r.isPublished());
        assertEquals(1, publisher.published.size());
        assertTrue(repository.findById(r.getId()).orElseThrow().isPublished());
    }

    @Test
    void rnf02_solicitacaoEAceitaMesmoComBrokerForaDoAr() {
        publisher.down = true;

        TrainingRequest r = service.request(new RequestTrainingCommand("modelo", "ana"));

        // aceita e gravada, mas ainda nao entregue ao broker
        assertEquals(TrainingStatus.PENDING, r.getStatus());
        assertFalse(r.isPublished());
        assertTrue(repository.findById(r.getId()).isPresent());
        assertEquals(0, publisher.published.size());
    }

    @Test
    void rnf02_pendentesSaoReenviadosQuandoOBrokerVolta() {
        publisher.down = true;
        TrainingRequest a = service.request(new RequestTrainingCommand("a", "ana"));
        TrainingRequest b = service.request(new RequestTrainingCommand("b", "bia"));

        assertEquals(0, service.republishPending());   // ainda fora do ar

        publisher.down = false;
        assertEquals(2, service.republishPending());   // voltou

        assertEquals(2, publisher.published.size());
        assertTrue(repository.findById(a.getId()).orElseThrow().isPublished());
        assertTrue(repository.findById(b.getId()).orElseThrow().isPublished());
        assertEquals(0, service.republishPending());   // nada mais pendente
    }

    @Test
    void atualizacaoDeStatusEPersistida() {
        TrainingRequest r = service.request(new RequestTrainingCommand("m", "ana"));

        service.update(new UpdateStatusCommand(r.getId(), TrainingStatus.PROCESSING, 40, "treinando", null));
        service.update(new UpdateStatusCommand(r.getId(), TrainingStatus.COMPLETED, 100, "ok", 0.91));

        TrainingRequest saved = service.findById(r.getId());
        assertEquals(TrainingStatus.COMPLETED, saved.getStatus());
        assertEquals(0.91, saved.getAccuracy());
    }

    @Test
    void atualizacaoDeSolicitacaoInexistenteEIgnoradaSemErro() {
        service.update(new UpdateStatusCommand(UUID.randomUUID(), TrainingStatus.PROCESSING, 10, "x", null));
        assertEquals(0, service.findAll().size());
    }

    @Test
    void consultaDeIdInexistenteLancaNotFound() {
        assertThrows(TrainingNotFoundException.class, () -> service.findById(UUID.randomUUID()));
    }

    @Test
    void listagemVemDaMaisNovaParaAMaisAntiga() throws InterruptedException {
        TrainingRequest primeira = service.request(new RequestTrainingCommand("1", "ana"));
        Thread.sleep(5);
        TrainingRequest segunda = service.request(new RequestTrainingCommand("2", "ana"));

        List<TrainingRequest> all = service.findAll();
        assertEquals(segunda.getId(), all.get(0).getId());
        assertEquals(primeira.getId(), all.get(1).getId());
    }

    // ---------- adaptadores falsos ----------

    static class InMemoryRepository implements TrainingRepositoryPort {
        private final Map<UUID, TrainingRequest> store = new LinkedHashMap<>();

        @Override public TrainingRequest save(TrainingRequest r) { store.put(r.getId(), r); return r; }
        @Override public Optional<TrainingRequest> findById(UUID id) { return Optional.ofNullable(store.get(id)); }
        @Override public List<TrainingRequest> findAllNewestFirst() {
            return store.values().stream()
                    .sorted(Comparator.comparing(TrainingRequest::getCreatedAt).reversed()).toList();
        }
        @Override public List<TrainingRequest> findNotPublished() {
            return store.values().stream().filter(r -> !r.isPublished()).toList();
        }
    }

    static class FakePublisher implements TrainingEventPublisherPort {
        boolean down = false;
        final List<UUID> published = new ArrayList<>();

        @Override
        public void publishRequested(TrainingRequest request) {
            if (down) {
                throw new EventPublicationException("broker fora do ar", new RuntimeException("connection refused"));
            }
            published.add(request.getId());
        }
    }
}
