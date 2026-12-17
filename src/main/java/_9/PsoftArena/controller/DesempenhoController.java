package _9.PsoftArena.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import _9.PsoftArena.dto.response.DesempenhoEstudanteTurmaResponseDTO;
import _9.PsoftArena.service.DesempenhoService;

@RestController
@RequestMapping("/api/turmas")
public class DesempenhoController {

    private final DesempenhoService desempenhoService;

    public DesempenhoController(DesempenhoService desempenhoService) {
        this.desempenhoService = desempenhoService;
    }

    @GetMapping("/{codigoTurma}/desempenho")
    public ResponseEntity<DesempenhoEstudanteTurmaResponseDTO> obterDesempenhoEstudante(@PathVariable Long codigoTurma, @RequestParam String matriculaEstudante) {
        return ResponseEntity.ok(desempenhoService.obterDesempenhoEstudante(codigoTurma, matriculaEstudante));
    }
}
