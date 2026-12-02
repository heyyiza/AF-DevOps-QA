package br.com.trilhaia.training.adapter;

import br.com.trilhaia.training.adapter.in.web.RestExceptionHandler;
import br.com.trilhaia.training.adapter.in.web.TrainingController;
import br.com.trilhaia.training.application.port.in.QueryTrainingUseCase;
import br.com.trilhaia.training.application.port.in.RequestTrainingUseCase;
import br.com.trilhaia.training.domain.TrainingNotFoundException;
import br.com.trilhaia.training.domain.TrainingRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Teste do adaptador web isolado (MockMvc standalone, sem subir contexto Spring). */
class TrainingControllerTest {

    private MockMvc mvc;
    private TrainingRequest existing;

    @BeforeEach
    void setUp() {
        existing = TrainingRequest.newRequest("modelo-x", "ana");

        RequestTrainingUseCase request = cmd -> TrainingRequest.newRequest(cmd.modelName(), cmd.requestedBy());
        QueryTrainingUseCase query = new QueryTrainingUseCase() {
            @Override public TrainingRequest findById(UUID id) {
                if (id.equals(existing.getId())) return existing;
                throw new TrainingNotFoundException(id);
            }
            @Override public List<TrainingRequest> findAll() { return List.of(existing); }
        };

        mvc = MockMvcBuilders.standaloneSetup(new TrainingController(request, query))
                .setControllerAdvice(new RestExceptionHandler())
                .build();
    }

    @Test
    void postRetorna202ComLocation() throws Exception {
        mvc.perform(post("/treinamentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"modelName\":\"competencias-v1\",\"requestedBy\":\"ana\"}"))
                .andExpect(status().isAccepted())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.modelName").value("competencias-v1"));
    }

    @Test
    void getPorIdRetornaASolicitacao() throws Exception {
        mvc.perform(get("/treinamentos/" + existing.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(existing.getId().toString()));
    }

    @Test
    void getPorIdInexistenteRetorna404() throws Exception {
        mvc.perform(get("/treinamentos/" + UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void listaRetornaTodas() throws Exception {
        mvc.perform(get("/treinamentos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].modelName").value("modelo-x"));
    }
}
