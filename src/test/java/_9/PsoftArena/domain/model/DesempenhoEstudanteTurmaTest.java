package _9.PsoftArena.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import _9.PsoftArena.domain.model.DesempenhoEstudanteTurma.DesempenhoAtividade;

class DesempenhoEstudanteTurmaTest {

    private Professor professor;
    private Turma turma;
    private Estudante estudante;
    private Estudante outroEstudante;
    private Estudante estudanteDeFora;
    private Problema problema;
    private Estrategia estrategia;
    private ConfiguracaoLLM llmPadrao;

    @BeforeEach
    void setUp() {
        professor = new Professor("matdoc1", "prof1", "emailprof1");
        turma = new Turma("nomedics1", "periodo1", professor);

        estudante = new Estudante("mat1", "nomeEst1", "emailEst1");
        outroEstudante = new Estudante("mat2", "nomeEst2", "emailEst2");
        estudanteDeFora = new Estudante("mat3", "nomeEst3", "EmailEst3");
        turma.adicionarEstudante(estudante);
        turma.adicionarEstudante(outroEstudante);

        problema = new Problema(
                "Sistema Bancário",
                "Gerenciamento de contas e tarifas",
                "Permitir saque e depósito",
                "Aplicar padrão Strategy");

        estrategia = new Estrategia(
                "Análise GoF",
                TipoEstrategia.APLICACAO_DE_PADROES_DE_PROJETO,
                "Avalia aplicação de padrões de projeto",
                "Avalie o código Java verificando a correta aplicação dos padrões de projeto solicitados.");

        llmPadrao = new ConfiguracaoLLM(
                "grok-2-latest",
                "https://api.x.ai/v1/chat/completions",
                "xai-chave-secreta",
                true);
    }

    private Atividade criarAtividade(String titulo, int diasAtePrazo) {
        return new Atividade(
                titulo,
                "Descrição de " + titulo,
                LocalDateTime.now().plusDays(diasAtePrazo),
                turma,
                problema,
                estrategia,
                llmPadrao);
    }

    private Submissao submeter(Estudante autor, Atividade atividade, int versao) {
        return new Submissao(versao, "public class Solucao { }", autor, atividade);
    }

    private Submissao concluida(Estudante autor, Atividade atividade, int versao, double nota) {
        Submissao submissao = submeter(autor, atividade, versao);
        submissao.enfileirar();
        submissao.iniciarProcessamento();

        AvaliacaoModeloLLM avaliacaoModelo = new AvaliacaoModeloLLM(
                nota, "evidências", "justificativa", true, llmPadrao);
        AvaliacaoFinal avaliacaoFinal = new AvaliacaoFinal(
                nota, "evidências", "justificativa", List.of(avaliacaoModelo));

        submissao.concluir(avaliacaoFinal);
        return submissao;
    }

    private Submissao comFalha(Estudante autor, Atividade atividade, int versao) {
        Submissao submissao = submeter(autor, atividade, versao);
        submissao.enfileirar();
        submissao.iniciarProcessamento();
        submissao.registrarFalha("Falha simulada");
        return submissao;
    }

    @Test
    void deveLancarExcecaoQuandoEstudanteNaoPertenceATurma() {
        Atividade atividade = criarAtividade("atv1", 5);

        assertThrows(IllegalArgumentException.class,
                () -> new DesempenhoEstudanteTurma(turma, estudanteDeFora, List.of(atividade), List.of()));
    }

