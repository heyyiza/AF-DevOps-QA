package br.com.trilhaia.core.curso;

import br.com.trilhaia.core.curso.CursoDtos.CursoRequest;
import br.com.trilhaia.core.curso.CursoDtos.CursoResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/** RF01 - cadastro e consulta de cursos. Gateway: /api/cursos/** */
@RestController
@RequestMapping("/cursos")
public class CursoController {

    private final CursoService service;

    public CursoController(CursoService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<CursoResponse> cadastrar(@Valid @RequestBody CursoRequest body) {
        Curso criado = service.cadastrar(body);
        return ResponseEntity.created(URI.create("/cursos/" + criado.getId())).body(CursoResponse.from(criado));
    }

    @GetMapping
    public List<CursoResponse> listar(@RequestParam(required = false) String competencia,
                                      @RequestParam(required = false) String nivel) {
        return service.listar(competencia, nivel).stream().map(CursoResponse::from).toList();
    }

    @GetMapping("/{id}")
    public CursoResponse consultar(@PathVariable UUID id) {
        return CursoResponse.from(service.buscar(id));
    }
}
