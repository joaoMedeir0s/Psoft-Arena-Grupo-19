package _9.PsoftArena.domain.model;

import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import lombok.Getter;

@Getter
public class DesempenhoEstudanteTurma {

    private Turma turma;
    private Estudante estudante;
    private List<DesempenhoAtividade> atividades;
    private List<Submissao> submissoes;
    private int quantidadeAtividadesAvaliadas;
    private Double maiorNota;
    private Double mediaNotas;
    private Double menorNota;

    public DesempenhoEstudanteTurma(Turma turma, Estudante estudante, List<Atividade> atividades, List<Submissao> submissoes) {
        if (turma == null) {
            throw new IllegalArgumentException("A turma não pode ser nula.");
        }

        if (estudante == null) {
            throw new IllegalArgumentException("O estudante não pode ser nulo.");
        }

        if (atividades == null) {
            throw new IllegalArgumentException("A lista de atividades não pode ser nula.");
        }

        if (submissoes == null) {
            throw new IllegalArgumentException("A lista de submissões não pode ser nula.");
        }

        if (!turma.getEstudantes().contains(estudante)) {
            throw new IllegalArgumentException("O estudante não pertence à turma especificada.");
        }

        this.turma = turma;
        this.estudante = estudante;
        Map<Atividade, List<Submissao>> submissoesPorAtividade = mapearSubmissoesPorAtividade(estudante, atividades, submissoes);

        this.atividades = atividades.stream()
                .sorted(Comparator.comparing(Atividade::getPrazoSubmissao))
                .map(a -> new DesempenhoAtividade(a, submissoesPorAtividade.get(a)))
                .toList();
        
        DoubleSummaryStatistics stats = this.atividades.stream()
            .filter(DesempenhoAtividade::possuiNota)
            .mapToDouble(DesempenhoAtividade::getNota)
            .summaryStatistics();

        this.quantidadeAtividadesAvaliadas = (int) stats.getCount();
        this.mediaNotas = stats.getCount() > 0 ? stats.getAverage() : null;
        this.maiorNota  = stats.getCount() > 0 ? stats.getMax() : null;
        this.menorNota  = stats.getCount() > 0 ? stats.getMin() : null;
        this.submissoes = submissoes;
    }

    public int getQuantidadeSubmissoes() {
        return submissoes.size();
    }

    public StatusSubmissao getStatusSubmissao(Submissao submissao) {
        if (submissoes.contains(submissao)) {
            return submissao.getStatusAtual();
        } else {
            throw new IllegalArgumentException("A submissão não pertence a este estudante na turma especificada.");
        }
    }

    public Turma getTurma() {
        return turma;
    }

    private Map<Atividade, List<Submissao>> mapearSubmissoesPorAtividade(Estudante estudante, List<Atividade> atividades, List<Submissao> submissoes) {
        Map<Atividade, List<Submissao>> mapa = new HashMap<>();
        for (Atividade atividade : atividades) {
            List<Submissao> submissoesAtividade = submissoes.stream()
                    .filter(submissao -> submissao.getAtividade().equals(atividade) && submissao.getEstudante().equals(estudante))
                    .collect(Collectors.toList());
            mapa.put(atividade, submissoesAtividade);
        }
        return mapa;
    }

    @Getter
    public static class DesempenhoAtividade {

        private final Atividade atividade;
        private final int quantidadeSubmissoes;
        private final StatusSubmissao situacaoUltimaSubmissao; 
        private final Double nota;                             

        DesempenhoAtividade(Atividade atividade, List<Submissao> submissoes) {
            Comparator<Submissao> porVersao = Comparator.comparingInt(Submissao::getVersao);

            this.atividade = atividade;
            this.quantidadeSubmissoes = submissoes.size();

            this.situacaoUltimaSubmissao = submissoes.stream()
                    .max(porVersao)
                    .map(Submissao::getStatusAtual)
                    .orElse(null);

            this.nota = submissoes.stream()
                    .filter(Submissao::isResultadoDisponivel)
                    .max(porVersao)
                    .map(s -> s.getAvaliacaoFinal().getNota())
                    .orElse(null);
        }

        public boolean possuiNota() {
            return nota != null;
        }
    }
}
