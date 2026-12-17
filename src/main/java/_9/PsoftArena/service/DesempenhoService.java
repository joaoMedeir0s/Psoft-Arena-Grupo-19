package _9.PsoftArena.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import _9.PsoftArena.domain.model.Atividade;
import _9.PsoftArena.domain.model.DesempenhoEstudanteTurma;
import _9.PsoftArena.domain.model.Estudante;
import _9.PsoftArena.domain.model.Matricula;
import _9.PsoftArena.domain.model.Submissao;
import _9.PsoftArena.domain.model.Turma;
import _9.PsoftArena.dto.response.DesempenhoEstudanteTurmaResponseDTO;
import _9.PsoftArena.repository.AtividadeRepository;
import _9.PsoftArena.repository.EstudanteRepository;
import _9.PsoftArena.repository.SubmissaoRepository;
import _9.PsoftArena.repository.TurmaRepository;

@Service
public class DesempenhoService {

    private final TurmaRepository turmaRepository;
    private final EstudanteRepository estudanteRepository;
    private final AtividadeRepository atividadeRepository;
    private final SubmissaoRepository submissaoRepository;

    public DesempenhoService(TurmaRepository turmaRepository,
                             EstudanteRepository estudanteRepository,
                             AtividadeRepository atividadeRepository,
                             SubmissaoRepository submissaoRepository) {
        this.turmaRepository = turmaRepository;
        this.estudanteRepository = estudanteRepository;
        this.atividadeRepository = atividadeRepository;
        this.submissaoRepository = submissaoRepository;
    }

    @Transactional(readOnly = true)
    public DesempenhoEstudanteTurmaResponseDTO obterDesempenhoEstudante(
            Long codigoTurma, String matriculaEstudante) {

        if (codigoTurma == null || matriculaEstudante == null || matriculaEstudante.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Código da turma e matrícula do estudante são obrigatórios.");
        }

        Turma turma = turmaRepository.findById(codigoTurma)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Turma não encontrada com código: " + codigoTurma));
        Estudante estudante = estudanteRepository.findById(new Matricula(matriculaEstudante))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Estudante não encontrado com matrícula: " + matriculaEstudante));

        List<Atividade> atividades = atividadeRepository.findByTurma(turma);
        List<Submissao> submissoes = submissaoRepository
                .findByAtividadeTurmaAndEstudanteOrderByVersaoAsc(turma, estudante);

        try {
            return DesempenhoEstudanteTurmaResponseDTO.from(
                    new DesempenhoEstudanteTurma(turma, estudante, atividades, submissoes));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, e.getMessage());
        }
    }
}