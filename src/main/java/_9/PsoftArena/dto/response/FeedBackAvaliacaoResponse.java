package _9.PsoftArena.dto.response;

import java.time.LocalDateTime;

import _9.PsoftArena.domain.model.FeedBackAvaliacao;

public record FeedBackAvaliacaoResponse(
        Long id,
        Long avaliacaoFinalId,
        String matriculaEstudante,
        String nomeEstudante,
        boolean concordo,
        String comentario,
        LocalDateTime dataHoraEnvio
) {
    public static FeedBackAvaliacaoResponse fromEntity(FeedBackAvaliacao feedback) {
        return new FeedBackAvaliacaoResponse(
                feedback.getId(),
                feedback.getAvaliacaoFinal().getId(),
                feedback.getEstudante().getMatricula().getCodigo(),
                feedback.getEstudante().getNome(),
                feedback.isConcordo(),
                feedback.getComentario(),
                feedback.getDataHoraEnvio()
        );
    }
}