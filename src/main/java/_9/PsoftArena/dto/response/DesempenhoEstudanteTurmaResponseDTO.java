package _9.PsoftArena.dto.response;

import java.util.List;

import _9.PsoftArena.domain.model.StatusSubmissao;
import _9.PsoftArena.domain.model.DesempenhoEstudanteTurma;
import _9.PsoftArena.domain.model.DesempenhoEstudanteTurma.DesempenhoAtividade;

public record DesempenhoEstudanteTurmaResponseDTO(
    Long codigoTurma,
    String nomeTurma,
    String matriculaEstudante,
    Double mediaNotas,
    Double maiorNota,
    Double menorNota,
    int quantidadeDeAtividadesAvaliadas,
    List<AtividadeDesempenhoResponse> atividades
) {
    
    public record AtividadeDesempenhoResponse(
        Long atividadeId,
        String tituloAtividade,
        int quantidadeSubmissoes,
        StatusSubmissao situacaoUltimaSubmissao,
        Double nota
    ){}

    public static DesempenhoEstudanteTurmaResponseDTO from(DesempenhoEstudanteTurma d) {
        List<AtividadeDesempenhoResponse> atividades = d.getAtividades().stream()
                .map(a -> new AtividadeDesempenhoResponse(
                        a.getAtividade().getId(),
                        a.getAtividade().getTitulo(),
                        a.getQuantidadeSubmissoes(),
                        a.getSituacaoUltimaSubmissao(),
                        a.getNota()))
                .toList();

        return new DesempenhoEstudanteTurmaResponseDTO(
                d.getTurma().getCodigo(),
                d.getTurma().getNome(),
                d.getEstudante().getMatricula().getCodigo(),
                d.getMediaNotas(),
                d.getMaiorNota(),
                d.getMenorNota(),
                d.getQuantidadeAtividadesAvaliadas(),
                atividades);
    }
}
