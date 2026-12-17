package _9.PsoftArena.endpoint;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import _9.PsoftArena.dto.request.ModeloLLMRequest;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ModeloLLMEndpointTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void deveExecutarFluxoCompletoDeModeloLLMSemExporChaveApi() throws Exception {
        String segredo = "sk-endpoint-secreto-98765";
        ModeloLLMRequest criarRequest = new ModeloLLMRequest(
                "gpt-4o-endpoint",
                "https://api.exemplo.com/v1/chat/completions",
                segredo
        );

        String postBody = mockMvc.perform(post("/modelos-llm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(criarRequest)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nomeModelo").value("gpt-4o-endpoint"))
                .andExpect(jsonPath("$.urlApi").value("https://api.exemplo.com/v1/chat/completions"))
                .andExpect(jsonPath("$.chaveApi").doesNotExist())
                .andExpect(content().string(not(containsString(segredo))))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode criadoJson = objectMapper.readTree(postBody);
        long id = criadoJson.get("id").asLong();

        mockMvc.perform(get("/modelos-llm"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nomeModelo", hasItem("gpt-4o-endpoint")))
                .andExpect(jsonPath("$[*].chaveApi").doesNotExist())
                .andExpect(content().string(not(containsString(segredo))));

        mockMvc.perform(get("/modelos-llm/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.nomeModelo").value("gpt-4o-endpoint"))
                .andExpect(jsonPath("$.chaveApi").doesNotExist())
                .andExpect(content().string(not(containsString(segredo))));

        ModeloLLMRequest atualizarRequest = new ModeloLLMRequest(
                "gpt-4.1-endpoint",
                "https://api.exemplo.com/v2/chat/completions",
                ""
        );

        mockMvc.perform(put("/modelos-llm/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(atualizarRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.nomeModelo").value("gpt-4.1-endpoint"))
                .andExpect(jsonPath("$.urlApi").value("https://api.exemplo.com/v2/chat/completions"))
                .andExpect(jsonPath("$.chaveApi").doesNotExist())
                .andExpect(content().string(not(containsString(segredo))));

        mockMvc.perform(delete("/modelos-llm/{id}", id))
                .andExpect(status().isNoContent());
    }
}
