package _9.PsoftArena.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import _9.PsoftArena.domain.model.ModeloLLM;
import _9.PsoftArena.dto.request.ModeloLLMRequest;
import _9.PsoftArena.dto.response.ModeloLLMResponse;
import _9.PsoftArena.service.ModeloLLMService;

@RestController
@RequestMapping("/modelos-llm")
public class ModeloLLMController {

    private final ModeloLLMService modeloLLMService;

    public ModeloLLMController(ModeloLLMService modeloLLMService) {
        this.modeloLLMService = modeloLLMService;
    }

    @PostMapping
    public ResponseEntity<ModeloLLMResponse> cadastrar(@RequestBody ModeloLLMRequest request) {
        ModeloLLM modelo = modeloLLMService.cadastrar(
                request.nomeModelo(),
                request.urlApi(),
                request.chaveApi()
        );
        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(modelo.getId())
                .toUri();
        return ResponseEntity.created(location).body(ModeloLLMResponse.fromEntity(modelo));
    }

    @GetMapping
    public ResponseEntity<List<ModeloLLMResponse>> listarTodos() {
        List<ModeloLLMResponse> respostas = modeloLLMService.listarTodos().stream()
                .map(ModeloLLMResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(respostas);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ModeloLLMResponse> buscarPorId(@PathVariable Long id) {
        ModeloLLM modelo = modeloLLMService.buscarPorId(id);
        return ResponseEntity.ok(ModeloLLMResponse.fromEntity(modelo));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ModeloLLMResponse> atualizar(
            @PathVariable Long id,
            @RequestBody ModeloLLMRequest request) {
        ModeloLLM modeloAtualizado = modeloLLMService.atualizar(
                id,
                request.nomeModelo(),
                request.urlApi(),
                request.chaveApi()
        );
        return ResponseEntity.ok(ModeloLLMResponse.fromEntity(modeloAtualizado));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        modeloLLMService.remover(id);
        return ResponseEntity.noContent().build();
    }
}