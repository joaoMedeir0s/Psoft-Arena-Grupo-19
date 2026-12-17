package _9.PsoftArena.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;

import _9.PsoftArena.domain.model.AvaliacaoFinal;
import _9.PsoftArena.domain.model.AvaliacaoModeloLLM;
import _9.PsoftArena.domain.model.Estudante;
import _9.PsoftArena.domain.model.FeedBackAvaliacao;
import _9.PsoftArena.service.FeedBackAvaliacaoService;

@WebMvcTest(FeedBackAvaliacaoController.class)
class FeedBackAvaliacaoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private FeedBackAvaliacaoService feedBackAvaliacaoService;

    private FeedBackAvaliacao feedbackSalvo;

    @BeforeEach
    void setUp() {
        Estudante estudante = new Estudante("123110001", "Ana Silva", "ana@ufcg.edu.br");
        AvaliacaoModeloLLM item = mock(AvaliacaoModeloLLM.class);
        AvaliacaoFinal avaliacaoFinal = new AvaliacaoFinal(
                9.0,
                "Critérios OK",
                "Bom desempenho",
                List.of(item)
        );
        ReflectionTestUtils.setField(avaliacaoFinal, "id", 50L);

        feedbackSalvo = new FeedBackAvaliacao(
                avaliacaoFinal,
                estudante,
                true,
                "Concordo com a avaliação."
        );
        ReflectionTestUtils.setField(feedbackSalvo, "id", 1L);
    }

    @Test
    void deveEnviarFeedbackERetornar201() throws Exception {
        when(feedBackAvaliacaoService.enviarFeedback(
                anyLong(), anyString(), anyBoolean(), anyString()))
                .thenReturn(feedbackSalvo);

        String corpoJson = """
                {
                  "submissaoId": 10,
                  "matriculaEstudante": "123110001",
                  "concordo": true,
                  "comentario": "Concordo com a avaliação."
                }
                """;

        mockMvc.perform(post("/feedbacks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(objectMapper.readTree(corpoJson))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.concordo").value(true))
                .andExpect(jsonPath("$.comentario").value("Concordo com a avaliação."));
    }

    @Test
    void deveListarFeedbacksDoEstudanteERetornar200() throws Exception {
        when(feedBackAvaliacaoService.listarFeedbacksDoEstudante("123110001"))
                .thenReturn(List.of(feedbackSalvo));

        mockMvc.perform(get("/feedbacks/estudante/123110001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].comentario").value("Concordo com a avaliação."));
    }

    @Test
    void deveListarFeedbacksDoProfessorERetornar200() throws Exception {
        when(feedBackAvaliacaoService.listarFeedbacksDasTurmasDoProfessor("200100"))
                .thenReturn(List.of(feedbackSalvo));

        mockMvc.perform(get("/feedbacks/professor/200100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void deveListarHistoricoPorAvaliacaoERetornar200() throws Exception {
        when(feedBackAvaliacaoService.listarHistoricoPorAvaliacao(50L))
                .thenReturn(List.of(feedbackSalvo));

        mockMvc.perform(get("/feedbacks/avaliacao/50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(1));
    }
}
