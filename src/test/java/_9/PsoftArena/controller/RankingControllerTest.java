package _9.PsoftArena.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import _9.PsoftArena.domain.model.Atividade;
import _9.PsoftArena.domain.model.AvaliacaoFinal;
import _9.PsoftArena.domain.model.AvaliacaoModeloLLM;
import _9.PsoftArena.domain.model.ConfiguracaoLLM;
import _9.PsoftArena.domain.model.Estrategia;
import _9.PsoftArena.domain.model.Estudante;
import _9.PsoftArena.domain.model.Problema;
import _9.PsoftArena.domain.model.Professor;
import _9.PsoftArena.domain.model.Submissao;
import _9.PsoftArena.domain.model.TipoEstrategia;
import _9.PsoftArena.domain.model.Turma;
import _9.PsoftArena.repository.AtividadeRepository;
import _9.PsoftArena.repository.EstrategiaRepository;
import _9.PsoftArena.repository.EstudanteRepository;
import _9.PsoftArena.repository.ProblemaRepository;
import _9.PsoftArena.repository.ProfessorRepository;
import _9.PsoftArena.repository.SubmissaoRepository;
import _9.PsoftArena.repository.TurmaRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RankingControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ProfessorRepository professorRepository;
    @Autowired private TurmaRepository turmaRepository;
    @Autowired private EstudanteRepository estudanteRepository;
    @Autowired private ProblemaRepository problemaRepository;
    @Autowired private EstrategiaRepository estrategiaRepository;
    @Autowired private AtividadeRepository atividadeRepository;
    @Autowired private SubmissaoRepository submissaoRepository;

    private Professor professor;
    private Professor outroProfessor;
    private Turma turma;
    private Estudante ana;
    private Estudante bruno;
    private Estudante carla;
    private Estudante davi;
    private Estudante edu;               
    private Estudante estudanteDeFora;
    private Problema problema;
    private Estrategia estrategia;
    private ConfiguracaoLLM llmPadrao;

    @BeforeEach
    void setUp() {
        professor = professorRepository.save(
                new Professor("SIAPE-01", "Prof. Ana", "profana@ufcg.edu.br"));
        outroProfessor = professorRepository.save(
                new Professor("SIAPE-99", "Prof. Bruno", "profbruno@ufcg.edu.br"));

        ana = estudanteRepository.save(new Estudante("121110001", "Ana", "ana@ccc.ufcg.edu.br"));
        bruno = estudanteRepository.save(new Estudante("121110002", "Bruno", "bruno@ccc.ufcg.edu.br"));
        carla = estudanteRepository.save(new Estudante("121110003", "Carla", "carla@ccc.ufcg.edu.br"));
        davi = estudanteRepository.save(new Estudante("121110004", "Davi", "davi@ccc.ufcg.edu.br"));
        edu = estudanteRepository.save(new Estudante("121110005", "Edu", "edu@ccc.ufcg.edu.br"));
        estudanteDeFora = estudanteRepository.save(new Estudante("121110099", "Fora", "fora@ccc.ufcg.edu.br"));

        Turma novaTurma = new Turma("PSoft 2026.2", "Projeto de Software", professor);
        novaTurma.adicionarEstudante(ana);
        novaTurma.adicionarEstudante(bruno);
        novaTurma.adicionarEstudante(carla);
        novaTurma.adicionarEstudante(davi);
        novaTurma.adicionarEstudante(edu);
        turma = turmaRepository.save(novaTurma);

        problema = problemaRepository.save(new Problema(
                "Sistema Bancário", "Gerenciamento de contas e tarifas",
                "Permitir saque e depósito", "Aplicar padrão Strategy"));

        estrategia = estrategiaRepository.save(new Estrategia(
                "Análise GoF", TipoEstrategia.APLICACAO_DE_PADROES_DE_PROJETO,
                "Avalia aplicação de padrões de projeto",
                "Avalie o código Java verificando a correta aplicação dos padrões de projeto solicitados."));

        llmPadrao = new ConfiguracaoLLM(
                "grok-2-latest", "https://api.x.ai/v1/chat/completions", "xai-chave-secreta", true);
    }

    private Atividade criarAtividade(String titulo, int diasAtePrazo) {
        return atividadeRepository.save(new Atividade(
                titulo, "Descrição de " + titulo, LocalDateTime.now().plusDays(diasAtePrazo),
                turma, problema, estrategia, llmPadrao));
    }

    private void salvarConcluida(Estudante autor, Atividade atividade, int versao, double nota) {
        Submissao submissao = new Submissao(versao, "public class Solucao { }", autor, atividade);
        submissao.enfileirar();
        submissao.iniciarProcessamento();
        AvaliacaoModeloLLM modelo = new AvaliacaoModeloLLM(nota, "evidências", "justificativa", true, llmPadrao);
        submissao.concluir(new AvaliacaoFinal(nota, "evidências", "justificativa", List.of(modelo)));
        submissaoRepository.save(submissao);
    }

    private void salvarEmFila(Estudante autor, Atividade atividade, int versao) {
        Submissao submissao = new Submissao(versao, "public class Solucao { }", autor, atividade);
        submissao.enfileirar();
        submissaoRepository.save(submissao);
    }

    @Test
    void rankingDaTurmaDeveUsarMediaTratarEmpateEOmitirQuemNaoTemNota() throws Exception {
        Atividade a1 = criarAtividade("Atividade 1", 3);
        Atividade a2 = criarAtividade("Atividade 2", 5);

        salvarConcluida(ana, a1, 1, 10.0);
        salvarConcluida(ana, a2, 1, 8.0);       // média 9.0
        salvarConcluida(bruno, a1, 1, 8.0);     // média 8.0
        salvarConcluida(carla, a2, 1, 8.0);     // média 8.0 (empate com Bruno)
        salvarConcluida(davi, a1, 1, 6.0);      // média 6.0
        salvarEmFila(edu, a1, 1);               // sem avaliação: fora do ranking

        mockMvc.perform(get("/api/turmas/{codigo}/ranking", turma.getCodigo())
                        .param("matriculaEstudante", ana.getMatricula().getCodigo()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoTurma").value(turma.getCodigo()))
                .andExpect(jsonPath("$.nomeTurma").value("PSoft 2026.2"))
                .andExpect(jsonPath("$.itens.length()").value(4))
                .andExpect(jsonPath("$.itens[0].posicao").value(1))
                .andExpect(jsonPath("$.itens[0].nomeEstudante").value("Ana"))
                .andExpect(jsonPath("$.itens[0].matriculaEstudante").value("121110001"))
                .andExpect(jsonPath("$.itens[0].pontuacao").value(9.0))
                .andExpect(jsonPath("$.itens[1].posicao").value(2))
                .andExpect(jsonPath("$.itens[1].nomeEstudante").value("Bruno"))
                .andExpect(jsonPath("$.itens[2].posicao").value(2))
                .andExpect(jsonPath("$.itens[2].nomeEstudante").value("Carla"))
                .andExpect(jsonPath("$.itens[3].posicao").value(4))
                .andExpect(jsonPath("$.itens[3].nomeEstudante").value("Davi"))
                .andExpect(jsonPath("$.itens[3].pontuacao").value(6.0));
    }

    @Test
    void rankingDaTurmaPodeSerConsultadoPeloProfessorResponsavel() throws Exception {
        Atividade a1 = criarAtividade("Atividade 1", 3);
        salvarConcluida(ana, a1, 1, 9.0);

        mockMvc.perform(get("/api/turmas/{codigo}/ranking", turma.getCodigo())
                        .param("matriculaProfessor", professor.getMatriculaDocente().getCodigo()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens.length()").value(1))
                .andExpect(jsonPath("$.itens[0].nomeEstudante").value("Ana"));
    }

    @Test
    void rankingDaTurmaSemNenhumaNotaDeveSerVazio() throws Exception {
        criarAtividade("Atividade 1", 3);

        mockMvc.perform(get("/api/turmas/{codigo}/ranking", turma.getCodigo())
                        .param("matriculaEstudante", ana.getMatricula().getCodigo()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens.length()").value(0));
    }

    @Test
    void rankingDaAtividadeDeveConsiderarApenasANotaDaquelaAtividade() throws Exception {
        Atividade a1 = criarAtividade("Atividade 1", 3);
        Atividade a2 = criarAtividade("Atividade 2", 5);

        salvarConcluida(ana, a1, 1, 6.0);
        salvarConcluida(bruno, a1, 1, 9.0);
        salvarConcluida(carla, a1, 1, 9.0);
        salvarConcluida(ana, a2, 1, 10.0);      // não deve influenciar o ranking da atividade 1

        mockMvc.perform(get("/atividades/{id}/ranking", a1.getId())
                        .param("matriculaEstudante", ana.getMatricula().getCodigo()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.atividadeId").value(a1.getId()))
                .andExpect(jsonPath("$.tituloAtividade").value("Atividade 1"))
                .andExpect(jsonPath("$.itens.length()").value(3))
                .andExpect(jsonPath("$.itens[0].posicao").value(1))
                .andExpect(jsonPath("$.itens[0].nomeEstudante").value("Bruno"))
                .andExpect(jsonPath("$.itens[1].posicao").value(1))
                .andExpect(jsonPath("$.itens[1].nomeEstudante").value("Carla"))
                .andExpect(jsonPath("$.itens[2].posicao").value(3))
                .andExpect(jsonPath("$.itens[2].nomeEstudante").value("Ana"))
                .andExpect(jsonPath("$.itens[2].pontuacao").value(6.0));
    }

    @Test
    void rankingDaAtividadeUsaANotaDaUltimaVersaoConcluida() throws Exception {
        Atividade a1 = criarAtividade("Atividade 1", 3);
        salvarConcluida(ana, a1, 1, 5.0);
        salvarConcluida(ana, a1, 2, 9.0);
        salvarConcluida(bruno, a1, 1, 7.0);

        mockMvc.perform(get("/atividades/{id}/ranking", a1.getId())
                        .param("matriculaProfessor", professor.getMatriculaDocente().getCodigo()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[0].nomeEstudante").value("Ana"))
                .andExpect(jsonPath("$.itens[0].pontuacao").value(9.0))
                .andExpect(jsonPath("$.itens[1].nomeEstudante").value("Bruno"));
    }

    @Test
    void estudanteDeForaDaTurmaRecebe403NosDoisRankings() throws Exception {
        Atividade a1 = criarAtividade("Atividade 1", 3);

        mockMvc.perform(get("/api/turmas/{codigo}/ranking", turma.getCodigo())
                        .param("matriculaEstudante", estudanteDeFora.getMatricula().getCodigo()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/atividades/{id}/ranking", a1.getId())
                        .param("matriculaEstudante", estudanteDeFora.getMatricula().getCodigo()))
                .andExpect(status().isForbidden());
    }

    @Test
    void professorDeOutraTurmaRecebe403NosDoisRankings() throws Exception {
        Atividade a1 = criarAtividade("Atividade 1", 3);

        mockMvc.perform(get("/api/turmas/{codigo}/ranking", turma.getCodigo())
                        .param("matriculaProfessor", outroProfessor.getMatriculaDocente().getCodigo()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/atividades/{id}/ranking", a1.getId())
                        .param("matriculaProfessor", outroProfessor.getMatriculaDocente().getCodigo()))
                .andExpect(status().isForbidden());
    }

    @Test
    void semMatriculaOuComAsDuasMatriculasRecebe400() throws Exception {
        mockMvc.perform(get("/api/turmas/{codigo}/ranking", turma.getCodigo()))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/turmas/{codigo}/ranking", turma.getCodigo())
                        .param("matriculaEstudante", ana.getMatricula().getCodigo())
                        .param("matriculaProfessor", professor.getMatriculaDocente().getCodigo()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void turmaAtividadeEstudanteOuProfessorInexistentesRecebem404() throws Exception {
        Atividade a1 = criarAtividade("Atividade 1", 3);

        mockMvc.perform(get("/api/turmas/{codigo}/ranking", 999999L)
                        .param("matriculaEstudante", ana.getMatricula().getCodigo()))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/atividades/{id}/ranking", 999999L)
                        .param("matriculaEstudante", ana.getMatricula().getCodigo()))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/turmas/{codigo}/ranking", turma.getCodigo())
                        .param("matriculaEstudante", "000000000"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/atividades/{id}/ranking", a1.getId())
                        .param("matriculaProfessor", "SIAPE-INEXISTENTE"))
                .andExpect(status().isNotFound());
    }
}