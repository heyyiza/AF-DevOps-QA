package br.com.trilhaia.training.adapter.in.web;

import br.com.trilhaia.training.application.port.in.QueryTrainingUseCase;
import br.com.trilhaia.training.application.port.in.RequestTrainingUseCase;
import br.com.trilhaia.training.application.port.in.RequestTrainingUseCase.RequestTrainingCommand;
import br.com.trilhaia.training.domain.TrainingRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/** Adaptador de entrada REST. Traduz HTTP <-> casos de uso. */
@RestController
@RequestMapping("/treinamentos")
public class TrainingController {

    private final RequestTrainingUseCase requestTraining;
    private final QueryTrainingUseCase queryTraining;

    public TrainingController(RequestTrainingUseCase requestTraining, QueryTrainingUseCase queryTraining) {
        this.requestTraining = requestTraining;
        this.queryTraining = queryTraining;
    }

    /** 202 Accepted: a solicitacao foi aceita e sera processada de forma assincrona. */
    @PostMapping
    public ResponseEntity<TrainingResponse> solicitar(@Valid @RequestBody TrainingRequestBody body) {
        TrainingRequest created = requestTraining.request(new RequestTrainingCommand(body.modelName(), body.requestedBy()));
        return ResponseEntity.accepted()
                .location(URI.create("/treinamentos/" + created.getId()))
                .body(TrainingResponse.from(created));
    }

    @GetMapping
    public List<TrainingResponse> listar() {
        return queryTraining.findAll().stream().map(TrainingResponse::from).toList();
    }

    @GetMapping("/{id}")
    public TrainingResponse consultar(@PathVariable UUID id) {
        return TrainingResponse.from(queryTraining.findById(id));
    }
}
