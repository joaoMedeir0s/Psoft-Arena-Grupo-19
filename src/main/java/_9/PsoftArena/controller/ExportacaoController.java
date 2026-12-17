
package _9.PsoftArena.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import _9.PsoftArena.service.ExportacaoService;

@RestController
@RequestMapping("/exportacoes")
public class ExportacaoController {

    private final ExportacaoService exportacaoService;

    public ExportacaoController(ExportacaoService exportacaoService) {
        this.exportacaoService = exportacaoService;
    }

    // Exportar resultados de uma atividade
    @GetMapping("/atividades/{id}")
    public ResponseEntity<byte[]> exportarAtividade(
            @PathVariable Long id,
            @RequestParam String matriculaProfessor) {

        byte[] arquivo = exportacaoService.exportarAtividade(
                id, matriculaProfessor);

        return criarResposta(arquivo, "resultados-atividade-" + id + ".csv");
    }

    // Exportar resultados de uma turma
    @GetMapping("/turmas/{codigo}")
    public ResponseEntity<byte[]> exportarTurma(
            @PathVariable Long codigo,
            @RequestParam String matriculaProfessor) {

        byte[] arquivo = exportacaoService.exportarTurma(
                codigo, matriculaProfessor);

        return criarResposta(arquivo, "resultados-turma-" + codigo + ".csv");
    }

    // Configuração do download
    private ResponseEntity<byte[]> criarResposta(
            byte[] arquivo, String nomeArquivo) {

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + nomeArquivo + "\"")
                .contentType(MediaType.parseMediaType(
                        "text/csv; charset=UTF-8"))
                .body(arquivo);
    }
}
