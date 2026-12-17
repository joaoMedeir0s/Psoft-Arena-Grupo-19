
package _9.PsoftArena.service;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import _9.PsoftArena.domain.model.*;
import _9.PsoftArena.repository.*;

@Service
public class ExportacaoService {

    private final AtividadeRepository atividadeRepository;
    private final TurmaRepository turmaRepository;
    private final ProfessorRepository professorRepository;
    private final SubmissaoRepository submissaoRepository;

    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public ExportacaoService(
            AtividadeRepository atividadeRepository,
            TurmaRepository turmaRepository,
            ProfessorRepository professorRepository,
            SubmissaoRepository submissaoRepository) {

        this.atividadeRepository = atividadeRepository;
        this.turmaRepository = turmaRepository;
        this.professorRepository = professorRepository;
        this.submissaoRepository = submissaoRepository;
    }

    // Exportar resultados de uma atividade
    @Transactional(readOnly = true)
    public byte[] exportarAtividade(
            Long atividadeId, String matriculaProfessor) {

        Professor professor = buscarProfessor(matriculaProfessor);

        Atividade atividade = atividadeRepository.findById(atividadeId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Atividade não encontrada"));

        if (!atividade.pertenceAoProfessor(professor)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Professor não responsável por esta atividade");
        }

        StringBuilder csv = criarCabecalho();

        List<Submissao> submissoes =
                submissaoRepository
                        .findByAtividadeOrderByDataHoraSubmissaoDesc(atividade);

        for (Estudante estudante : atividade.getTurma().getEstudantes()) {
            adicionarLinha(csv, estudante, atividade, submissoes);
        }

        return converterParaBytes(csv);
    }

    // Exportar resultados de uma turma
    @Transactional(readOnly = true)
    public byte[] exportarTurma(
            Long codigoTurma, String matriculaProfessor) {

        Professor professor = buscarProfessor(matriculaProfessor);

        Turma turma = turmaRepository.findById(codigoTurma)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Turma não encontrada"));

        if (!turma.getProfessor().equals(professor)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Professor não responsável por esta turma");
        }

        StringBuilder csv = criarCabecalho();

        List<Atividade> atividades =
                atividadeRepository.findByTurma(turma);

        for (Atividade atividade : atividades) {

            List<Submissao> submissoes =
                    submissaoRepository
                            .findByAtividadeOrderByDataHoraSubmissaoDesc(
                                    atividade);

            for (Estudante estudante : turma.getEstudantes()) {
                adicionarLinha(csv, estudante, atividade, submissoes);
            }
        }

        return converterParaBytes(csv);
    }

    // Cabeçalho do arquivo
    private StringBuilder criarCabecalho() {
        return new StringBuilder(
                "Estudante;Matricula;Atividade;Quantidade de Submissoes;"
                + "Ultima Submissao;Status;Nota\n");
    }

    // Monta os dados de um estudante em uma atividade
    private void adicionarLinha(
            StringBuilder csv,
            Estudante estudante,
            Atividade atividade,
            List<Submissao> todasSubmissoes) {

        List<Submissao> submissoes = todasSubmissoes.stream()
                .filter(s -> s.getEstudante().equals(estudante))
                .sorted(Comparator.comparingInt(Submissao::getVersao))
                .toList();

        int quantidade = submissoes.size();

        Submissao ultima = quantidade > 0
                ? submissoes.get(quantidade - 1)
                : null;

        String data = "";
        String status = "";
        String nota = "";

        if (ultima != null) {
            data = ultima.getDataHoraSubmissao()
                    .format(FORMATO_DATA);

            status = ultima.getStatusAtual().name();

            if (ultima.isResultadoDisponivel()) {
                nota = String.format(
                        Locale.US, "%.2f",
                        ultima.getAvaliacaoFinal().getNota());
            }
        }

        csv.append(campo(estudante.getNome())).append(";")
           .append(campo(estudante.getMatricula().getCodigo())).append(";")
           .append(campo(atividade.getTitulo())).append(";")
           .append(quantidade).append(";")
           .append(campo(data)).append(";")
           .append(campo(status)).append(";")
           .append(campo(nota)).append("\n");
    }

    // Escapa campos que possam conter ;, aspas ou quebras de linha
    private String campo(String valor) {
        if (valor == null) {
            return "";
        }

        return "\"" + valor.replace("\"", "\"\"") + "\"";
    }

    // Converte para UTF-8 e adiciona BOM para compatibilidade com Excel
    private byte[] converterParaBytes(StringBuilder csv) {
        return ("\uFEFF" + csv).getBytes(StandardCharsets.UTF_8);
    }

    private Professor buscarProfessor(String matricula) {
        if (matricula == null || matricula.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Matrícula do professor obrigatória");
        }

        return professorRepository.findById(new Matricula(matricula))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Professor não encontrado"));
    }
}
