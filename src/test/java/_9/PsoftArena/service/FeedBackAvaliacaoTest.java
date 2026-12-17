package _9.PsoftArena.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import _9.PsoftArena.domain.model.AvaliacaoFinal;
import _9.PsoftArena.domain.model.AvaliacaoModeloLLM;
import _9.PsoftArena.domain.model.Estudante;
import _9.PsoftArena.domain.model.FeedBackAvaliacao;
import _9.PsoftArena.domain.model.Matricula;
import _9.PsoftArena.domain.model.Professor;
import _9.PsoftArena.domain.model.StatusSubmissao;
import _9.PsoftArena.domain.model.Submissao;
import _9.PsoftArena.domain.model.Turma;
import _9.PsoftArena.repository.EstudanteRepository;
import _9.PsoftArena.repository.FeedBackAvaliacaoRepository;
import _9.PsoftArena.repository.ProfessorRepository;
import _9.PsoftArena.repository.SubmissaoRepository;

@ExtendWith(MockitoExtension.class)
class FeedBackAvaliacaoServiceTest {

    @Mock
    private FeedBackAvaliacaoRepository feedBackAvaliacaoRepository;

    @Mock
    private SubmissaoRepository submissaoRepository;

    @Mock
    private EstudanteRepository estudanteRepository;

    @Mock
    private ProfessorRepository professorRepository;

    @InjectMocks
    private FeedBackAvaliacaoService feedBackAvaliacaoService;

    private Estudante estudante;
    private AvaliacaoFinal avaliacaoFinal;

    @BeforeEach
    void setUp() {
        estudante = new Estudante("123110001", "Ana Silva", "ana@ufcg.edu.br");
        AvaliacaoModeloLLM item = mock(AvaliacaoModeloLLM.class);
        avaliacaoFinal = new AvaliacaoFinal(
                9.0,
                "Critérios OK",
                "Bom desempenho",
                List.of(item)
        );
        ReflectionTestUtils.setField(avaliacaoFinal, "id", 50L);
    }

    private Submissao criarSubmissaoConcluida() {
        Submissao submissao = mock(Submissao.class);
        when(submissao.getEstudante()).thenReturn(estudante);
        when(submissao.getStatusAtual()).thenReturn(StatusSubmissao.CONCLUIDA);
        when(submissao.getAvaliacaoFinal()).thenReturn(avaliacaoFinal);
        return submissao;
    }

    @Test
    void deveEnviarFeedbackQuandoSubmissaoEstiverConcluidaEPertencerAoEstudante() {
        Submissao submissaoConcluida = criarSubmissaoConcluida();
        when(submissaoRepository.findById(10L)).thenReturn(Optional.of(submissaoConcluida));
        when(estudanteRepository.findById(any(Matricula.class))).thenReturn(Optional.of(estudante));
        when(feedBackAvaliacaoRepository.save(any(FeedBackAvaliacao.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        FeedBackAvaliacao salvo = feedBackAvaliacaoService.enviarFeedback(
                10L,
                "123110001",
                true,
                "Concordo com a avaliação."
        );

        assertNotNull(salvo);
        assertEquals(avaliacaoFinal, salvo.getAvaliacaoFinal());
        assertEquals(estudante, salvo.getEstudante());
        assertTrue(salvo.isConcordo());
        assertEquals("Concordo com a avaliação.", salvo.getComentario());
        verify(feedBackAvaliacaoRepository).save(any(FeedBackAvaliacao.class));
    }

    @Test
    void deveRejeitarFeedbackQuandoSubmissaoNaoPertencerAoEstudante() {
        Submissao submissaoDeOutro = mock(Submissao.class);
        when(submissaoDeOutro.getEstudante()).thenReturn(estudante);

        Estudante outroEstudante = new Estudante("123110099", "Bruno Costa", "bruno@ufcg.edu.br");

        when(submissaoRepository.findById(10L)).thenReturn(Optional.of(submissaoDeOutro));
        when(estudanteRepository.findById(any(Matricula.class))).thenReturn(Optional.of(outroEstudante));

        assertThrows(IllegalArgumentException.class, () -> feedBackAvaliacaoService.enviarFeedback(
                10L,
                "123110099",
                false,
                "Tentativa de outro aluno"
        ));

        verify(feedBackAvaliacaoRepository, never()).save(any());
    }

    @Test
    void deveRejeitarFeedbackQuandoSubmissaoNaoEstiverConcluida() {
        Submissao pendente = mock(Submissao.class);
        when(pendente.getEstudante()).thenReturn(estudante);
        when(pendente.getStatusAtual()).thenReturn(StatusSubmissao.PROCESSANDO);

        when(submissaoRepository.findById(20L)).thenReturn(Optional.of(pendente));
        when(estudanteRepository.findById(any(Matricula.class))).thenReturn(Optional.of(estudante));

        assertThrows(IllegalStateException.class, () -> feedBackAvaliacaoService.enviarFeedback(
                20L,
                "123110001",
                false,
                "Ainda não concluída"
        ));

        verify(feedBackAvaliacaoRepository, never()).save(any());
    }

    @Test
    void deveLancarExcecaoQuandoSubmissaoNaoExistir() {
        when(submissaoRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> feedBackAvaliacaoService.enviarFeedback(
                999L,
                "123110001",
                true,
                "Inexistente"
        ));
    }

    @Test
    void deveBuscarFeedbacksPorEstudante() {
        FeedBackAvaliacao fb = new FeedBackAvaliacao(avaliacaoFinal, estudante, true, "OK");
        when(estudanteRepository.existsById(any(Matricula.class))).thenReturn(true);
        when(feedBackAvaliacaoRepository.findByEstudanteMatriculaOrderByDataHoraEnvioDesc(any(Matricula.class)))
                .thenReturn(List.of(fb));

        List<FeedBackAvaliacao> resultado = feedBackAvaliacaoService.listarFeedbacksDoEstudante("123110001");

        assertEquals(1, resultado.size());
        assertEquals("OK", resultado.get(0).getComentario());
    }

    @Test
    void deveBuscarFeedbacksPorProfessor() {
        Professor professor = mock(Professor.class);
        Turma turma = mock(Turma.class);
        when(turma.getEstudantes()).thenReturn(Set.of(estudante));
        when(professor.getTurmas()).thenReturn(Set.of(turma));

        FeedBackAvaliacao fb = new FeedBackAvaliacao(avaliacaoFinal, estudante, false, "Revisar item 1");

        when(professorRepository.findById(any(Matricula.class))).thenReturn(Optional.of(professor));
        when(feedBackAvaliacaoRepository.findByEstudanteOrderByDataHoraEnvioDesc(estudante))
                .thenReturn(List.of(fb));

        List<FeedBackAvaliacao> resultado = feedBackAvaliacaoService.listarFeedbacksDasTurmasDoProfessor("200100");

        assertEquals(1, resultado.size());
        assertEquals("Revisar item 1", resultado.get(0).getComentario());
    }
}
