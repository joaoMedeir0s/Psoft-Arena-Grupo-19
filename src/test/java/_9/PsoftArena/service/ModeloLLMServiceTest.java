package _9.PsoftArena.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import _9.PsoftArena.domain.model.ModeloLLM;
import _9.PsoftArena.repository.ModeloLLMRepository;

@ExtendWith(MockitoExtension.class)
class ModeloLLMServiceTest {

    @Mock
    private ModeloLLMRepository modeloLLMRepository;

    @InjectMocks
    private ModeloLLMService modeloLLMService;

    private ModeloLLM modeloExistente;

    @BeforeEach
    void setUp() {
        modeloExistente = new ModeloLLM(
                "gpt-4o",
                "https://api.exemplo.com/v1/chat/completions",
                "sk-chave-inicial"
        );
    }

    @Test
    void deveCadastrarModeloQuandoNaoExistirDuplicidade() {
        when(modeloLLMRepository.existsByNomeModeloIgnoreCaseAndUrlApiIgnoreCase(
                "gpt-4o", "https://api.exemplo.com/v1/chat/completions"))
                .thenReturn(false);
        when(modeloLLMRepository.save(any(ModeloLLM.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ModeloLLM salvo = modeloLLMService.cadastrar(
                "gpt-4o",
                "https://api.exemplo.com/v1/chat/completions",
                "sk-chave-inicial"
        );

        assertNotNull(salvo);
        assertEquals("gpt-4o", salvo.getNomeModelo());
        assertEquals("https://api.exemplo.com/v1/chat/completions", salvo.getUrlApi());
        verify(modeloLLMRepository, times(1)).save(any(ModeloLLM.class));
    }

    @Test
    void deveLancarExcecaoAoCadastrarModeloDuplicado() {
        when(modeloLLMRepository.existsByNomeModeloIgnoreCaseAndUrlApiIgnoreCase(
                "gpt-4o", "https://api.exemplo.com/v1/chat/completions"))
                .thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> modeloLLMService.cadastrar(
                "gpt-4o",
                "https://api.exemplo.com/v1/chat/completions",
                "sk-chave-inicial"
        ));

        verify(modeloLLMRepository, never()).save(any());
    }

    @Test
    void deveListarTodosOsModelos() {
        ModeloLLM segundoModelo = new ModeloLLM(
                "claude-3-7-sonnet",
                "https://api.anthropic.com/v1/messages",
                "sk-ant-123"
        );
        when(modeloLLMRepository.findAll()).thenReturn(List.of(modeloExistente, segundoModelo));

        List<ModeloLLM> modelos = modeloLLMService.listarTodos();

        assertEquals(2, modelos.size());
        assertEquals("gpt-4o", modelos.get(0).getNomeModelo());
        assertEquals("claude-3-7-sonnet", modelos.get(1).getNomeModelo());
    }

    @Test
    void deveBuscarModeloPorIdQuandoExistir() {
        when(modeloLLMRepository.findById(1L)).thenReturn(Optional.of(modeloExistente));

        ModeloLLM encontrado = modeloLLMService.buscarPorId(1L);

        assertEquals(modeloExistente, encontrado);
    }

    @Test
    void deveLancarExcecaoAoBuscarIdInexistente() {
        when(modeloLLMRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> modeloLLMService.buscarPorId(99L));
    }

    @Test
    void deveAtualizarModeloSemApagarChaveQuandoNovaChaveForVazia() {
        when(modeloLLMRepository.findById(1L)).thenReturn(Optional.of(modeloExistente));
        when(modeloLLMRepository.findByNomeModeloIgnoreCaseAndUrlApiIgnoreCase(
                "gpt-4.1", "https://api.exemplo.com/v2/chat/completions"))
                .thenReturn(Optional.empty());
        when(modeloLLMRepository.save(any(ModeloLLM.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ModeloLLM atualizado = modeloLLMService.atualizar(
                1L,
                "gpt-4.1",
                "https://api.exemplo.com/v2/chat/completions",
                ""
        );

        assertEquals("gpt-4.1", atualizado.getNomeModelo());
        assertEquals("https://api.exemplo.com/v2/chat/completions", atualizado.getUrlApi());
        verify(modeloLLMRepository).save(modeloExistente);
    }

    @Test
    void deveRejeitarAtualizacaoQueColidaComOutroModelo() {
        ReflectionTestUtils.setField(modeloExistente, "id", 1L);

        ModeloLLM outroModelo = new ModeloLLM(
                "gpt-4.1",
                "https://api.exemplo.com/v2/chat/completions",
                "sk-outro"
        );
        ReflectionTestUtils.setField(outroModelo, "id", 2L);

        when(modeloLLMRepository.findById(1L)).thenReturn(Optional.of(modeloExistente));
        when(modeloLLMRepository.findByNomeModeloIgnoreCaseAndUrlApiIgnoreCase(
                "gpt-4.1", "https://api.exemplo.com/v2/chat/completions"))
                .thenReturn(Optional.of(outroModelo));

        assertThrows(IllegalArgumentException.class, () -> modeloLLMService.atualizar(
                1L,
                "gpt-4.1",
                "https://api.exemplo.com/v2/chat/completions",
                "sk-nova"
        )
    );

        verify(modeloLLMRepository, never()).save(any());
    }

    @Test
    void deveRemoverModeloExistente() {
        when(modeloLLMRepository.findById(1L)).thenReturn(Optional.of(modeloExistente));

        modeloLLMService.remover(1L);

        verify(modeloLLMRepository).delete(modeloExistente);
    }

    @Test
    void deveLancarExcecaoAoRemoverModeloInexistente() {
        when(modeloLLMRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> modeloLLMService.remover(99L));
        verify(modeloLLMRepository, never()).delete(any());
    }
}
