package br.com.trilhaia.core.colaborador;

import br.com.trilhaia.core.colaborador.ColaboradorDtos.CadastroRequest;
import br.com.trilhaia.core.colaborador.ColaboradorDtos.ColaboradorResponse;
import br.com.trilhaia.core.colaborador.ColaboradorDtos.NivelRequest;
import br.com.trilhaia.core.colaborador.ColaboradorDtos.ResumoResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/** RF01 - cadastro e consulta de colaboradores. Gateway: /api/colaboradores/** */
@RestController
@RequestMapping("/colaboradores")
public class ColaboradorController {

    private final ColaboradorService service;

    public ColaboradorController(ColaboradorService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ColaboradorResponse> cadastrar(@Valid @RequestBody CadastroRequest body) {
        Colaborador criado = service.cadastrar(body);
        return ResponseEntity.created(URI.create("/colaboradores/" + criado.getId()))
                .body(ColaboradorResponse.from(criado));
    }

    @GetMapping
    public List<ColaboradorResponse> listar() {
        return service.listar().stream().map(ColaboradorResponse::from).toList();
    }

    @GetMapping("/{id}")
    public ColaboradorResponse consultar(@PathVariable UUID id) {
        return ColaboradorResponse.from(service.buscar(id));
    }

    /** Recorte minimo de dados para agentes de IA (RNF03). */
    @GetMapping("/{id}/resumo")
    public ResumoResponse resumo(@PathVariable UUID id) {
        return ResumoResponse.from(service.buscar(id));
    }

    @PatchMapping("/{id}/nivel")
    public ColaboradorResponse atualizarNivel(@PathVariable UUID id, @Valid @RequestBody NivelRequest body) {
        return ColaboradorResponse.from(service.atualizarNivel(id, body.nivel()));
    }
}
