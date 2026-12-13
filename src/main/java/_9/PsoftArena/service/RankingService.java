package _9.PsoftArena.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import _9.PsoftArena.domain.model.Atividade;
import _9.PsoftArena.domain.model.DesempenhoEstudanteTurma;
import _9.PsoftArena.domain.model.Estudante;
import _9.PsoftArena.domain.model.Matricula;
import _9.PsoftArena.domain.model.Professor;
import _9.PsoftArena.domain.model.Ranking;
import _9.PsoftArena.domain.model.Submissao;
import _9.PsoftArena.domain.model.Turma;
import _9.PsoftArena.dto.response.RankingResponseDTO;
import _9.PsoftArena.repository.AtividadeRepository;
import _9.PsoftArena.repository.EstudanteRepository;
import _9.PsoftArena.repository.ProfessorRepository;
import _9.PsoftArena.repository.SubmissaoRepository;
import _9.PsoftArena.repository.TurmaRepository;

@Service
public class RankingService {

    private final TurmaRepository turmaRepository;
    private final AtividadeRepository atividadeRepository;
    private final EstudanteRepository estudanteRepository;
    private final ProfessorRepository professorRepository;
    private final SubmissaoRepository submissaoRepository;

    public RankingService(TurmaRepository turmaRepository,
                          AtividadeRepository atividadeRepository,
                          EstudanteRepository estudanteRepository,
                          ProfessorRepository professorRepository,
                          SubmissaoRepository submissaoRepository) {
        this.turmaRepository = turmaRepository;
        this.atividadeRepository = atividadeRepository;
        this.estudanteRepository = estudanteRepository;
        this.professorRepository = professorRepository;
        this.submissaoRepository = submissaoRepository;
    }

    /** US17: ranking da turma (média das atividades avaliadas de cada estudante). */
    @Transactional(readOnly = true)
    public RankingResponseDTO rankingDaTurma(Long codigoTurma,
                                             String matriculaEstudante,
                                             String matriculaProfessor) {
        Turma turma = turmaRepository.findById(codigoTurma)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Turma não encontrada com código: " + codigoTurma));

        verificarPermissao(turma, matriculaEstudante, matriculaProfessor);

        List<Atividade> atividades = atividadeRepository.findByTurma(turma);
        List<Submissao> submissoes =
                submissaoRepository.findByAtividadeTurmaOrderByDataHoraSubmissaoDesc(turma);

        return RankingResponseDTO.from(turma, null, montarRanking(turma, atividades, submissoes));
    }

    /** US17: ranking de uma atividade (nota de cada estudante nessa atividade). */
    @Transactional(readOnly = true)
    public RankingResponseDTO rankingDaAtividade(Long atividadeId,
                                                 String matriculaEstudante,
                                                 String matriculaProfessor) {
        Atividade atividade = atividadeRepository.findById(atividadeId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Atividade não encontrada com ID: " + atividadeId));
        Turma turma = atividade.getTurma();

        verificarPermissao(turma, matriculaEstudante, matriculaProfessor);

        List<Submissao> submissoes =
                submissaoRepository.findByAtividadeOrderByDataHoraSubmissaoDesc(atividade);

        return RankingResponseDTO.from(turma, atividade,
                montarRanking(turma, List.of(atividade), submissoes));
    }

    // --- auxiliares ---

    /** Estudante da turma ou professor responsável; exatamente um dos dois deve ser informado. */
    private void verificarPermissao(Turma turma, String matriculaEstudante, String matriculaProfessor) {
        boolean temEstudante = matriculaEstudante != null && !matriculaEstudante.isBlank();
        boolean temProfessor = matriculaProfessor != null && !matriculaProfessor.isBlank();

        if (temEstudante == temProfessor) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Informe exatamente um entre matriculaEstudante e matriculaProfessor.");
        }

        if (temEstudante) {
            Estudante estudante = estudanteRepository.findById(new Matricula(matriculaEstudante))
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Estudante não encontrado com matrícula: " + matriculaEstudante));
            if (!turma.podeParticiparAtividade(estudante)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Acesso negado: o estudante não está matriculado nesta turma (US17).");
            }
        } else {
            Professor professor = professorRepository.findById(new Matricula(matriculaProfessor))
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Professor não encontrado com matrícula: " + matriculaProfessor));
            if (!turma.isResponsavel(professor.getMatriculaDocente())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Acesso negado: o professor não é responsável por esta turma (US17).");
            }
        }
    }

    /** A pontuação de cada estudante é a média das notas das atividades informadas. */
    private Ranking montarRanking(Turma turma, List<Atividade> atividades, List<Submissao> submissoes) {
        Map<Estudante, Double> pontuacoes = new LinkedHashMap<>();
        for (Estudante estudante : turma.getEstudantes()) {
            DesempenhoEstudanteTurma desempenho =
                    new DesempenhoEstudanteTurma(turma, estudante, atividades, submissoes);
            pontuacoes.put(estudante, desempenho.getMediaNotas());
        }
        return new Ranking(pontuacoes);
    }
}