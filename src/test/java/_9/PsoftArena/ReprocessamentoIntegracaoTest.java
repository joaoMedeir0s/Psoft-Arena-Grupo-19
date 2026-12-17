package _9.PsoftArena;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.web.server.ResponseStatusException;

import _9.PsoftArena.domain.model.Atividade;
import _9.PsoftArena.domain.model.ConfiguracaoLLM;
import _9.PsoftArena.domain.model.Estrategia;
import _9.PsoftArena.domain.model.Estudante;
import _9.PsoftArena.domain.model.Problema;
import _9.PsoftArena.domain.model.Professor;
import _9.PsoftArena.domain.model.StatusSubmissao;
import _9.PsoftArena.domain.model.Submissao;
import _9.PsoftArena.domain.model.TipoEstrategia;
import _9.PsoftArena.domain.model.Turma;
import _9.PsoftArena.dto.request.SubmissaoRequest;
import _9.PsoftArena.dto.response.SubmissaoResponse;
import _9.PsoftArena.repository.AtividadeRepository;
import _9.PsoftArena.repository.EstrategiaRepository;
import _9.PsoftArena.repository.EstudanteRepository;
import _9.PsoftArena.repository.ProblemaRepository;
import _9.PsoftArena.repository.ProfessorRepository;
import _9.PsoftArena.repository.SubmissaoRepository;
import _9.PsoftArena.repository.TurmaRepository;
import _9.PsoftArena.service.FilaAvaliacao;
import _9.PsoftArena.service.SubmissaoEnfileiradaEvent;
import _9.PsoftArena.service.SubmissaoService;

@SpringBootTest
@RecordApplicationEvents
class ReprocessamentoIntegracaoTest {

    @Autowired SubmissaoService service;
    @Autowired SubmissaoRepository submissaoRepository;
    @Autowired ApplicationEvents events;

    @Autowired ProfessorRepository professorRepository;
    @Autowired EstudanteRepository estudanteRepository;
    @Autowired TurmaRepository turmaRepository;
    @Autowired ProblemaRepository problemaRepository;
    @Autowired EstrategiaRepository estrategiaRepository;
    @Autowired AtividadeRepository atividadeRepository;

    // Impede o worker de processar sozinho durante o teste
    @MockBean FilaAvaliacao listenerDoWorker;   // AJUSTAR: classe do listener

    private final String codigoOriginal = "public class A {}";
    private String matriculaProfessor;
    private String matriculaOutroProfessor;
    private Long submissaoId;

    @BeforeEach
    void montarCenario() {
        String sufixo = String.valueOf(System.nanoTime());

        Professor prof = professorRepository.save(
                new Professor("PROF" + sufixo, "Prof Teste", "prof" + sufixo + "@teste.com"));
        professorRepository.save(
                new Professor("OUTRO" + sufixo, "Outro Prof", "outro" + sufixo + "@teste.com"));

        Estudante est = estudanteRepository.save(
                new Estudante("EST" + sufixo, "Aluno Teste", "aluno" + sufixo + "@teste.com"));

        Turma turma = new Turma("Turma A", "2026.2", prof);
        turma.adicionarEstudante(est);
        turma = turmaRepository.save(turma);

        Problema problema = problemaRepository.save(
                new Problema("Problema", "Descrição", "RF", "RP"));

        Estrategia estrategia = estrategiaRepository.save(
                new Estrategia("Estratégia", TipoEstrategia.CODE_SMELLS, "Descrição", "Prompt"));

        ConfiguracaoLLM llm = new ConfiguracaoLLM("modelo", "http://localhost", "chave", true);

        Atividade atividade = atividadeRepository.save(
                new Atividade("Atividade", "Descrição",
                        LocalDateTime.now().plusDays(7),
                        turma, problema, estrategia, llm));

        matriculaProfessor = "PROF" + sufixo;
        matriculaOutroProfessor = "OUTRO" + sufixo;

        SubmissaoResponse criada = service.criarSubmissao(
                new SubmissaoRequest("EST" + sufixo, atividade.getId(), codigoOriginal));
        submissaoId = criada.id();

        service.registrarFalha(submissaoId, "Falha simulada");
    }

    @Test
    void reprocessarVoltaParaEmFilaMantendoCodigoEHistorico() {
        long totalAntes = submissaoRepository.count();
        int historicoAntes = submissaoRepository.findById(submissaoId).orElseThrow()
                .getHistoricoStatus().size();

        service.reprocessar(submissaoId, matriculaProfessor);

        Submissao s = submissaoRepository.findById(submissaoId).orElseThrow();
        assertEquals(StatusSubmissao.EM_FILA, s.getStatusAtual());
        assertEquals(codigoOriginal, s.getCodigoFonte());
        assertEquals(historicoAntes + 1, s.getHistoricoStatus().size());
        assertEquals(totalAntes, submissaoRepository.count());
    }

    @Test
    void reprocessarPublicaEventoParaVoltarAFila() {
        long antes = events.stream(SubmissaoEnfileiradaEvent.class).count();

        service.reprocessar(submissaoId, matriculaProfessor);

        assertEquals(antes + 1, events.stream(SubmissaoEnfileiradaEvent.class).count());
    }

    @Test
    void professorDeOutraTurmaRecebe403EStatusNaoMuda() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.reprocessar(submissaoId, matriculaOutroProfessor));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        assertEquals(StatusSubmissao.FALHA,
                submissaoRepository.findById(submissaoId).orElseThrow().getStatusAtual());
    }

    @Test
    void professorInexistenteRecebe404() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.reprocessar(submissaoId, "NAO-EXISTE"));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void segundoReprocessamentoSeguidoRecebe409() {
        service.reprocessar(submissaoId, matriculaProfessor);   // agora EM_FILA

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.reprocessar(submissaoId, matriculaProfessor));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void duasFalhasEDoisReprocessamentosPreservamTodasAsTentativas() {
        service.reprocessar(submissaoId, matriculaProfessor);
        service.iniciarProcessamento(submissaoId);               // tentativaAtual = 1
        service.registrarFalha(submissaoId, "Segunda falha");
        service.reprocessar(submissaoId, matriculaProfessor);

        Submissao s = submissaoRepository.findById(submissaoId).orElseThrow();
        assertEquals(1, s.getTentativaAtual());
        assertEquals(StatusSubmissao.EM_FILA, s.getStatusAtual());

        long falhas = s.getHistoricoStatus().stream()
                .filter(h -> h.getStatusNovo() == StatusSubmissao.FALHA)
                .count();
        assertEquals(2, falhas);
    }
}