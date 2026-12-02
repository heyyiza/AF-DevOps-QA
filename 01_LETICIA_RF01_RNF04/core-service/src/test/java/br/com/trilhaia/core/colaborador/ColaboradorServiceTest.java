package br.com.trilhaia.core.colaborador;

import br.com.trilhaia.core.colaborador.ColaboradorDtos.CadastroRequest;
import br.com.trilhaia.core.colaborador.ColaboradorDtos.ColaboradorResponse;
import br.com.trilhaia.core.colaborador.ColaboradorDtos.ResumoResponse;
import br.com.trilhaia.core.shared.ConflictException;
import br.com.trilhaia.core.shared.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ColaboradorServiceTest {

    private ColaboradorRepository repository;
    private ColaboradorService service;

    @BeforeEach
    void setUp() {
        repository = mock(ColaboradorRepository.class);
        service = new ColaboradorService(repository);
        when(repository.save(any(Colaborador.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private CadastroRequest req() {
        return new CadastroRequest("Ana Souza", "Ana@Trilhaia.com", "111.444.777-35", "Analista");
    }

    @Test
    void cadastraNormalizandoEmailECpf() {
        Colaborador c = service.cadastrar(req());
        assertEquals("ana@trilhaia.com", c.getEmail());
        assertEquals("11144477735", c.getCpf());
    }

    @Test
    void rejeitaEmailDuplicado() {
        when(repository.existsByEmailIgnoreCase("Ana@Trilhaia.com")).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.cadastrar(req()));
        verify(repository, never()).save(any());
    }

    @Test
    void naoEncontradoLancaExcecao() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.buscar(id));
    }

    @Test
    void atualizaNivelValidoERejeitaInvalido() {
        Colaborador c = service.cadastrar(req());
        when(repository.findById(c.getId())).thenReturn(Optional.of(c));
        assertEquals("AVANCADO", service.atualizarNivel(c.getId(), "AVANCADO").getNivel());
        assertThrows(IllegalArgumentException.class, () -> service.atualizarNivel(c.getId(), "GENIAL"));
    }

    @Test
    void rnf03_respostaPublicaMascaraCpf() {
        ColaboradorResponse r = ColaboradorResponse.from(service.cadastrar(req()));
        assertEquals("***.***.***-35", r.cpf());
        assertFalse(r.toString().contains("11144477735"));
    }

    @Test
    void rnf03_resumoParaAgentesNaoTemEmailNemCpf() {
        ResumoResponse r = ResumoResponse.from(service.cadastrar(req()));
        assertEquals("Ana", r.primeiroNome());
        String texto = r.toString();
        assertFalse(texto.contains("@"));
        assertFalse(texto.contains("11144477735"));
        assertTrue(texto.contains("Analista"));
    }
}
