package _9.PsoftArena.domain.model;

import static org.junit.jupiter.api.Assertions.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import _9.PsoftArena.domain.model.Ranking.ItemRanking;

class RankingTest {

    private Estudante estudante(String matricula, String nome) {
        return new Estudante(matricula, nome, nome.toLowerCase());
    }

    private List<Integer> posicoes(Ranking ranking) {
        return ranking.getItens().stream().map(ItemRanking::getPosicao).toList();
    }

    private List<String> nomes(Ranking ranking) {
        return ranking.getItens().stream().map(i -> i.getEstudante().getNome()).toList();
    }

    @Test
    void deveOrdenarPorPontuacaoDecrescenteSemEmpate() {
        Map<Estudante, Double> pontuacoes = new LinkedHashMap<>();
        pontuacoes.put(estudante("1", "Ana"), 9.0);
        pontuacoes.put(estudante("2", "Bruno"), 7.0);
        pontuacoes.put(estudante("3", "Carla"), 8.0);

        Ranking ranking = new Ranking(pontuacoes);

        assertEquals(List.of("Ana", "Carla", "Bruno"), nomes(ranking));
        assertEquals(List.of(1, 2, 3), posicoes(ranking));
    }

    @Test
    void empateNoMeioDeveRepetirAPosicaoEPularASeguinte() {
        Map<Estudante, Double> pontuacoes = new LinkedHashMap<>();
        pontuacoes.put(estudante("1", "Ana"), 9.0);
        pontuacoes.put(estudante("2", "Bruno"), 8.0);
        pontuacoes.put(estudante("3", "Carla"), 8.0);
        pontuacoes.put(estudante("4", "Davi"), 7.0);

        Ranking ranking = new Ranking(pontuacoes);

        assertEquals(List.of(1, 2, 2, 4), posicoes(ranking));
    }

    @Test
    void empateNoTopoDeveDarPosicaoUmParaTodosOsEmpatadosEPularASeguinte() {
        Map<Estudante, Double> pontuacoes = new LinkedHashMap<>();
        pontuacoes.put(estudante("1", "Ana"), 10.0);
        pontuacoes.put(estudante("2", "Bruno"), 10.0);
        pontuacoes.put(estudante("3", "Carla"), 8.0);

        assertEquals(List.of(1, 1, 3), posicoes(new Ranking(pontuacoes)));
    }

    @Test
    void todosEmpatadosDevemFicarNaPrimeiraPosicao() {
        Map<Estudante, Double> pontuacoes = new LinkedHashMap<>();
        pontuacoes.put(estudante("1", "Ana"), 10.0);
        pontuacoes.put(estudante("2", "Bruno"), 10.0);
        pontuacoes.put(estudante("3", "Carla"), 10.0);

        assertEquals(List.of(1, 1, 1), posicoes(new Ranking(pontuacoes)));
    }

    @Test
    void empatadosDevemSerDesempatadosPorNomeNaOrdemDeExibicao() {
        Map<Estudante, Double> pontuacoes = new LinkedHashMap<>();
        pontuacoes.put(estudante("1", "Bruno"), 8.0);
        pontuacoes.put(estudante("2", "Ana"), 8.0);

        Ranking ranking = new Ranking(pontuacoes);

        assertEquals(List.of("Ana", "Bruno"), nomes(ranking));
        assertEquals(List.of(1, 1), posicoes(ranking));
    }

    @Test
    void nomesIguaisDevemSerDesempatadosPelaMatricula() {
        Map<Estudante, Double> pontuacoes = new LinkedHashMap<>();
        pontuacoes.put(estudante("2", "Ana"), 8.0);
        pontuacoes.put(estudante("1", "Ana"), 8.0);

        Ranking ranking = new Ranking(pontuacoes);

        assertEquals("1", ranking.getItens().get(0).getEstudante().getMatricula().getCodigo());
        assertEquals("2", ranking.getItens().get(1).getEstudante().getMatricula().getCodigo());
    }

    @Test
    void estudanteSemPontuacaoDeveFicarForaDoRanking() {
        Map<Estudante, Double> pontuacoes = new LinkedHashMap<>();
        pontuacoes.put(estudante("1", "Ana"), 9.0);
        pontuacoes.put(estudante("2", "Bruno"), null);

        Ranking ranking = new Ranking(pontuacoes);

        assertEquals(List.of("Ana"), nomes(ranking));
    }

    @Test
    void rankingSemPontuacoesDeveSerVazio() {
        assertTrue(new Ranking(new LinkedHashMap<>()).getItens().isEmpty());
    }

    @Test
    void pontuacoesDevemSerArredondadasParaDuasCasasAntesDeComparar() {
        Map<Estudante, Double> pontuacoes = new LinkedHashMap<>();
        pontuacoes.put(estudante("1", "Ana"), 7.333);
        pontuacoes.put(estudante("2", "Bruno"), 7.334);

        Ranking ranking = new Ranking(pontuacoes);

        assertEquals(List.of(1, 1), posicoes(ranking));
        assertEquals(7.33, ranking.getItens().get(0).getPontuacao());
    }

    @Test
    void ordemDeEntradaNaoDeveInfluenciarOResultado() {
        Estudante ana = estudante("1", "Ana");
        Estudante bruno = estudante("2", "Bruno");
        Estudante carla = estudante("3", "Carla");

        Map<Estudante, Double> umaOrdem = new LinkedHashMap<>();
        umaOrdem.put(ana, 8.0);
        umaOrdem.put(bruno, 8.0);
        umaOrdem.put(carla, 9.0);

        Map<Estudante, Double> outraOrdem = new LinkedHashMap<>();
        outraOrdem.put(carla, 9.0);
        outraOrdem.put(bruno, 8.0);
        outraOrdem.put(ana, 8.0);

        Ranking primeiro = new Ranking(umaOrdem);
        Ranking segundo = new Ranking(outraOrdem);

        assertEquals(nomes(primeiro), nomes(segundo));
        assertEquals(posicoes(primeiro), posicoes(segundo));
    }

    @Test
    void deveLancarExcecaoQuandoAsPontuacoesForemNulas() {
        assertThrows(IllegalArgumentException.class, () -> new Ranking(null));
    }
}