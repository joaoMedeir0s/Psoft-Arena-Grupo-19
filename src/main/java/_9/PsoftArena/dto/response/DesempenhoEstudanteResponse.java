package _9.PsoftArena.dto.response;

import _9.PsoftArena.domain.model.DesempenhoEstudante;
import _9.PsoftArena.domain.model.Estudante;

public record DesempenhoEstudanteResponse(
        String matriculaEstudante,
        String nomeEstudante,
        boolean realizouSubmissao,
        boolean possuiAvaliacaoConcluida,
        Integer versaoSubmissao,
        Double notaObtida,
        String justificativa,
        String evidencias
) {
    public static DesempenhoEstudanteResponse from(DesempenhoEstudante desempenho) {
        Estudante estudante = desempenho.getEstudante();
        boolean submeteu = desempenho.getSubmissaoConsiderada() != null;
        boolean avaliado = desempenho.possuiAvaliacaoConcluida();

        String matricula = estudante.getMatricula() != null
                ? estudante.getMatricula().getCodigo() // ou .getValor() / .toString(), conforme o método de Matricula
                : null;

        return new DesempenhoEstudanteResponse(
                matricula,
                estudante.getNome(),
                submeteu,
                avaliado,
                submeteu ? desempenho.getSubmissaoConsiderada().getVersao() : null,
                avaliado ? desempenho.getNotaObtida() : null,
                avaliado ? desempenho.getAvaliacaoFinal().getJustificativa() : null,
                avaliado ? desempenho.getAvaliacaoFinal().getEvidencias() : null
        );
    }
}