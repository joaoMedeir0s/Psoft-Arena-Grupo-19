package _9.PsoftArena.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class Ranking {

    private final List<ItemRanking> itens;

    public Ranking(Map<Estudante, Double> pontuacoes) {
        if (pontuacoes == null) {
            throw new IllegalArgumentException("As pontuações não podem ser nulas.");
        }

        Comparator<Map.Entry<Estudante, Double>> ordem = Comparator
                .comparing((Map.Entry<Estudante, Double> e) -> e.getValue()).reversed()
                .thenComparing(e -> e.getKey().getNome())
                .thenComparing(e -> e.getKey().getMatricula().getCodigo());

        List<Map.Entry<Estudante, Double>> ordenados = pontuacoes.entrySet().stream()
                .filter(e -> e.getKey() != null && e.getValue() != null)
                .map(e -> Map.entry(e.getKey(), arredondar(e.getValue())))
                .sorted(ordem)
                .toList();

        List<ItemRanking> resultado = new ArrayList<>();
        int posicao = 0;
        Double anterior = null;
        for (int i = 0; i < ordenados.size(); i++) {
            Map.Entry<Estudante, Double> atual = ordenados.get(i);
            if (anterior == null || Double.compare(atual.getValue(), anterior) != 0) {
                posicao = i + 1; // empate repete a posição; a seguinte "pula"
            }
            resultado.add(new ItemRanking(posicao, atual.getKey(), atual.getValue()));
            anterior = atual.getValue();
        }
        this.itens = List.copyOf(resultado);
    }

    private static double arredondar(double valor) {
        return BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public List<ItemRanking> getItens() {
        return itens;
    }

    public static class ItemRanking {

        private final int posicao;
        private final Estudante estudante;
        private final double pontuacao;

        ItemRanking(int posicao, Estudante estudante, double pontuacao) {
            this.posicao = posicao;
            this.estudante = estudante;
            this.pontuacao = pontuacao;
        }

        public int getPosicao() { return posicao; }
        public Estudante getEstudante() { return estudante; }
        public double getPontuacao() { return pontuacao; }
    }
}