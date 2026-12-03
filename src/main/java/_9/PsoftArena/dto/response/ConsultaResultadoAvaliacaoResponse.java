package _9.PsoftArena.dto.response;

import _9.PsoftArena.domain.model.ConsultaResultadoAvaliacao;
import _9.PsoftArena.domain.model.StatusSubmissao;

public record ConsultaResultadoAvaliacaoResponse(
        Long submissaoId,
        int versao,
        StatusSubmissao situacaoAvaliacao,
        double nota,
        String justificativa,
        String evidencias
) {
    public static ConsultaResultadoAvaliacaoResponse from(ConsultaResultadoAvaliacao consulta) {
        return new ConsultaResultadoAvaliacaoResponse(
                consulta.getSubmissaoId(),
                consulta.getVersao(),
                consulta.getSituacaoAvaliacao(),
                consulta.getNota(),
                consulta.getJustificativa(),
                consulta.getEvidencias()
        );
    }
}