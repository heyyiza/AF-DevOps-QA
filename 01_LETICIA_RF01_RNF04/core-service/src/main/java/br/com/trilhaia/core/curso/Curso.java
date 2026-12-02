package br.com.trilhaia.core.curso;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "curso")
public class Curso {

    @Id
    private UUID id;

    /** Codigo curto citado nos documentos institucionais (ex.: DAD-101). Liga o RAG ao catalogo. */
    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(nullable = false)
    private String titulo;

    @Column(length = 1000)
    private String descricao;

    @Column(nullable = false, length = 60)
    private String competencia;

    @Column(nullable = false, length = 20)
    private String nivel;

    @Column(name = "carga_horaria", nullable = false)
    private int cargaHoraria;

    protected Curso() { }

    public Curso(String codigo, String titulo, String descricao, String competencia, String nivel, int cargaHoraria) {
        this.id = UUID.randomUUID();
        this.codigo = codigo;
        this.titulo = titulo;
        this.descricao = descricao;
        this.competencia = competencia;
        this.nivel = nivel;
        this.cargaHoraria = cargaHoraria;
    }

    public UUID getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getTitulo() { return titulo; }
    public String getDescricao() { return descricao; }
    public String getCompetencia() { return competencia; }
    public String getNivel() { return nivel; }
    public int getCargaHoraria() { return cargaHoraria; }
}
