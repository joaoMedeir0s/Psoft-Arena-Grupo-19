package _9.PsoftArena.dto.response;

import _9.PsoftArena.domain.model.ModeloLLM;

public record ModeloLLMResponse(
        Long id,
        String nomeModelo,
        String urlApi
) {
    public static ModeloLLMResponse fromEntity(ModeloLLM modelo) {
        return new ModeloLLMResponse(
                modelo.getId(),
                modelo.getNomeModelo(),
                modelo.getUrlApi()
        );
    }
}