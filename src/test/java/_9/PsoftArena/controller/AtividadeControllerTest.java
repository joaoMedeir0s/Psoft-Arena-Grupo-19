package _9.PsoftArena.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import _9.PsoftArena.domain.model.AvaliacaoFinal;
import _9.PsoftArena.domain.model.AvaliacaoModeloLLM;
import _9.PsoftArena.domain.model.Submissao;
import _9.PsoftArena.repository.SubmissaoRepository;

import com.fasterxml.jackson.databind.ObjectMapper;

import _9.PsoftArena.domain.model.Atividade;
import _9.PsoftArena.domain.model.ConfiguracaoLLM;
import _9.PsoftArena.domain.model.Estrategia;
import _9.PsoftArena.domain.model.Estudante;
import _9.PsoftArena.domain.model.Matricula;
import _9.PsoftArena.domain.model.Problema;
import _9.PsoftArena.domain.model.Professor;
import _9.PsoftArena.domain.model.TipoEstrategia;
import _9.PsoftArena.domain.model.Turma;
import _9.PsoftArena.repository.AtividadeRepository;
import _9.PsoftArena.repository.EstrategiaRepository;
import _9.PsoftArena.repository.EstudanteRepository;
import _9.PsoftArena.repository.ProblemaRepository;
import _9.PsoftArena.repository.ProfessorRepository;
import _9.PsoftArena.repository.TurmaRepository;
import _9.PsoftArena.dto.request.AtividadeRequest;
import _9.PsoftArena.dto.request.ConfiguracaoLLMRequest;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AtividadeControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private ObjectMapper objectMapper;

        @Autowired
        private ProfessorRepository professorRepository;

        @Autowired
        private TurmaRepository turmaRepository;

        @Autowired
        private EstudanteRepository estudanteRepository;

        @Autowired
        private ProblemaRepository problemaRepository;

        @Autowired
        private EstrategiaRepository estrategiaRepository;

        @Autowired
        private AtividadeRepository atividadeRepository;

        @Autowired
        private SubmissaoRepository submissaoRepository;

        private Professor professor;
        private Turma turmaAtiva;
        private Estudante estudanteMatriculado;
        private Estudante estudanteForaDaTurma;
        private Problema problemaAtivo;
        private Estrategia estrategia;

        @BeforeEach
        void setUp() {
        professor = professorRepository.save(
                new Professor("SIAPE-01", "Prof. Ana", "ana@ufcg.edu.br")
        );

        turmaAtiva = new Turma("PSoft 2026.2", "Projeto de Software", professor);
        estudanteMatriculado = estudanteRepository.save(
                new Estudante("121110001", "João Victor", "joao@ccc.ufcg.edu.br")
        );
        estudanteForaDaTurma = estudanteRepository.save(
                new Estudante("121110002", "Carlos", "carlos@ccc.ufcg.edu.br")
        );

        turmaAtiva.adicionarEstudante(estudanteMatriculado);
        turmaAtiva = turmaRepository.save(turmaAtiva);

        problemaAtivo = problemaRepository.save(
                new Problema(
                        "Sistema Bancário",
                        "Gerenciamento de contas e tarifas",
                        "Permitir saque e depósito",
                        "Aplicar padrão Strategy"
                )
        );

        estrategia = estrategiaRepository.save(
                new Estrategia(
                        "Análise GoF",
                        TipoEstrategia.APLICACAO_DE_PADROES_DE_PROJETO,
                        "Avalia aplicação de padrões de projeto",
                        "Avalie o código Java verificando a correta aplicação dos padrões de projeto solicitados."
                )
        );
        }

        @Test
        void deveCriarAtividadeComSucessoENaoExporChaveApi() throws Exception {
        AtividadeRequest request = new AtividadeRequest(
                "Atividade 1 - Strategy",
                "Refatorar cálculo de tarifas",
                LocalDateTime.now().plusDays(5),
                turmaAtiva.getCodigo(),
                problemaAtivo.getId(),
                estrategia.getId(),
                new ConfiguracaoLLMRequest("grok-2-latest", "https://api.x.ai/v1/chat/completions", "xai-chave-secreta")
        );

        mockMvc.perform(post("/atividades")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.titulo").value("Atividade 1 - Strategy"))
                .andExpect(jsonPath("$.status").value("ABERTA"))
                .andExpect(jsonPath("$.modelosLLM[0]").value("grok-2-latest"))
                .andExpect(jsonPath("$.chaveApi").doesNotExist());
        }

        @Test
        void deveRetornarBadRequestQuandoTurmaEstiverEncerrada() throws Exception {
        turmaAtiva.encerrar();
        turmaRepository.save(turmaAtiva);

        AtividadeRequest request = new AtividadeRequest(
                "Atividade Inválida",
                "Descrição",
                LocalDateTime.now().plusDays(5),
                turmaAtiva.getCodigo(),
                problemaAtivo.getId(),
                estrategia.getId(),
                new ConfiguracaoLLMRequest("grok-2-latest", "https://api.x.ai/v1/chat/completions", "xai-chave-secreta")
        );

        mockMvc.perform(post("/atividades")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
        }

        @Test
        void deveListarAtividadesParaEstudanteMatriculado() throws Exception {
        Atividade atividade = new Atividade(
                "Atividade 1",
                "Descrição",
                LocalDateTime.now().plusDays(5),
                turmaAtiva,
                problemaAtivo,
                estrategia,
                new ConfiguracaoLLM("grok-2-latest", "https://api.x.ai/v1/chat/completions", "xai-chave-secreta", true)
        );
        atividadeRepository.save(atividade);

        mockMvc.perform(get("/atividades/estudante/{matricula}", estudanteMatriculado.getMatricula().getCodigo()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].titulo").value("Atividade 1"));
        }

        @Test
        void deveBloquearAcessoQuandoEstudanteNaoPertenceATurma() throws Exception {
        Atividade atividade = atividadeRepository.save(
                new Atividade(
                        "Atividade Restrita",
                        "Descrição",
                        LocalDateTime.now().plusDays(5),
                        turmaAtiva,
                        problemaAtivo,
                        estrategia,
                        new ConfiguracaoLLM("grok-2-latest", "https://api.x.ai/v1/chat/completions", "xai-chave-secreta", true)
                )
        );

        mockMvc.perform(get("/atividades/{id}", atividade.getId())
                        .param("matricula", estudanteForaDaTurma.getMatricula().getCodigo()))
                .andExpect(status().isBadRequest());
        }

        @Test
        void deveEncerrarAtividadeViaPatch() throws Exception {
        Atividade atividade = atividadeRepository.save(
                new Atividade(
                        "Atividade 1",
                        "Descrição",
                        LocalDateTime.now().plusDays(5),
                        turmaAtiva,
                        problemaAtivo,
                        estrategia,
                        new ConfiguracaoLLM("grok-2-latest", "https://api.x.ai/v1/chat/completions", "xai-chave-secreta", true)
                )
        );

        mockMvc.perform(patch("/atividades/{id}/encerrar", atividade.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"));
        }

        @Test
        void deveAdicionarLLMSecundarioViaPost() throws Exception {
        Atividade atividade = atividadeRepository.save(
                new Atividade(
                        "Atividade Multi-LLM",
                        "Descrição",
                        LocalDateTime.now().plusDays(5),
                        turmaAtiva,
                        problemaAtivo,
                        estrategia,
                        new ConfiguracaoLLM("grok-2-latest", "https://api.x.ai/v1/chat/completions", "xai-chave-secreta", true)
                )
        );

        ConfiguracaoLLMRequest secundarioRequest = new ConfiguracaoLLMRequest(
                "gpt-4o",
                "https://api.openai.com/v1/chat/completions",
                "sk-outra-chave"
        );

        mockMvc.perform(post("/atividades/{id}/llms", atividade.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(secundarioRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modelosLLM.length()").value(2))
                .andExpect(jsonPath("$.modelosLLM[1]").value("gpt-4o"));
        }

        @Test
        void deveConsultarDesempenhoDaAtividadeApenasAposConclusaoEPeloProfessorResponsavel_US15() throws Exception {
        Estudante segundoEstudante = estudanteRepository.save(
                new Estudante("121110003", "Mariana", "mariana@ccc.ufcg.edu.br")
        );
        turmaAtiva.adicionarEstudante(segundoEstudante);
        turmaAtiva = turmaRepository.save(turmaAtiva);

        ConfiguracaoLLM llmPadrao = new ConfiguracaoLLM(
                "grok-2-latest",
                "https://api.x.ai/v1/chat/completions",
                "xai-chave-secreta",
                true
        );

        Atividade atividade = atividadeRepository.save(
                new Atividade(
                        "Atividade 1 - Desempenho",
                        "Descrição",
                        LocalDateTime.now().plusDays(5),
                        turmaAtiva,
                        problemaAtivo,
                        estrategia,
                        llmPadrao
                )
        );

        // Submissão concluída do primeiro estudante (nota 9.0)
        Submissao s1 = new Submissao(1, "public class S1 { }", estudanteMatriculado, atividade);
        s1.enfileirar();
        s1.iniciarProcessamento();
        AvaliacaoModeloLLM m1 = new AvaliacaoModeloLLM(9.0, "Aplicou Strategy.", "Excelente.", true, llmPadrao);
        s1.concluir(new AvaliacaoFinal(9.0, "Aplicou Strategy.", "Excelente.", List.of(m1)));
        submissaoRepository.save(s1);

        // Submissão concluída do segundo estudante (nota 7.0)
        Submissao s2 = new Submissao(1, "public class S2 { }", segundoEstudante, atividade);
        s2.enfileirar();
        s2.iniciarProcessamento();
        AvaliacaoModeloLLM m2 = new AvaliacaoModeloLLM(7.0, "Faltou interface.", "Bom.", true, llmPadrao);
        s2.concluir(new AvaliacaoFinal(7.0, "Faltou interface.", "Bom.", List.of(m2)));
        submissaoRepository.save(s2);

        // 1) Atividade ainda ABERTA -> 409 Conflict
        mockMvc.perform(get("/atividades/{id}/desempenho", atividade.getId())
                        .param("matriculaProfessor", professor.getMatriculaDocente().getCodigo()))
                .andExpect(status().isConflict());

        // Encerra a atividade (status CONCLUIDA)
        mockMvc.perform(patch("/atividades/{id}/encerrar", atividade.getId()))
                .andExpect(status().isOk());

        // 2) Outro professor tentando acessar -> 403 Forbidden
        Professor outroProfessor = professorRepository.save(
                new Professor("SIAPE-99", "Prof. Bruno", "bruno@ufcg.edu.br")
        );
        mockMvc.perform(get("/atividades/{id}/desempenho", atividade.getId())
                        .param("matriculaProfessor", outroProfessor.getMatriculaDocente().getCodigo()))
                .andExpect(status().isForbidden());

        // 3) Professor responsável com atividade CONCLUIDA -> 200 OK
        mockMvc.perform(get("/atividades/{id}/desempenho", atividade.getId())
                        .param("matriculaProfessor", professor.getMatriculaDocente().getCodigo()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.atividadeId").value(atividade.getId()))
                .andExpect(jsonPath("$.tituloAtividade").value("Atividade 1 - Desempenho"))
                .andExpect(jsonPath("$.totalEstudantesTurma").value(2))
                .andExpect(jsonPath("$.totalEstudantesSubmeteram").value(2))
                .andExpect(jsonPath("$.totalAvaliacoesConcluidas").value(2))
                .andExpect(jsonPath("$.mediaNotas").value(8.0))
                .andExpect(jsonPath("$.maiorNota").value(9.0))
                .andExpect(jsonPath("$.menorNota").value(7.0))
                .andExpect(jsonPath("$.desempenhosIndividuais.length()").value(2));
        }
}
