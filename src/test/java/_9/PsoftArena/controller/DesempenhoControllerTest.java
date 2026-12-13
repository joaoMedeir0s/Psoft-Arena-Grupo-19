package _9.PsoftArena.controller;

import static org.hamcrest.Matchers.nullValue;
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
class DesempenhoControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ProfessorRepository professorRepository;
    @Autowired private TurmaRepository turmaRepository;
    @Autowired private EstudanteRepository estudanteRepository;
    @Autowired private ProblemaRepository problemaRepository;
    @Autowired private EstrategiaRepository estrategiaRepository;
    @Autowired private AtividadeRepository atividadeRepository;
    @Autowired private SubmissaoRepository submissaoRepository;

    private Turma turma;
    private Estudante estudante;
    private Estudante colega;
    private Estudante estudanteForaDaTurma;
    private Problema problema;
    private Estrategia estrategia;
    private ConfiguracaoLLM llmPadrao;

    @BeforeEach
    void setUp() {
        Professor professor = professorRepository.save(
                new Professor("matDoc1", "prof1", "emailProf1"));

        estudante = estudanteRepository.save(
                new Estudante("mat1", "es1", "emEs1"));
        colega = estudanteRepository.save(
                new Estudante("mat2", "es2", "emEs2"));
        estudanteForaDaTurma = estudanteRepository.save(
                new Estudante("mat3", "es3", "emEs3"));

        Turma novaTurma = new Turma("turma1", "26.126.1", professor);
        novaTurma.adicionarEstudante(estudante);
        novaTurma.adicionarEstudante(colega);
        turma = turmaRepository.save(novaTurma);

        problema = problemaRepository.save(new Problema(
                "Sistema Bancário",
                "Gerenciamento de contas e tarifas",
                "Permitir saque e depósito",
                "Aplicar padrão Strategy"));

        estrategia = estrategiaRepository.save(new Estrategia(
                "Análise GoF",
                TipoEstrategia.APLICACAO_DE_PADROES_DE_PROJETO,
                "Avalia aplicação de padrões de projeto",
                "Avalie o código Java verificando a correta aplicação dos padrões de projeto solicitados."));

        llmPadrao = new ConfiguracaoLLM(
                "grok-2-latest",
                "https://api.x.ai/v1/chat/completions",
                "xai-chave-secreta",
                true);
    }

    private Atividade criarAtividade(String titulo, int diasAtePrazo) {
        return atividadeRepository.save(new Atividade(
                titulo,
                "Descrição de " + titulo,
                LocalDateTime.now().plusDays(diasAtePrazo),
                turma,
                problema,
                estrategia,
                llmPadrao));
    }

    private Submissao salvarConcluida(Estudante autor, Atividade atividade, int versao, double nota) {
        Submissao submissao = new Submissao(versao, "public class Solucao { }", autor, atividade);
        submissao.enfileirar();
        submissao.iniciarProcessamento();

        AvaliacaoModeloLLM modelo = new AvaliacaoModeloLLM(nota, "evidências", "justificativa", true, llmPadrao);
        submissao.concluir(new AvaliacaoFinal(nota, "evidências", "justificativa", List.of(modelo)));
        return submissaoRepository.save(submissao);
    }

    private Submissao salvarComFalha(Estudante autor, Atividade atividade, int versao) {
        Submissao submissao = new Submissao(versao, "public class Solucao { }", autor, atividade);
        submissao.enfileirar();
        submissao.iniciarProcessamento();
        submissao.registrarFalha("Falha simulada");
        return submissaoRepository.save(submissao);
    }

    private Submissao salvarEmFila(Estudante autor, Atividade atividade, int versao) {
        Submissao submissao = new Submissao(versao, "public class Solucao { }", autor, atividade);
        submissao.enfileirar();
        return submissaoRepository.save(submissao);
    }

    @Test
    void deveRetornarDesempenhoCompletoDoEstudanteNaTurma_US16() throws Exception {
        // criadas fora da ordem de prazo de propósito: a resposta deve vir ordenada por prazo
        Atividade a3 = criarAtividade("Atividade 3", 7);
        Atividade a1 = criarAtividade("Atividade 1", 3);
        Atividade a2 = criarAtividade("Atividade 2", 5);

        salvarConcluida(estudante, a1, 1, 6.0);
        salvarComFalha(estudante, a1, 2);          // última versão falhou; a nota continua a da v1
        salvarConcluida(estudante, a2, 1, 10.0);
        // a3: nenhuma submissão

        mockMvc.perform(get("/api/turmas/{codigo}/desempenho", turma.getCodigo())
                        .param("matriculaEstudante", estudante.getMatricula().getCodigo()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoTurma").value(turma.getCodigo()))
                .andExpect(jsonPath("$.nomeTurma").value("turma1"))
                .andExpect(jsonPath("$.matriculaEstudante").value("mat1"))
                .andExpect(jsonPath("$.quantidadeDeAtividadesAvaliadas").value(2))
                .andExpect(jsonPath("$.mediaNotas").value(8.0))
                .andExpect(jsonPath("$.maiorNota").value(10.0))
                .andExpect(jsonPath("$.menorNota").value(6.0))
                .andExpect(jsonPath("$.atividades.length()").value(3))
                // atividade 1: duas submissões, última em FALHA, nota da v1
                .andExpect(jsonPath("$.atividades[0].atividadeId").value(a1.getId()))
                .andExpect(jsonPath("$.atividades[0].tituloAtividade").value("Atividade 1"))
                .andExpect(jsonPath("$.atividades[0].quantidadeSubmissoes").value(2))
                .andExpect(jsonPath("$.atividades[0].situacaoUltimaSubmissao").value("FALHA"))
                .andExpect(jsonPath("$.atividades[0].nota").value(6.0))
                // atividade 2: concluída
                .andExpect(jsonPath("$.atividades[1].atividadeId").value(a2.getId()))
                .andExpect(jsonPath("$.atividades[1].quantidadeSubmissoes").value(1))
                .andExpect(jsonPath("$.atividades[1].situacaoUltimaSubmissao").value("CONCLUIDA"))
                .andExpect(jsonPath("$.atividades[1].nota").value(10.0))
                // atividade 3: sem submissão
                .andExpect(jsonPath("$.atividades[2].atividadeId").value(a3.getId()))
                .andExpect(jsonPath("$.atividades[2].quantidadeSubmissoes").value(0))
                .andExpect(jsonPath("$.atividades[2].situacaoUltimaSubmissao").value(nullValue()))
                .andExpect(jsonPath("$.atividades[2].nota").value(nullValue()));
    }

    @Test
    void deveRetornar200ComNotasENulosQuandoNenhumaAtividadeFoiAvaliada() throws Exception {
        Atividade a1 = criarAtividade("Atividade 1", 3);
        criarAtividade("Atividade 2", 5);
        salvarEmFila(estudante, a1, 1);

        mockMvc.perform(get("/api/turmas/{codigo}/desempenho", turma.getCodigo())
                        .param("matriculaEstudante", estudante.getMatricula().getCodigo()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantidadeDeAtividadesAvaliadas").value(0))
                .andExpect(jsonPath("$.mediaNotas").value(nullValue()))
                .andExpect(jsonPath("$.maiorNota").value(nullValue()))
                .andExpect(jsonPath("$.menorNota").value(nullValue()))
                .andExpect(jsonPath("$.atividades.length()").value(2))
                .andExpect(jsonPath("$.atividades[0].quantidadeSubmissoes").value(1))
                .andExpect(jsonPath("$.atividades[0].situacaoUltimaSubmissao").value("EM_FILA"))
                .andExpect(jsonPath("$.atividades[0].nota").value(nullValue()))
                .andExpect(jsonPath("$.atividades[1].quantidadeSubmissoes").value(0));
    }

    @Test
    void deveRetornarListaVaziaQuandoATurmaNaoTemAtividades() throws Exception {
        mockMvc.perform(get("/api/turmas/{codigo}/desempenho", turma.getCodigo())
                        .param("matriculaEstudante", estudante.getMatricula().getCodigo()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.atividades.length()").value(0))
                .andExpect(jsonPath("$.quantidadeDeAtividadesAvaliadas").value(0))
                .andExpect(jsonPath("$.mediaNotas").value(nullValue()));
    }

    @Test
    void naoDeveMostrarSubmissoesDeOutroEstudanteDaMesmaTurma() throws Exception {
        Atividade a1 = criarAtividade("Atividade 1", 3);
        salvarConcluida(estudante, a1, 1, 6.0);
        salvarConcluida(colega, a1, 1, 10.0);
        salvarEmFila(colega, a1, 2);

        mockMvc.perform(get("/api/turmas/{codigo}/desempenho", turma.getCodigo())
                        .param("matriculaEstudante", estudante.getMatricula().getCodigo()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.atividades[0].quantidadeSubmissoes").value(1))
                .andExpect(jsonPath("$.atividades[0].nota").value(6.0))
                .andExpect(jsonPath("$.maiorNota").value(6.0));
    }

    @Test
    void deveRetornar403QuandoEstudanteNaoPertenceATurma() throws Exception {
        criarAtividade("Atividade 1", 3);

        mockMvc.perform(get("/api/turmas/{codigo}/desempenho", turma.getCodigo())
                        .param("matriculaEstudante", estudanteForaDaTurma.getMatricula().getCodigo()))
                .andExpect(status().isForbidden());
    }

    @Test
    void deveRetornar404QuandoTurmaNaoExiste() throws Exception {
        mockMvc.perform(get("/api/turmas/{codigo}/desempenho", 999999L)
                        .param("matriculaEstudante", estudante.getMatricula().getCodigo()))
                .andExpect(status().isNotFound());
    }

    @Test
    void deveRetornar404QuandoEstudanteNaoExiste() throws Exception {
        mockMvc.perform(get("/api/turmas/{codigo}/desempenho", turma.getCodigo())
                        .param("matriculaEstudante", "000000000"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deveRetornar400QuandoMatriculaEstiverEmBranco() throws Exception {
        mockMvc.perform(get("/api/turmas/{codigo}/desempenho", turma.getCodigo())
                        .param("matriculaEstudante", " "))
                .andExpect(status().isBadRequest());
    }
}