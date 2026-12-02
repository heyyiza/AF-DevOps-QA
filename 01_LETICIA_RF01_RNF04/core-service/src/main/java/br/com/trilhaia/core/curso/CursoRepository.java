package br.com.trilhaia.core.curso;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CursoRepository extends JpaRepository<Curso, UUID> {

    boolean existsByCodigoIgnoreCase(String codigo);

    List<Curso> findAllByOrderByTituloAsc();

    List<Curso> findByCompetenciaIgnoreCaseOrderByTituloAsc(String competencia);

    List<Curso> findByNivelOrderByTituloAsc(String nivel);

    List<Curso> findByCompetenciaIgnoreCaseAndNivelOrderByTituloAsc(String competencia, String nivel);
}
