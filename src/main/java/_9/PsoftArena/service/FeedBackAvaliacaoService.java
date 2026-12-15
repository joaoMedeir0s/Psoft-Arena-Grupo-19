package _9.PsoftArena.service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import _9.PsoftArena.domain.model.AvaliacaoFinal;
import _9.PsoftArena.domain.model.Estudante;
import _9.PsoftArena.domain.model.FeedBackAvaliacao;
import _9.PsoftArena.domain.model.Matricula;
import _9.PsoftArena.domain.model.Professor;
import _9.PsoftArena.domain.model.StatusSubmissao;
import _9.PsoftArena.domain.model.Submissao;
import _9.PsoftArena.domain.model.Turma;
import _9.PsoftArena.repository.EstudanteRepository;
import _9.PsoftArena.repository.FeedBackAvaliacaoRepository;
import _9.PsoftArena.repository.ProfessorRepository;
import _9.PsoftArena.repository.SubmissaoRepository;

@Service
public class FeedBackAvaliacaoService {

    private final FeedBackAvaliacaoRepository feedBackAvaliacaoRepository;
    private final SubmissaoRepository submissaoRepository;
    private final EstudanteRepository estudanteRepository;
    private final ProfessorRepository professorRepository;

    public FeedBackAvaliacaoService(
            FeedBackAvaliacaoRepository feedBackAvaliacaoRepository,
            SubmissaoRepository submissaoRepository,
            EstudanteRepository estudanteRepository,
            ProfessorRepository professorRepository) {
        this.feedBackAvaliacaoRepository = feedBackAvaliacaoRepository;
        this.submissaoRepository = submissaoRepository;
        this.estudanteRepository = estudanteRepository;
        this.professorRepository = professorRepository;
    }

    @Transactional
    public FeedBackAvaliacao enviarFeedback(
            Long submissaoId,
            String codigoMatriculaEstudante,
            boolean concordo,
            String comentario) {

        Submissao submissao = submissaoRepository.findById(submissaoId)
                .orElseThrow(() -> new NoSuchElementException("Submissão não encontrada com id: " + submissaoId));

        Estudante estudante = estudanteRepository.findById(new Matricula(codigoMatriculaEstudante))
                .orElseThrow(() -> new NoSuchElementException("Estudante não encontrado com matrícula: " + codigoMatriculaEstudante));

        if (!Objects.equals(submissao.getEstudante(), estudante)) {
            throw new IllegalArgumentException("O estudante só pode enviar feedback para suas próprias submissões.");
        }

        if (submissao.getStatusAtual() != StatusSubmissao.CONCLUIDA || submissao.getAvaliacaoFinal() == null) {
            throw new IllegalStateException("Só é possível enviar feedback após a conclusão da avaliação da submissão.");
        }

        AvaliacaoFinal avaliacaoFinal = submissao.getAvaliacaoFinal();
        FeedBackAvaliacao feedback = new FeedBackAvaliacao(avaliacaoFinal, estudante, concordo, comentario);
        return feedBackAvaliacaoRepository.save(feedback);
    }

    @Transactional(readOnly = true)
    public List<FeedBackAvaliacao> listarFeedbacksDoEstudante(String codigoMatriculaEstudante) {
        Matricula matricula = new Matricula(codigoMatriculaEstudante);
        if (!estudanteRepository.existsById(matricula)) {
            throw new NoSuchElementException("Estudante não encontrado com matrícula: " + codigoMatriculaEstudante);
        }
        return feedBackAvaliacaoRepository.findByEstudanteMatriculaOrderByDataHoraEnvioDesc(matricula);
    }

    @Transactional(readOnly = true)
    public List<FeedBackAvaliacao> listarHistoricoPorAvaliacao(Long avaliacaoFinalId) {
        return feedBackAvaliacaoRepository.findByAvaliacaoFinalIdOrderByDataHoraEnvioDesc(avaliacaoFinalId);
    }

    @Transactional(readOnly = true)
    public List<FeedBackAvaliacao> listarFeedbacksDasTurmasDoProfessor(String codigoMatriculaProfessor) {
        Professor professor = professorRepository.findById(new Matricula(codigoMatriculaProfessor))
                .orElseThrow(() -> new NoSuchElementException("Professor não encontrado com matrícula: " + codigoMatriculaProfessor));

        Set<Estudante> estudantesDasTurmas = professor.getTurmas().stream()
                .flatMap(turma -> turma.getEstudantes().stream())
                .collect(Collectors.toSet());

        return estudantesDasTurmas.stream()
                .flatMap(estudante -> feedBackAvaliacaoRepository
                        .findByEstudanteOrderByDataHoraEnvioDesc(estudante)
                        .stream())
                .sorted((f1, f2) -> f2.getDataHoraEnvio().compareTo(f1.getDataHoraEnvio()))
                .toList();
    }
}