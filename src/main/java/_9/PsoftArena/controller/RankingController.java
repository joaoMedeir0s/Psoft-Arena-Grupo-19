package _9.PsoftArena.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import _9.PsoftArena.dto.response.RankingResponseDTO;
import _9.PsoftArena.service.RankingService;

@RestController
public class RankingController {

    private final RankingService rankingService;

    public RankingController(RankingService rankingService) {
        this.rankingService = rankingService;
    }

    /** US17: ranking da turma. Informe matriculaEstudante OU matriculaProfessor. */
    @GetMapping("/api/turmas/{codigo}/ranking")
    public ResponseEntity<RankingResponseDTO> rankingDaTurma(
            @PathVariable Long codigo,
            @RequestParam(required = false) String matriculaEstudante,
            @RequestParam(required = false) String matriculaProfessor) {
        return ResponseEntity.ok(
                rankingService.rankingDaTurma(codigo, matriculaEstudante, matriculaProfessor));
    }

    /** US17: ranking de uma atividade. Informe matriculaEstudante OU matriculaProfessor. */
    @GetMapping("/atividades/{id}/ranking")
    public ResponseEntity<RankingResponseDTO> rankingDaAtividade(
            @PathVariable Long id,
            @RequestParam(required = false) String matriculaEstudante,
            @RequestParam(required = false) String matriculaProfessor) {
        return ResponseEntity.ok(
                rankingService.rankingDaAtividade(id, matriculaEstudante, matriculaProfessor));
    }
}