    @Test
    void deveLancarExcecaoQuandoTurmaOuEstudanteForemNulos() {
        assertThrows(IllegalArgumentException.class,
                () -> new DesempenhoEstudanteTurma(null, estudante, List.of(), List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new DesempenhoEstudanteTurma(turma, null, List.of(), List.of()));
    }

    @Test
    void deveLancarExcecaoQuandoListasForemNulas() {
        assertThrows(IllegalArgumentException.class,
                () -> new DesempenhoEstudanteTurma(turma, estudante, null, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> new DesempenhoEstudanteTurma(turma, estudante, List.of(), null));
    }

    @Test
    void atividadeSemSubmissaoDeveTerContagemZeroESituacaoENotaNulas() {
        Atividade atividade = criarAtividade("atv1", 5);

        DesempenhoEstudanteTurma desempenho =
                new DesempenhoEstudanteTurma(turma, estudante, List.of(atividade), List.of());

        assertEquals(1, desempenho.getAtividades().size());
        DesempenhoAtividade linha = desempenho.getAtividades().get(0);
        assertSame(atividade, linha.getAtividade());
        assertEquals(0, linha.getQuantidadeSubmissoes());
        assertNull(linha.getSituacaoUltimaSubmissao());
        assertNull(linha.getNota());
        assertFalse(linha.possuiNota());
    }

    @Test
    void deveApresentarTodasAsAtividadesInclusiveAsSemSubmissao() {
        Atividade a1 = criarAtividade("Atividade 1", 5);
        Atividade a2 = criarAtividade("Atividade 2", 6);
        Atividade a3 = criarAtividade("Atividade 3", 7);
        Submissao s1 = submeter(estudante, a1, 1);
        Submissao s3 = submeter(estudante, a3, 1);

        DesempenhoEstudanteTurma desempenho =
                new DesempenhoEstudanteTurma(turma, estudante, List.of(a1, a2, a3), List.of(s1, s3));

        assertEquals(3, desempenho.getAtividades().size());
        assertEquals(1, desempenho.getAtividades().get(0).getQuantidadeSubmissoes());
        assertEquals(0, desempenho.getAtividades().get(1).getQuantidadeSubmissoes());
        assertEquals(1, desempenho.getAtividades().get(2).getQuantidadeSubmissoes());
    }

    @Test
    void deveContarTodasAsVersoesDaAtividade() {
        Atividade atividade = criarAtividade("Atividade 1", 5);
        List<Submissao> submissoes = List.of(
                submeter(estudante, atividade, 1),
                submeter(estudante, atividade, 2),
                submeter(estudante, atividade, 3));

        DesempenhoEstudanteTurma desempenho =
                new DesempenhoEstudanteTurma(turma, estudante, List.of(atividade), submissoes);

        assertEquals(3, desempenho.getAtividades().get(0).getQuantidadeSubmissoes());
    }

    @Test
    void situacaoDeveSerADaUltimaVersaoEANotaDaUltimaVersaoConcluida() {
        Atividade atividade = criarAtividade("Atividade 1", 5);
        Submissao v1 = concluida(estudante, atividade, 1, 8.0);
        Submissao v2 = comFalha(estudante, atividade, 2);

        DesempenhoEstudanteTurma desempenho =
                new DesempenhoEstudanteTurma(turma, estudante, List.of(atividade), List.of(v1, v2));

        DesempenhoAtividade linha = desempenho.getAtividades().get(0);
        assertEquals(2, linha.getQuantidadeSubmissoes());
        assertEquals(StatusSubmissao.FALHA, linha.getSituacaoUltimaSubmissao());
        assertEquals(8.0, linha.getNota());
    }

    @Test
    void deveConsiderarANotaDaMaiorVersaoQuandoHaVariasConcluidas() {
        Atividade atividade = criarAtividade("Atividade 1", 5);
        Submissao v1 = concluida(estudante, atividade, 1, 5.0);
        Submissao v2 = concluida(estudante, atividade, 2, 9.0);

        // a ordem da lista não pode influenciar: a v2 vem antes de propósito
        DesempenhoEstudanteTurma desempenho =
                new DesempenhoEstudanteTurma(turma, estudante, List.of(atividade), List.of(v2, v1));

        DesempenhoAtividade linha = desempenho.getAtividades().get(0);
        assertEquals(9.0, linha.getNota());
        assertEquals(StatusSubmissao.CONCLUIDA, linha.getSituacaoUltimaSubmissao());
    }

    @Test
    void submissaoAindaNaoAvaliadaNaoDeveGerarNota() {
        Atividade atividade = criarAtividade("Atividade 1", 5);
        Submissao emProcessamento = submeter(estudante, atividade, 1);
        emProcessamento.enfileirar();
        emProcessamento.iniciarProcessamento();

        DesempenhoEstudanteTurma desempenho =
                new DesempenhoEstudanteTurma(turma, estudante, List.of(atividade), List.of(emProcessamento));

        DesempenhoAtividade linha = desempenho.getAtividades().get(0);
        assertEquals(StatusSubmissao.PROCESSANDO, linha.getSituacaoUltimaSubmissao());
        assertNull(linha.getNota());
    }

    @Test
    void deveCalcularMediaMaiorMenorEQuantidadeDeAtividadesAvaliadas() {
        Atividade a1 = criarAtividade("Atividade 1", 5);
        Atividade a2 = criarAtividade("Atividade 2", 6);
        Atividade a3 = criarAtividade("Atividade 3", 7);
        Atividade a4 = criarAtividade("Atividade 4 (sem nota)", 8);
        List<Submissao> submissoes = List.of(
                concluida(estudante, a1, 1, 6.0),
                concluida(estudante, a2, 1, 8.0),
                concluida(estudante, a3, 1, 10.0),
                submeter(estudante, a4, 1));

        DesempenhoEstudanteTurma desempenho =
                new DesempenhoEstudanteTurma(turma, estudante, List.of(a1, a2, a3, a4), submissoes);

        assertEquals(3, desempenho.getQuantidadeAtividadesAvaliadas());
        assertEquals(8.0, desempenho.getMediaNotas(), 0.0001);
        assertEquals(10.0, desempenho.getMaiorNota());
        assertEquals(6.0, desempenho.getMenorNota());
    }

    @Test
    void atividadeSemNotaNaoDeveEntrarNaMediaComoZero() {
        Atividade a1 = criarAtividade("Atividade 1", 5);
        Atividade a2 = criarAtividade("Atividade 2", 6);

        DesempenhoEstudanteTurma desempenho = new DesempenhoEstudanteTurma(
                turma, estudante, List.of(a1, a2), List.of(concluida(estudante, a1, 1, 7.0)));

        assertEquals(1, desempenho.getQuantidadeAtividadesAvaliadas());
        assertEquals(7.0, desempenho.getMediaNotas(), 0.0001);
        assertEquals(7.0, desempenho.getMenorNota());
    }

    @Test
    void semNenhumaNotaOsIndicadoresDevemSerNulosEAContagemZero() {
        Atividade a1 = criarAtividade("Atividade 1", 5);
        Atividade a2 = criarAtividade("Atividade 2", 6);

        DesempenhoEstudanteTurma desempenho = new DesempenhoEstudanteTurma(
                turma, estudante, List.of(a1, a2), List.of(submeter(estudante, a1, 1)));

        assertEquals(0, desempenho.getQuantidadeAtividadesAvaliadas());
        assertNull(desempenho.getMediaNotas());
        assertNull(desempenho.getMaiorNota());
        assertNull(desempenho.getMenorNota());
    }

    @Test
    void turmaSemAtividadesDeveGerarListaVaziaEIndicadoresNulos() {
        DesempenhoEstudanteTurma desempenho =
                new DesempenhoEstudanteTurma(turma, estudante, List.of(), List.of());

        assertTrue(desempenho.getAtividades().isEmpty());
        assertEquals(0, desempenho.getQuantidadeAtividadesAvaliadas());
        assertNull(desempenho.getMediaNotas());
    }

    @Test
    void deveIgnorarSubmissoesDeOutroEstudante() {
        Atividade atividade = criarAtividade("Atividade 1", 5);
        Submissao minha = concluida(estudante, atividade, 1, 6.0);
        Submissao doColega1 = concluida(outroEstudante, atividade, 1, 10.0);
        Submissao doColega2 = submeter(outroEstudante, atividade, 2);

        DesempenhoEstudanteTurma desempenho = new DesempenhoEstudanteTurma(
                turma, estudante, List.of(atividade), List.of(minha, doColega1, doColega2));

        DesempenhoAtividade linha = desempenho.getAtividades().get(0);
        assertEquals(1, linha.getQuantidadeSubmissoes());
        assertEquals(6.0, linha.getNota());
        assertEquals(6.0, desempenho.getMaiorNota());
    }

    @Test
    void deveOrdenarAsAtividadesPeloPrazoDeSubmissao() {
        Atividade tarde = criarAtividade("Prazo tarde", 20);
        Atividade cedo = criarAtividade("Prazo cedo", 2);
        Atividade meio = criarAtividade("Prazo meio", 10);

        DesempenhoEstudanteTurma desempenho = new DesempenhoEstudanteTurma(
                turma, estudante, List.of(tarde, cedo, meio), List.of());

        List<DesempenhoAtividade> linhas = desempenho.getAtividades();
        assertSame(cedo, linhas.get(0).getAtividade());
        assertSame(meio, linhas.get(1).getAtividade());
        assertSame(tarde, linhas.get(2).getAtividade());
    }
}