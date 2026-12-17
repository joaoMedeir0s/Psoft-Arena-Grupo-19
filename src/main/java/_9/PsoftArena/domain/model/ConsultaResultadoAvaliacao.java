package _9.PsoftArena.domain.model;

import java.util.Objects;

import lombok.Getter;

@Getter
public class ConsultaResultadoAvaliacao {

    private Long submissaoId;
    private int versao;
    private StatusSubmissao situacaoAvaliacao;
    private double nota;
    private String justificativa;
    private String evidencias;

    public ConsultaResultadoAvaliacao(Submissao submissao, Estudante estudanteSolicitante) {
        if (submissao == null) {
            throw new IllegalArgumentException("A submissão não pode ser nula.");
        }
        if (estudanteSolicitante == null || !submissao.pertenceAoEstudante(estudanteSolicitante)) {
            throw new IllegalArgumentException(
                "O estudante só pode consultar o resultado de suas próprias submissões (US11)."
            );
        }
        if (!submissao.isResultadoDisponivel()) {
            throw new IllegalStateException(
                "O resultado da avaliação somente é disponibilizado após a conclusão (US11). Situação atual: "
                + submissao.getStatusAtual()
            );
        }

        AvaliacaoFinal avaliacao = submissao.getAvaliacaoFinal();

        this.submissaoId = submissao.getId();
        this.versao = submissao.getVersao();
        this.situacaoAvaliacao = submissao.getStatusAtual();
        this.nota = avaliacao.getNota();
        this.justificativa = avaliacao.getJustificativa();
        this.evidencias = avaliacao.getEvidencias();
    }
}