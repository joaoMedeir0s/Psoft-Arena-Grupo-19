package _9.PsoftArena.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import _9.PsoftArena.domain.model.Professor;
import _9.PsoftArena.domain.model.Submissao;
import _9.PsoftArena.repository.AtividadeRepository;
import _9.PsoftArena.repository.EstudanteRepository;
import _9.PsoftArena.repository.ProfessorRepository;
import _9.PsoftArena.repository.SubmissaoRepository;

@ExtendWith(MockitoExtension.class)
class SubmissaoServiceReprocessarTest {

    @Mock SubmissaoRepository submissaoRepository;
    @Mock AtividadeRepository atividadeRepository;
    @Mock EstudanteRepository estudanteRepository;
    @Mock ProfessorRepository professorRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @Mock FilaAvaliacao filaAvaliacao;

    SubmissaoService service;

    @BeforeEach
    void setUp() {
        service = new SubmissaoService(submissaoRepository, atividadeRepository,
                estudanteRepository, professorRepository,
                List.of(), eventPublisher, filaAvaliacao);
    }

    @Test
    void professorInexistenteRetorna404() {
        when(professorRepository.findById(any())).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.reprocessar(1L, "99999"));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void professorDeOutraTurmaRetorna403() {
        Professor professor = mock(Professor.class);
        Submissao submissao = mock(Submissao.class, RETURNS_DEEP_STUBS);

        when(professorRepository.findById(any())).thenReturn(Optional.of(professor));
        when(submissaoRepository.findById(1L)).thenReturn(Optional.of(submissao));
        when(submissao.getAtividade().getTurma().isResponsavel(any())).thenReturn(false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.reprocessar(1L, "12345"));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verify(submissao, never()).reprocessar();
    }

    @Test
    void statusInvalidoRetorna409() {
        Professor professor = mock(Professor.class);
        Submissao submissao = mock(Submissao.class, RETURNS_DEEP_STUBS);

        when(professorRepository.findById(any())).thenReturn(Optional.of(professor));
        when(submissaoRepository.findById(1L)).thenReturn(Optional.of(submissao));
        when(submissao.getAtividade().getTurma().isResponsavel(any())).thenReturn(true);
        doThrow(new IllegalStateException("precisa estar em FALHA")).when(submissao).reprocessar();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.reprocessar(1L, "12345"));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void caminhoFelizSalvaEPublicaEvento() {
        Professor professor = mock(Professor.class);
        Submissao submissao = mock(Submissao.class, RETURNS_DEEP_STUBS);

        when(professorRepository.findById(any())).thenReturn(Optional.of(professor));
        when(submissaoRepository.findById(1L)).thenReturn(Optional.of(submissao));
        when(submissao.getAtividade().getTurma().isResponsavel(any())).thenReturn(true);
        when(submissao.getId()).thenReturn(1L);

        service.reprocessar(1L, "12345");

        verify(submissao).reprocessar();
        verify(submissaoRepository).save(submissao);
        verify(eventPublisher).publishEvent(any(SubmissaoEnfileiradaEvent.class));
    }
}
