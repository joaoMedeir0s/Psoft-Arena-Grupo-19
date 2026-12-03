package _9.PsoftArena.endpoint;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import _9.PsoftArena.controller.SubmissaoController;
import _9.PsoftArena.service.SubmissaoService;

@WebMvcTest(SubmissaoController.class)
class SubmissaoControllerReprocessarTest {

    @Autowired MockMvc mockMvc;
    @MockBean SubmissaoService service;

    @Test
    void reprocessarRetorna202() throws Exception {
        mockMvc.perform(post("/submissoes/10/reprocessar")
                        .param("matriculaProfessor", "12345"))
                .andExpect(status().isAccepted());

        verify(service).reprocessar(10L, "12345");
    }

    @Test
    void semMatriculaRetorna400() throws Exception {
        mockMvc.perform(post("/submissoes/10/reprocessar"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void serviceLancaConflitoRetorna409() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.CONFLICT, "não está em FALHA"))
                .when(service).reprocessar(10L, "12345");

        mockMvc.perform(post("/submissoes/10/reprocessar")
                        .param("matriculaProfessor", "12345"))
                .andExpect(status().isConflict());
    }
}