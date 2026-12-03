package _9.PsoftArena.domain.model;

import java.util.Collections;
import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import lombok.Getter;

@Getter
public class RelatorioDesempenhoAtividade {

    private Atividade atividade;
    private int totalEstudantesTurma;
    private int totalEstudantesSubmeteram;
    private int totalAvaliacoesConcluidas;
    private double mediaNotas;
    private double maiorNota;
    private double menorNota;
    private List<DesempenhoEstudante> desempenhosIndividuais;

    public RelatorioDesempenhoAtividade(Atividade atividade, List<Submissao> submissoesDaAtividade) {
        if (atividade == null) {
            throw new IllegalArgumentException("A atividade não pode ser nula.");
        }
        if (!atividade.podeConsultarDesempenho()) {
            throw new IllegalStateException("O desempenho só pode ser consultado para atividades concluídas (US15).");
        }
        if (submissoesDaAtividade == null) {
            throw new IllegalArgumentException("A lista de submissões não pode ser nula.");
        }

        this.atividade = atividade;
        Set<Estudante> estudantesTurma = atividade.getTurma().getEstudantes();
        this.totalEstudantesTurma = estudantesTurma.size();

        this.desempenhosIndividuais = estudantesTurma.stream()
                .sorted(Comparator.comparing(Estudante::getNome))
                .map(estudante -> criarDesempenhoEstudante(estudante, submissoesDaAtividade))
                .toList();

        this.totalEstudantesSubmeteram = (int) this.desempenhosIndividuais.stream()
                .filter(d -> d.getSubmissaoConsiderada() != null)
                .count();

        List<DesempenhoEstudante> avaliados = this.desempenhosIndividuais.stream()
                .filter(DesempenhoEstudante::possuiAvaliacaoConcluida)
                .toList();

        this.totalAvaliacoesConcluidas = avaliados.size();

        if (!avaliados.isEmpty()) {
            DoubleSummaryStatistics stats = avaliados.stream()
                    .mapToDouble(DesempenhoEstudante::getNotaObtida)
                    .summaryStatistics();

            this.mediaNotas = stats.getAverage();
            this.maiorNota = stats.getMax();
            this.menorNota = stats.getMin();
        } else {
            this.mediaNotas = 0.0;
            this.maiorNota = 0.0;
            this.menorNota = 0.0;
        }
    }

    private DesempenhoEstudante criarDesempenhoEstudante(
            Estudante estudante,
            List<Submissao> submissoesDaAtividade) {

        List<Submissao> submissoesEstudante = submissoesDaAtividade.stream()
                .filter(s -> Objects.equals(s.getEstudante(), estudante))
                .toList();

        // Prioriza a última versão com avaliação concluída
        Optional<Submissao> ultimaConcluida = submissoesEstudante.stream()
                .filter(s -> s.getStatusAtual() == StatusSubmissao.CONCLUIDA
                          && s.getAvaliacaoFinal() != null)
                .max(Comparator.comparingInt(Submissao::getVersao));

        if (ultimaConcluida.isPresent()) {
            Submissao sub = ultimaConcluida.get();
            return new DesempenhoEstudante(estudante, sub, sub.getAvaliacaoFinal());
        }

        // Caso não possua avaliação concluída, considera a última submissão enviada (se existir)
        Submissao ultimaEnviada = submissoesEstudante.stream()
                .max(Comparator.comparingInt(Submissao::getVersao))
                .orElse(null);

        return new DesempenhoEstudante(estudante, ultimaEnviada, null);
    }

    public List<DesempenhoEstudante> getDesempenhosIndividuais() {
        return Collections.unmodifiableList(desempenhosIndividuais);
    }
}