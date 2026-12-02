package br.com.trilhaia.core.colaborador;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ColaboradorRepository extends JpaRepository<Colaborador, UUID> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByCpf(String cpf);

    List<Colaborador> findAllByOrderByNomeAsc();
}
