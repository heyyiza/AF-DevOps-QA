package br.com.trilhaia.core.curso;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public final class CursoDtos {

    private CursoDtos() { }

    public record CursoRequest(
            @NotBlank @Size(max = 20) String codigo,
            @NotBlank @Size(max = 160) String titulo,
            @Size(max = 1000) String descricao,
            @NotBlank @Size(max = 60) String competencia,
            @NotBlank String nivel,
            @Min(1) @Max(1000) int cargaHoraria) { }

    public record CursoResponse(UUID id, String codigo, String titulo, String descricao, String competencia,
                                String nivel, int cargaHoraria) {
        static CursoResponse from(Curso c) {
            return new CursoResponse(c.getId(), c.getCodigo(), c.getTitulo(), c.getDescricao(),
                    c.getCompetencia(), c.getNivel(), c.getCargaHoraria());
        }
    }
}
