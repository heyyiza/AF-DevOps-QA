package br.com.trilhaia.core.colaborador;

import br.com.trilhaia.core.shared.Cpf;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class ColaboradorDtos {

    private ColaboradorDtos() { }

    public record CadastroRequest(
            @NotBlank @Size(max = 120) String nome,
            @NotBlank @Email @Size(max = 160) String email,
            @NotBlank @Pattern(regexp = "^\\d{3}\\.?\\d{3}\\.?\\d{3}-?\\d{2}$", message = "CPF invalido (11 digitos)") String cpf,
            @NotBlank @Size(max = 80) String cargo) { }

    public record NivelRequest(@NotBlank String nivel) { }

    /** Visao publica: CPF sempre mascarado (RNF03). */
    public record ColaboradorResponse(UUID id, String nome, String email, String cpf, String cargo, String nivel,
                                      Instant createdAt) {
        static ColaboradorResponse from(Colaborador c) {
            return new ColaboradorResponse(c.getId(), c.getNome(), c.getEmail(), Cpf.mascarar(c.getCpf()),
                    c.getCargo(), c.getNivel(), c.getCreatedAt());
        }
    }

    /**
     * Visao MINIMA para os agentes de IA (RNF03 - minimizacao de dados): sem e-mail e sem CPF,
     * apenas o primeiro nome. E o unico recorte de colaborador que o agent-service consome.
     */
    public record ResumoResponse(UUID id, String primeiroNome, String cargo, String nivel) {
        static ResumoResponse from(Colaborador c) {
            String primeiro = c.getNome().trim().split("\\s+")[0];
            return new ResumoResponse(c.getId(), primeiro, c.getCargo(), c.getNivel());
        }
    }

    public static String mascarar(String cpf) {
        if (cpf == null) return "***.***.***-**";
        String digits = cpf.replaceAll("\\D", "");
        if (digits.length() != 11) return "***.***.***-**";
        return "***." + digits.substring(3, 6) + "." + digits.substring(6, 9) + "-**";
    }
}
