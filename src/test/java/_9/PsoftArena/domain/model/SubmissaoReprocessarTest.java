package _9.PsoftArena.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SubmissaoReprocessarTest {

    private Submissao submissao;
    private NotificadorSubmissao notificador;

    @BeforeEach
    void setUp() {
        Atividade atividade = mock(Atividade.class);
        Turma turma = mock(Turma.class);
        Estudante estudante = mock(Estudante.class);

        when(atividade.podeReceberSubmissoes()).thenReturn(true);
        when(atividade.getTurma()).thenReturn(turma);
        when(turma.podeParticiparAtividade(estudante)).thenReturn(true);

        submissao = new Submissao(1, "class A {}", estudante, atividade);
        notificador = mock(NotificadorSubmissao.class);
        submissao.adicionarObservador(notificador);

        submissao.enfileirar();
        submissao.iniciarProcessamento();
        submissao.registrarFalha("erro simulado");
    }

    @Test
    void reprocessarDeFalhaVoltaParaEmFila() {
        String codigoAntes = submissao.getCodigoFonte();
        int historicoAntes = submissao.getHistoricoStatus().size();
        reset(notificador);

        submissao.reprocessar();

        assertEquals(StatusSubmissao.EM_FILA, submissao.getStatusAtual());
        assertEquals(codigoAntes, submissao.getCodigoFonte());
        assertEquals(historicoAntes + 1, submissao.getHistoricoStatus().size());
        verify(notificador, times(1)).notificarMudancaStatus(submissao);
    }

    @Test
    void reprocessarForaDeFalhaLancaExcecao() {
        submissao.reprocessar(); // agora está EM_FILA

        assertThrows(IllegalStateException.class, () -> submissao.reprocessar());
        assertEquals(StatusSubmissao.EM_FILA, submissao.getStatusAtual());
    }

    @Test
    void historicoPreservaTentativasAnteriores() {
        submissao.reprocessar();
        submissao.iniciarProcessamento();
        submissao.registrarFalha("outra falha");
        submissao.reprocessar();

        assertEquals(2, submissao.getTentativaAtual());
        assertEquals(StatusSubmissao.EM_FILA, submissao.getStatusAtual());
    }
}
