package br.com.trilhaia.core.colaborador;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "colaborador")
public class Colaborador {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false, unique = true)
    private String email;

    /** Somente digitos. Dado pessoal (RNF03): nunca devolvido por inteiro pela API. */
    @Column(nullable = false, length = 11)
    private String cpf;

    @Column(nullable = false)
    private String cargo;

    /** INICIANTE | INTERMEDIARIO | AVANCADO (preenchido apos a classificacao por ML - RF02). */
    @Column(length = 20)
    private String nivel;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Colaborador() { }

    public Colaborador(String nome, String email, String cpf, String cargo) {
        this.id = UUID.randomUUID();
        this.nome = nome;
        this.email = email;
        this.cpf = cpf;
        this.cargo = cargo;
        this.createdAt = Instant.now();
    }

    public void definirNivel(String nivel) {
        this.nivel = nivel;
    }

    public UUID getId() { return id; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getCpf() { return cpf; }
    public String getCargo() { return cargo; }
    public String getNivel() { return nivel; }
    public Instant getCreatedAt() { return createdAt; }
}
