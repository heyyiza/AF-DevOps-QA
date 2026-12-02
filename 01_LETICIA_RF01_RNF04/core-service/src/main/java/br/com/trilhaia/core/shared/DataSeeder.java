package br.com.trilhaia.core.shared;

import br.com.trilhaia.core.colaborador.ColaboradorDtos.CadastroRequest;
import br.com.trilhaia.core.colaborador.ColaboradorRepository;
import br.com.trilhaia.core.colaborador.ColaboradorService;
import br.com.trilhaia.core.curso.CursoDtos.CursoRequest;
import br.com.trilhaia.core.curso.CursoRepository;
import br.com.trilhaia.core.curso.CursoService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Dados de demonstracao (so se as tabelas estiverem vazias). Os codigos dos cursos sao citados nos
 * documentos institucionais do rag-service, o que liga a recomendacao (RF03) ao catalogo (RF01).
 */
@Component
class DataSeeder implements CommandLineRunner {

    private final CursoService cursos;
    private final CursoRepository cursoRepository;
    private final ColaboradorService colaboradores;
    private final ColaboradorRepository colaboradorRepository;

    DataSeeder(CursoService cursos, CursoRepository cursoRepository,
               ColaboradorService colaboradores, ColaboradorRepository colaboradorRepository) {
        this.cursos = cursos;
        this.cursoRepository = cursoRepository;
        this.colaboradores = colaboradores;
        this.colaboradorRepository = colaboradorRepository;
    }

    @Override
    public void run(String... args) {
        if (cursoRepository.count() == 0) {
            List.of(
                    new CursoRequest("DAD-101", "Fundamentos de Analise de Dados", "Planilhas, estatistica descritiva e graficos.", "Dados", "INICIANTE", 20),
                    new CursoRequest("DAD-201", "SQL e Modelagem para Analise", "Consultas SQL, joins, agregacoes e modelagem dimensional.", "Dados", "INTERMEDIARIO", 30),
                    new CursoRequest("DAD-301", "Machine Learning Aplicado ao Negocio", "Classificacao, regressao e avaliacao de modelos.", "Dados", "AVANCADO", 40),
                    new CursoRequest("LID-101", "Introducao a Lideranca", "Comunicacao, feedback e delegacao.", "Lideranca", "INICIANTE", 16),
                    new CursoRequest("LID-201", "Gestao de Equipes e Desempenho", "1:1, metas, OKRs e gestao de conflitos.", "Lideranca", "INTERMEDIARIO", 24),
                    new CursoRequest("LID-301", "Lideranca Estrategica", "Visao de negocio, mudanca organizacional e cultura.", "Lideranca", "AVANCADO", 32),
                    new CursoRequest("DEV-101", "Logica de Programacao", "Algoritmos, variaveis, condicionais e repeticao.", "Desenvolvimento", "INICIANTE", 30),
                    new CursoRequest("DEV-201", "APIs REST com Spring Boot", "Servicos REST, persistencia e testes automatizados.", "Desenvolvimento", "INTERMEDIARIO", 40),
                    new CursoRequest("DEV-301", "Arquitetura de Software e Microsservicos", "C4, ADRs, mensageria, resiliencia e observabilidade.", "Desenvolvimento", "AVANCADO", 40),
                    new CursoRequest("COM-101", "Comunicacao no Ambiente Corporativo", "Escrita objetiva, reunioes e apresentacoes.", "Comunicacao", "INICIANTE", 12),
                    new CursoRequest("COM-201", "Negociacao e Influencia", "Preparacao, concessoes e acordos ganha-ganha.", "Comunicacao", "INTERMEDIARIO", 16)
            ).forEach(cursos::cadastrar);
        }
        if (colaboradorRepository.count() == 0) {
            colaboradores.cadastrar(new CadastroRequest("Ana Souza", "ana.souza@trilhaia.com", "111.444.777-35", "Analista de Dados"));
            colaboradores.cadastrar(new CadastroRequest("Bruno Lima", "bruno.lima@trilhaia.com", "529.982.247-25", "Desenvolvedor"));
            colaboradores.cadastrar(new CadastroRequest("Carla Mendes", "carla.mendes@trilhaia.com", "390.533.447-05", "Coordenadora de Projetos"));
        }
    }
}
