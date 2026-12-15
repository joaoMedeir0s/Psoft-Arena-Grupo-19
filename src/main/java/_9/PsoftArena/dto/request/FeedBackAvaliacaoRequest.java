package _9.PsoftArena.dto.request;

public record FeedBackAvaliacaoRequest(
        Long submissaoId,
        String matriculaEstudante,
        boolean concordo,
        String comentario
) {
}