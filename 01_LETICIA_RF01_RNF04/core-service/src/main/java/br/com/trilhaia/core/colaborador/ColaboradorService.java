package br.com.trilhaia.core.colaborador;

import br.com.trilhaia.core.colaborador.ColaboradorDtos.CadastroRequest;
import br.com.trilhaia.core.shared.ConflictException;
import br.com.trilhaia.core.shared.Cpf;
import br.com.trilhaia.core.shared.Niveis;
import br.com.trilhaia.core.shared.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ColaboradorService {

    private final ColaboradorRepository repository;

    public ColaboradorService(ColaboradorRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Colaborador cadastrar(CadastroRequest req) {
        String cpf = Cpf.somenteDigitos(req.cpf());
        if (repository.existsByEmailIgnoreCase(req.email())) {
            throw new ConflictException("Ja existe colaborador com este e-mail");
        }
        if (repository.existsByCpf(cpf)) {
            throw new ConflictException("Ja existe colaborador com este CPF");
        }
        return repository.save(new Colaborador(req.nome().trim(), req.email().trim().toLowerCase(), cpf, req.cargo().trim()));
    }

    @Transactional(readOnly = true)
    public List<Colaborador> listar() {
        return repository.findAllByOrderByNomeAsc();
    }

    @Transactional(readOnly = true)
    public Colaborador buscar(UUID id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Colaborador nao encontrado: " + id));
    }

    /** Grava o nivel apurado pela classificacao (RF02). */
    @Transactional
    public Colaborador atualizarNivel(UUID id, String nivel) {
        if (!Niveis.valido(nivel)) {
            throw new IllegalArgumentException("Nivel invalido. Use: " + Niveis.VALIDOS);
        }
        Colaborador c = buscar(id);
        c.definirNivel(nivel);
        return repository.save(c);
    }
}
