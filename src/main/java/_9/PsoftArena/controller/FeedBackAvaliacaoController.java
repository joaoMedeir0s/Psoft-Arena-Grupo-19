package _9.PsoftArena.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import _9.PsoftArena.domain.model.FeedBackAvaliacao;
import _9.PsoftArena.dto.request.FeedBackAvaliacaoRequest;
import _9.PsoftArena.dto.response.FeedBackAvaliacaoResponse;
import _9.PsoftArena.service.FeedBackAvaliacaoService;

@RestController
@RequestMapping("/feedbacks")
public class FeedBackAvaliacaoController {

    private final FeedBackAvaliacaoService feedBackAvaliacaoService;

    public FeedBackAvaliacaoController(FeedBackAvaliacaoService feedBackAvaliacaoService) {
        this.feedBackAvaliacaoService = feedBackAvaliacaoService;
    }

    @PostMapping
    public ResponseEntity<FeedBackAvaliacaoResponse> enviarFeedback(
            @RequestBody FeedBackAvaliacaoRequest request) {
        FeedBackAvaliacao feedback = feedBackAvaliacaoService.enviarFeedback(
                request.submissaoId(),
                request.matriculaEstudante(),
                request.concordo(),
                request.comentario()
        );
        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(feedback.getId())
                .toUri();
        return ResponseEntity.created(location).body(FeedBackAvaliacaoResponse.fromEntity(feedback));
    }

    @GetMapping("/estudante/{matricula}")
    public ResponseEntity<List<FeedBackAvaliacaoResponse>> listarPorEstudante(
            @PathVariable String matricula) {
        List<FeedBackAvaliacaoResponse> respostas = feedBackAvaliacaoService
                .listarFeedbacksDoEstudante(matricula)
                .stream()
                .map(FeedBackAvaliacaoResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(respostas);
    }

    @GetMapping("/professor/{matricula}")
    public ResponseEntity<List<FeedBackAvaliacaoResponse>> listarPorProfessor(
            @PathVariable String matricula) {
        List<FeedBackAvaliacaoResponse> respostas = feedBackAvaliacaoService
                .listarFeedbacksDasTurmasDoProfessor(matricula)
                .stream()
                .map(FeedBackAvaliacaoResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(respostas);
    }

    @GetMapping("/avaliacao/{avaliacaoFinalId}")
    public ResponseEntity<List<FeedBackAvaliacaoResponse>> listarHistoricoPorAvaliacao(
            @PathVariable Long avaliacaoFinalId) {
        List<FeedBackAvaliacaoResponse> respostas = feedBackAvaliacaoService
                .listarHistoricoPorAvaliacao(avaliacaoFinalId)
                .stream()
                .map(FeedBackAvaliacaoResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(respostas);
    }
}
