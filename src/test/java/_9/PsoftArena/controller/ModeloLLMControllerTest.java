package _9.PsoftArena.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;

import _9.PsoftArena.domain.model.ModeloLLM;
import _9.PsoftArena.dto.request.ModeloLLMRequest;
import _9.PsoftArena.service.ModeloLLMService;

@WebMvcTest(ModeloLLMController.class)
class ModeloLLMControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ModeloLLMService modeloLLMService;

    private ModeloLLM modeloSalvo;

    @BeforeEach
    void setUp() {
        modeloSalvo = new ModeloLLM(
                "gpt-4o",
                "https://api.exemplo.com/v1/chat/completions",
                "sk-segredo-super-sensivel"
        );
        ReflectionTestUtils.setField(modeloSalvo, "id", 1L);
    }

    @Test
    void deveCadastrarModeloERetornar201SemExporChaveApi() throws Exception {
        ModeloLLMRequest request = new ModeloLLMRequest(
                "gpt-4o",
                "https://api.exemplo.com/v1/chat/completions",
                "sk-segredo-super-sensivel"
        );

        when(modeloLLMService.cadastrar(
                eq("gpt-4o"),
                eq("https://api.exemplo.com/v1/chat/completions"),
                eq("sk-segredo-super-sensivel")
        )).thenReturn(modeloSalvo);

        mockMvc.perform(post("/modelos-llm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/modelos-llm/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nomeModelo").value("gpt-4o"))
                .andExpect(jsonPath("$.urlApi").value("https://api.exemplo.com/v1/chat/completions"))
                .andExpect(jsonPath("$.chaveApi").doesNotExist())
                .andExpect(content().string(not(containsString("sk-segredo-super-sensivel"))));
    }

    @Test
    void deveListarModelosERetornar200SemExporChaveApi() throws Exception {
        when(modeloLLMService.listarTodos()).thenReturn(List.of(modeloSalvo));

        mockMvc.perform(get("/modelos-llm"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].nomeModelo").value("gpt-4o"))
                .andExpect(jsonPath("$[0].chaveApi").doesNotExist())
                .andExpect(content().string(not(containsString("sk-segredo-super-sensivel"))));
    }

    @Test
    void deveBuscarModeloPorIdERetornar200() throws Exception {
        when(modeloLLMService.buscarPorId(1L)).thenReturn(modeloSalvo);

        mockMvc.perform(get("/modelos-llm/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nomeModelo").value("gpt-4o"))
                .andExpect(jsonPath("$.urlApi").value("https://api.exemplo.com/v1/chat/completions"))
                .andExpect(jsonPath("$.chaveApi").doesNotExist());
    }

    @Test
    void deveAtualizarModeloERetornar200() throws Exception {
        ModeloLLM atualizado = new ModeloLLM(
                "gpt-4.1",
                "https://api.exemplo.com/v2/chat/completions",
                "sk-segredo-super-sensivel"
        );
        ReflectionTestUtils.setField(atualizado, "id", 1L);

        ModeloLLMRequest request = new ModeloLLMRequest(
                "gpt-4.1",
                "https://api.exemplo.com/v2/chat/completions",
                ""
        );

        when(modeloLLMService.atualizar(
                eq(1L),
                eq("gpt-4.1"),
                eq("https://api.exemplo.com/v2/chat/completions"),
                eq("")
        )).thenReturn(atualizado);

        mockMvc.perform(put("/modelos-llm/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nomeModelo").value("gpt-4.1"))
                .andExpect(jsonPath("$.urlApi").value("https://api.exemplo.com/v2/chat/completions"))
                .andExpect(content().string(not(containsString("sk-segredo-super-sensivel"))));
    }

    @Test
    void deveRemoverModeloERetornar204() throws Exception {
        mockMvc.perform(delete("/modelos-llm/1"))
                .andExpect(status().isNoContent());

        verify(modeloLLMService).remover(1L);
    }
}