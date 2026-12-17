package _9.PsoftArena.dto.response;

import java.util.List;

import _9.PsoftArena.domain.model.Atividade;
import _9.PsoftArena.domain.model.Ranking;
import _9.PsoftArena.domain.model.Ranking.ItemRanking;
import _9.PsoftArena.domain.model.Turma;

public record RankingResponseDTO(
        Long codigoTurma,
        String nomeTurma,
        Long atividadeId,
        String tituloAtividade,
        List<ItemRankingResponse> itens
) {

    public record ItemRankingResponse(
            int posicao,
            String matriculaEstudante,
            String nomeEstudante,
            Double pontuacao
    ) {
        static ItemRankingResponse from(ItemRanking item) {
            return new ItemRankingResponse(
                    item.getPosicao(),
                    item.getEstudante().getMatricula().getCodigo(),
                    item.getEstudante().getNome(),
                    item.getPontuacao());
        }
    }

    public static RankingResponseDTO from(Turma turma, Atividade atividade, Ranking ranking) {
        return new RankingResponseDTO(
                turma.getCodigo(),
                turma.getNome(),
                atividade != null ? atividade.getId() : null,
                atividade != null ? atividade.getTitulo() : null,
                ranking.getItens().stream()
                        .map(ItemRankingResponse::from)
                        .toList());
    }
}