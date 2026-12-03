package _9.PsoftArena.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import _9.PsoftArena.domain.model.StatusSubmissao;
import _9.PsoftArena.dto.request.SubmissaoRequest;
import _9.PsoftArena.dto.response.ConsultaResultadoAvaliacaoResponse;
import _9.PsoftArena.dto.response.SubmissaoResponse;
import _9.PsoftArena.service.SubmissaoService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/submissoes")
public class SubmissaoController {

    private final SubmissaoService submissaoService;

    public SubmissaoController(SubmissaoService submissaoService) {
        this.submissaoService = submissaoService;
    }

    /**
     * US8: Estudante envia uma nova versão de solução em Java para uma atividade aberta.
     */
    @PostMapping
    public ResponseEntity<SubmissaoResponse> enviarSubmissao(@RequestBody @Valid SubmissaoRequest request) {
        SubmissaoResponse response = submissaoService.criarSubmissao(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    /**
     * US9 e US10: Consulta os detalhes de uma submissão específica.
     */
    @GetMapping("/{id}")
    public ResponseEntity<SubmissaoResponse> buscarSubmissaoPorId(@PathVariable Long id) {
        return ResponseEntity.ok(submissaoService.buscarPorId(id));
    }

    /**
     * US8 e US9: Lista todas as versões submetidas por um estudante em uma atividade.
     */
    @GetMapping
    public ResponseEntity<List<SubmissaoResponse>> listarSubmissoesPorAtividadeEEstudante(
            @RequestParam Long atividadeId,
            @RequestParam String matriculaEstudante) {
        return ResponseEntity.ok(
                submissaoService.listarPorAtividadeEEstudante(atividadeId, matriculaEstudante)
        );
    }

    /**
     * US11: Estudante consulta o resultado consolidado (nota, justificativa e evidências)
     * de sua própria submissão após a conclusão da avaliação.
     */
    @GetMapping("/{id}/resultado")
    public ResponseEntity<ConsultaResultadoAvaliacaoResponse> consultarResultado(
            @PathVariable Long id,
            @RequestParam String matriculaEstudante) {
        return ResponseEntity.ok(submissaoService.consultarResultado(id, matriculaEstudante));
    }

    /**
     * US12: Professor responsável solicita o reprocessamento de uma submissão com status FALHA.
     */
    @PostMapping("/{id}/reprocessar")
    public ResponseEntity<Void> reprocessar(
            @PathVariable Long id,
            @RequestParam String matriculaProfessor) {
        submissaoService.reprocessar(id, matriculaProfessor);
        return ResponseEntity.accepted().build();
    }

    /**
     * US13: Estudante consulta seu histórico completo de submissões em todas as atividades/turmas.
     */
    @GetMapping("/estudante/{matriculaEstudante}")
    public ResponseEntity<List<SubmissaoResponse>> listarHistoricoPorEstudante(
            @PathVariable String matriculaEstudante) {
        return ResponseEntity.ok(submissaoService.listarHistoricoPorEstudante(matriculaEstudante));
    }

    /**
     * US14: Professor responsável lista as submissões de uma atividade,
     * com filtro opcional por status (ex: SUBMETIDA, EM_FILA, PROCESSANDO, CONCLUIDA, FALHA).
     */
    @GetMapping("/atividade/{atividadeId}")
    public ResponseEntity<List<SubmissaoResponse>> listarSubmissoesDaAtividade(
            @PathVariable Long atividadeId,
            @RequestParam(required = false) String matriculaProfessor,
            @RequestParam(required = false) StatusSubmissao status) {
        if (matriculaProfessor != null && !matriculaProfessor.isBlank()) {
            return ResponseEntity.ok(
                    submissaoService.listarPorAtividadeEProfessor(atividadeId, matriculaProfessor, status)
            );
        }
        return ResponseEntity.ok(submissaoService.listarPorAtividade(atividadeId));
    }

    // PARA TESTES
    @PostMapping("/{id}/forcar-falha")
    public void forcarFalha(@PathVariable Long id) {
        submissaoService.iniciarProcessamento(id);
        submissaoService.registrarFalha(id, "Falha simulada");
    }
}