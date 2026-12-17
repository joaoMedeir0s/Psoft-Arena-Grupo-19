package _9.PsoftArena.domain.model;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FeedBackAvaliacaoTest {

    private Estudante estudante;
    private AvaliacaoFinal avaliacaoFinal;

    @BeforeEach
    void setUp() {
        estudante = new Estudante("123110001", "Ana Silva", "ana@ufcg.edu.br");
        AvaliacaoModeloLLM itemModelo = mock(AvaliacaoModeloLLM.class);
        avaliacaoFinal = new AvaliacaoFinal(
                8.5,
                "Critérios atendidos",
                "Boa organização do código",
                List.of(itemModelo)
        );
    }

    @Test
    void deveCriarFeedBackAvaliacaoValido() {
        FeedBackAvaliacao feedback = new FeedBackAvaliacao(
                avaliacaoFinal,
                estudante,
                true,
                "Concordo com a avaliação."
        );

        assertEquals(avaliacaoFinal, feedback.getAvaliacaoFinal());
        assertEquals(estudante, feedback.getEstudante());
        assertTrue(feedback.isConcordo());
        assertEquals("Concordo com a avaliação.", feedback.getComentario());
        assertNotNull(feedback.getDataHoraEnvio());
    }

    @Test
    void deveRejeitarAvaliacaoFinalNula() {
        assertThrows(IllegalArgumentException.class, () ->
                new FeedBackAvaliacao(null, estudante, true, "Comentário"));
    }

    @Test
    void deveRejeitarEstudanteNulo() {
        assertThrows(IllegalArgumentException.class, () ->
                new FeedBackAvaliacao(avaliacaoFinal, null, false, "Comentário"));
    }

    @Test
    void devePermitirMultiplosFeedbacksParaMesmaAvaliacao() {
        FeedBackAvaliacao primeiro = new FeedBackAvaliacao(
                avaliacaoFinal,
                estudante,
                false,
                "Discordo do critério 2."
        );
        FeedBackAvaliacao segundo = new FeedBackAvaliacao(
                avaliacaoFinal,
                estudante,
                true,
                "Revendo, a justificativa faz sentido."
        );

        assertNotSame(primeiro, segundo);
        assertFalse(primeiro.isConcordo());
        assertTrue(segundo.isConcordo());
        assertEquals(primeiro.getAvaliacaoFinal(), segundo.getAvaliacaoFinal());
    }
}
