package _9.PsoftArena.service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import _9.PsoftArena.domain.model.ModeloLLM;
import _9.PsoftArena.repository.ModeloLLMRepository;

@Service
public class ModeloLLMService {

    private final ModeloLLMRepository modeloLLMRepository;

    public ModeloLLMService(ModeloLLMRepository modeloLLMRepository) {
        this.modeloLLMRepository = modeloLLMRepository;
    }

    @Transactional
    public ModeloLLM cadastrar(String nomeModelo, String urlApi, String chaveApi) {
        if (modeloLLMRepository.existsByNomeModeloIgnoreCaseAndUrlApiIgnoreCase(nomeModelo, urlApi)) {
            throw new IllegalArgumentException("Já existe um modelo de LLM cadastrado com esse nome e URL de API.");
        }
        ModeloLLM modelo = new ModeloLLM(nomeModelo, urlApi, chaveApi);
        return modeloLLMRepository.save(modelo);
    }

    @Transactional(readOnly = true)
    public List<ModeloLLM> listarTodos() {
        return modeloLLMRepository.findAll();
    }

    @Transactional(readOnly = true)
    public ModeloLLM buscarPorId(Long id) {
        return modeloLLMRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Modelo de LLM não encontrado com id: " + id));
    }

    @Transactional
    public ModeloLLM atualizar(Long id, String nomeModelo, String urlApi, String novaChaveApi) {
        ModeloLLM modelo = modeloLLMRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Modelo de LLM não encontrado com id: " +     id));

        modeloLLMRepository.findByNomeModeloIgnoreCaseAndUrlApiIgnoreCase(nomeModelo, urlApi)
                .ifPresent(existente -> {
                boolean mesmoModelo = existente.getId() != null
                            && Objects.equals(existente.getId(), modelo.getId());
                    if (!mesmoModelo) {
                        throw new IllegalArgumentException(
                                "Já existe outro modelo de LLM cadastrado com este nome e URL."
                        );
                    }
                }
            );

        modelo.atualizar(nomeModelo, urlApi, novaChaveApi);
        return modeloLLMRepository.save(modelo);
    }

    @Transactional
    public void remover(Long id) {
        ModeloLLM modelo = buscarPorId(id);
        modeloLLMRepository.delete(modelo);
    }
}