package _9.PsoftArena.endpoint;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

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
import jakarta.persistence.EntityManager;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FeedBackAvaliacaoEndpointTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private EstudanteRepository estudanteRepository;

    @Autowired
    private ProfessorRepository professorRepository;

    @Autowired
    private TurmaRepository turmaRepository;

    @Autowired
    private ProblemaRepository problemaRepository;

    @Autowired
    private EstrategiaRepository estrategiaRepository;

    @Autowired
    private AtividadeRepository atividadeRepository;

    @Autowired
    private SubmissaoRepository submissaoRepository;

    private Estudante estudante;
    private Professor professor;
    private Submissao submissaoConcluida;
    private Long avaliacaoFinalId;

    @BeforeEach
    void setUp() {
        estudante = estudanteRepository.save(
                new Estudante("123110050", "Carla Souza", "carla@ufcg.edu.br")
        );

        professor = professorRepository.save(
                new Professor("200500", "Prof. Carlos", "carlos@ufcg.edu.br")
        );

        Turma turma = new Turma("Psoft", "2026.2", professor);
        turma.adicionarEstudante(estudante);
        turma = turmaRepository.save(turma);

        Problema problema = problemaRepository.save(
                new Problema(
                        "Problema 1",
                        "Descrição do problema",
                        "RF01 - Funcionalidade base",
                        "RP01 - Boas práticas"
                )
        );

        Estrategia estrategia = estrategiaRepository.save(
                new Estrategia(
                        "Estratégia Padrão",
                        TipoEstrategia.values()[0],
                        "Avaliação completa da solução",
                        "Avalie o código enviado segundo os critérios definidos."
                )
        );

        ConfiguracaoLLM llmPadrao = new ConfiguracaoLLM(
                "gpt-4o-mini",
                "https://api.exemplo.com/v1",
                "chave-teste-123",
                true
        );

        Atividade atividade = new Atividade(
                "Atividade 1",
                "Enunciado da atividade",
                LocalDateTime.now().plusDays(7),
                turma,
                problema,
                estrategia,
                llmPadrao
        );
        atividade = atividadeRepository.save(atividade);

        AvaliacaoModeloLLM avaliacaoModelo = new AvaliacaoModeloLLM(
                8.0,
                "Evidências do modelo",
                "Justificativa do modelo",
                true,
                llmPadrao
        );

        AvaliacaoFinal avaliacaoFinal = new AvaliacaoFinal(
                8.0,
                "Critérios completos",
                "Boa solução",
                List.of(avaliacaoModelo)
        );

        Submissao submissao = new Submissao(1, "public class Main {}", estudante, atividade);
        submissao.enfileirar();
        submissao.iniciarProcessamento();
        submissao.concluir(avaliacaoFinal);

        submissaoConcluida = submissaoRepository.saveAndFlush(submissao);
        avaliacaoFinalId = submissaoConcluida.getAvaliacaoFinal().getId();

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void deveEnviarEConsultarFeedbacksNoFluxoCompleto() throws Exception {
        String matriculaEstudante = estudante.getMatricula().getCodigo();
        String matriculaProfessor = professor.getMatriculaDocente().getCodigo();

        String primeiroJson = """
                {
                  "submissaoId": %d,
                  "matriculaEstudante": "%s",
                  "concordo": false,
                  "comentario": "Discordo da nota do critério 1."
                }
                """.formatted(submissaoConcluida.getId(), matriculaEstudante);

        String segundoJson = """
                {
                  "submissaoId": %d,
                  "matriculaEstudante": "%s",
                  "concordo": true,
                  "comentario": "Após revisão, concordo."
                }
                """.formatted(submissaoConcluida.getId(), matriculaEstudante);

        String resposta1 = mockMvc.perform(post("/feedbacks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(primeiroJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.concordo").value(false))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode node1 = objectMapper.readTree(resposta1);
        long id1 = node1.get("id").asLong();

        mockMvc.perform(post("/feedbacks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(segundoJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.concordo").value(true));

        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get("/feedbacks/avaliacao/{avaliacaoFinalId}", avaliacaoFinalId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].comentario").value("Após revisão, concordo."))
                .andExpect(jsonPath("$[1].id").value(id1));

        mockMvc.perform(get("/feedbacks/estudante/{matricula}", matriculaEstudante))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))));

        mockMvc.perform(get("/feedbacks/professor/{matricula}", matriculaProfessor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(2))));
    }
}