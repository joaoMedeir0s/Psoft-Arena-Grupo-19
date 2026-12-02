
package _9.PsoftArena.domain.model;

import lombok.Getter;

@Getter
public class DesempenhoEstudante {

    private Estudante estudante;

    private Submissao submissaoConsiderada;

    private AvaliacaoFinal avaliacaoFinal;

    private double notaObtida;

    public DesempenhoEstudante(
            Estudante estudante,
            Submissao submissaoConsiderada,
            AvaliacaoFinal avaliacaoFinal) {

        this.estudante = estudante;
        this.submissaoConsiderada = submissaoConsiderada;
        this.avaliacaoFinal = avaliacaoFinal;

        if (avaliacaoFinal != null) {
            this.notaObtida = avaliacaoFinal.getNota();
        }
    }

    public boolean possuiAvaliacaoConcluida() {
        return avaliacaoFinal != null
                && submissaoConsiderada != null
                && submissaoConsiderada.getStatusAtual()
                    == StatusSubmissao.CONCLUIDA;
    }
}