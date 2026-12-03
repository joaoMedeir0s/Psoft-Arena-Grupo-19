package _9.PsoftArena.dto.response;

import java.util.List;

import _9.PsoftArena.domain.model.RelatorioDesempenhoAtividade;

public record RelatorioDesempenhoAtividadeResponse(
        Long atividadeId,
        String tituloAtividade,
        int totalEstudantesTurma,
        int totalEstudantesSubmeteram,
        int totalAvaliacoesConcluidas,
        double mediaNotas,
        double maiorNota,
        double menorNota,
        List<DesempenhoEstudanteResponse> desempenhosIndividuais
) {
    public static RelatorioDesempenhoAtividadeResponse from(RelatorioDesempenhoAtividade relatorio) {
        List<DesempenhoEstudanteResponse> individuais = relatorio.getDesempenhosIndividuais()
                .stream()
                .map(DesempenhoEstudanteResponse::from)
                .toList();

        return new RelatorioDesempenhoAtividadeResponse(
                relatorio.getAtividade().getId(),
                relatorio.getAtividade().getTitulo(),
                relatorio.getTotalEstudantesTurma(),
                relatorio.getTotalEstudantesSubmeteram(),
                relatorio.getTotalAvaliacoesConcluidas(),
                relatorio.getMediaNotas(),
                relatorio.getMaiorNota(),
                relatorio.getMenorNota(),
                individuais
        );
    }
}