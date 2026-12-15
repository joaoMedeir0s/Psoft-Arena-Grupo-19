package _9.PsoftArena.domain.model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ModeloLLMTest {

    @Test
    void deveCriarModeloLLMVálido() {
        ModeloLLM modelo = new ModeloLLM(
                "gpt-4o",
                "https://api.exemplo.com/v1/chat/completions",
                "sk-chave-secreta-123"
        );

        assertEquals("gpt-4o", modelo.getNomeModelo());
        assertEquals("https://api.exemplo.com/v1/chat/completions", modelo.getUrlApi());
        assertEquals("sk-chave-secreta-123", modelo.acessarChaveApiSegura());
    }

    @Test
    void deveRejeitarNomeModeloInvalido() {
        assertThrows(IllegalArgumentException.class, () ->
                new ModeloLLM("  ", "https://api.exemplo.com/v1", "sk-123"));
        assertThrows(IllegalArgumentException.class, () ->
                new ModeloLLM(null, "https://api.exemplo.com/v1", "sk-123"));
    }

    @Test
    void deveRejeitarUrlApiInvalida() {
        assertThrows(IllegalArgumentException.class, () ->
                new ModeloLLM("gpt-4o", "", "sk-123"));
        assertThrows(IllegalArgumentException.class, () ->
                new ModeloLLM("gpt-4o", null, "sk-123"));
    }

    @Test
    void deveRejeitarChaveApiInvalidaNaCriacao() {
        assertThrows(IllegalArgumentException.class, () ->
                new ModeloLLM("gpt-4o", "https://api.exemplo.com/v1", " "));
        assertThrows(IllegalArgumentException.class, () ->
                new ModeloLLM("gpt-4o", "https://api.exemplo.com/v1", null));
    }

    @Test
    void deveAtualizarCamposMantendoChaveQuandoNovaChaveForEmBranco() {
        ModeloLLM modelo = new ModeloLLM("gpt-4o", "https://api.exemplo.com/v1", "sk-antiga");

        modelo.atualizar("gpt-4.1", "https://api.exemplo.com/v2", "   ");

        assertEquals("gpt-4.1", modelo.getNomeModelo());
        assertEquals("https://api.exemplo.com/v2", modelo.getUrlApi());
        assertEquals("sk-antiga", modelo.acessarChaveApiSegura());
    }

    @Test
    void deveAtualizarChaveQuandoNovaChaveForInformada() {
        ModeloLLM modelo = new ModeloLLM("gpt-4o", "https://api.exemplo.com/v1", "sk-antiga");

        modelo.atualizar("gpt-4o", "https://api.exemplo.com/v1", "sk-nova");

        assertEquals("sk-nova", modelo.acessarChaveApiSegura());
    }
}
