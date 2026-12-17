package _9.PsoftArena.dto.request;

public record ModeloLLMRequest(
        String nomeModelo,
        String urlApi,
        String chaveApi
) {
}