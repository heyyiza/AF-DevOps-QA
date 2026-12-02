package br.com.trilhaia.core.curso;

import br.com.trilhaia.core.curso.CursoDtos.CursoRequest;
import br.com.trilhaia.core.shared.ConflictException;
import br.com.trilhaia.core.shared.Niveis;
import br.com.trilhaia.core.shared.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CursoService {

    private final CursoRepository repository;

    public CursoService(CursoRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Curso cadastrar(CursoRequest req) {
        if (!Niveis.valido(req.nivel())) {
            throw new IllegalArgumentException("Nivel invalido. Use: " + Niveis.VALIDOS);
        }
        if (repository.existsByCodigoIgnoreCase(req.codigo())) {
            throw new ConflictException("Ja existe curso com o codigo " + req.codigo());
        }
        return repository.save(new Curso(req.codigo().trim().toUpperCase(), req.titulo().trim(), req.descricao(),
                req.competencia().trim(), req.nivel(), req.cargaHoraria()));
    }

    /** Filtros opcionais: o front e o rag-service consultam o catalogo por competencia/nivel. */
    @Transactional(readOnly = true)
    public List<Curso> listar(String competencia, String nivel) {
        boolean temComp = competencia != null && !competencia.isBlank();
        boolean temNivel = nivel != null && !nivel.isBlank();
        if (temComp && temNivel) {
            return repository.findByCompetenciaIgnoreCaseAndNivelOrderByTituloAsc(competencia.trim(), nivel.trim());
        }
        if (temComp) {
            return repository.findByCompetenciaIgnoreCaseOrderByTituloAsc(competencia.trim());
        }
        if (temNivel) {
            return repository.findByNivelOrderByTituloAsc(nivel.trim());
        }
        return repository.findAllByOrderByTituloAsc();
    }

    @Transactional(readOnly = true)
    public Curso buscar(UUID id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Curso nao encontrado: " + id));
    }
}
