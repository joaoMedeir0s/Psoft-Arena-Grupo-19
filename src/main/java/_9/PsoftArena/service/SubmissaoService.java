package _9.PsoftArena.service;

import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import _9.PsoftArena.domain.model.Atividade;
import _9.PsoftArena.domain.model.AvaliacaoFinal;
import _9.PsoftArena.domain.model.ConsultaResultadoAvaliacao;
import _9.PsoftArena.domain.model.Estudante;
import _9.PsoftArena.domain.model.Matricula;
import _9.PsoftArena.domain.model.NotificadorSubmissao;
import _9.PsoftArena.domain.model.Professor;
import _9.PsoftArena.domain.model.StatusSubmissao;
import _9.PsoftArena.domain.model.Submissao;
import _9.PsoftArena.dto.request.SubmissaoRequest;
import _9.PsoftArena.dto.response.ConsultaResultadoAvaliacaoResponse;
import _9.PsoftArena.dto.response.SubmissaoResponse;
import _9.PsoftArena.repository.AtividadeRepository;
import _9.PsoftArena.repository.EstudanteRepository;
import _9.PsoftArena.repository.ProfessorRepository;
import _9.PsoftArena.repository.SubmissaoRepository;

@Service
public class SubmissaoService {

    private final SubmissaoRepository submissaoRepository;
    private final AtividadeRepository atividadeRepository;
    private final EstudanteRepository estudanteRepository;
    private final ProfessorRepository professorRepository;
    private final List<NotificadorSubmissao> notificadores;
    private final ApplicationEventPublisher eventPublisher;
    private final FilaAvaliacao filaAvaliacao;

    public SubmissaoService(
            SubmissaoRepository submissaoRepository,
            AtividadeRepository atividadeRepository,
            EstudanteRepository estudanteRepository,
            ProfessorRepository professorRepository,
            List<NotificadorSubmissao> notificadores,
            ApplicationEventPublisher eventPublisher,
            FilaAvaliacao filaAvaliacao) {
        this.submissaoRepository = submissaoRepository;
        this.atividadeRepository = atividadeRepository;
        this.estudanteRepository = estudanteRepository;
        this.professorRepository = professorRepository;
        this.notificadores = notificadores;
        this.eventPublisher = eventPublisher;
        this.filaAvaliacao = filaAvaliacao;
    }

    /**
     * US8 e US9: Cria uma nova submissão com versão incremental (v1, v2...),
     * registra os observadores de status, salva no banco e encaminha para a fila.
     */
    @Transactional
    public SubmissaoResponse criarSubmissao(SubmissaoRequest request) {
        Atividade atividade = buscarAtividadePorId(request.atividadeId());
        Estudante estudante = buscarEstudantePorMatricula(request.matriculaEstudante());

        try {
            // Calcula a próxima versão imutável para (atividade, estudante) (US8)
            int proximaVersao = submissaoRepository.countByAtividadeAndEstudante(atividade, estudante) + 1;

            // Validações de turma, prazo, status da atividade e código ocorrem no domínio
            Submissao novaSubmissao = new Submissao(
                    proximaVersao,
                    request.codigoFonte(),
                    estudante,
                    atividade
            );

            // Anexa os observadores ativos do Spring (ex: NotificadorTerminal) (US9)
            if (notificadores != null) {
                notificadores.forEach(novaSubmissao::adicionarObservador);
            }

            // Transita de SUBMETIDA para EM_FILA registrando no histórico e notificando
            novaSubmissao.enfileirar();

            // Salva inicialmente como SUBMETIDA
            Submissao salva = submissaoRepository.save(novaSubmissao);

            // Persiste a mudança de status e o histórico
            submissaoRepository.save(salva);

            // Publica evento que será recebido após o commit
            eventPublisher.publishEvent(
                new SubmissaoEnfileiradaEvent(salva.getId()));

        return SubmissaoResponse.fromEntity(salva);
                } catch (IllegalArgumentException | IllegalStateException e) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
                }
    }

    /**
     * US9 e US10: Busca os detalhes, histórico de status e avaliação final de uma submissão.
     */
    @Transactional(readOnly = true)
    public SubmissaoResponse buscarPorId(Long id) {
        if (id == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "ID da submissão é obrigatório."
            );
        }
        Submissao submissao = submissaoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Submissão não encontrada com ID: " + id));
        return SubmissaoResponse.fromEntity(submissao);
    }

    /**
     * US8 e US9: Lista todas as versões enviadas por um estudante em uma atividade.
     */
    @Transactional(readOnly = true)
    public List<SubmissaoResponse> listarPorAtividadeEEstudante(Long atividadeId, String matriculaEstudante) {
        Atividade atividade = buscarAtividadePorId(atividadeId);
        Estudante estudante = buscarEstudantePorMatricula(matriculaEstudante);

        if (!atividade.getTurma().podeParticiparAtividade(estudante)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Acesso negado: o estudante não está matriculado na turma desta atividade."
            );
        }

        return submissaoRepository.findByAtividadeAndEstudanteOrderByVersaoAsc(atividade, estudante)
                .stream()
                .map(SubmissaoResponse::fromEntity)
                .toList();
    }

    /**
     * US9 e US10 (Visão do Professor): Lista todas as submissões enviadas para uma atividade.
     */
    @Transactional(readOnly = true)
    public List<SubmissaoResponse> listarPorAtividade(Long atividadeId) {
        Atividade atividade = buscarAtividadePorId(atividadeId);

        return submissaoRepository.findByAtividadeOrderByDataHoraSubmissaoDesc(atividade)
                .stream()
                .map(SubmissaoResponse::fromEntity)
                .toList();
    }

    // --- Métodos Auxiliares ---

    private Atividade buscarAtividadePorId(Long id) {
        return atividadeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Atividade não encontrada com ID: " + id));
    }

    private Estudante buscarEstudantePorMatricula(String codigoMatricula) {
        return estudanteRepository.findById(new Matricula(codigoMatricula))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Estudante não encontrado com matrícula: " + codigoMatricula));
    }

    @Transactional
    public void iniciarProcessamento(Long id) {

        Submissao submissao = buscarComObservadores(id);

        submissao.iniciarProcessamento();

        submissaoRepository.save(submissao);
    }

    @Transactional
    public void registrarFalha(Long id, String motivo) {

        Submissao submissao = buscarComObservadores(id); 

    submissao.registrarFalha(motivo);

    submissaoRepository.save(submissao);
}

    @Transactional
    public void concluirAvaliacao(
            Long id,
            AvaliacaoFinal avaliacaoFinal) {

        Submissao submissao = buscarComObservadores(id); 

        submissao.concluir(avaliacaoFinal);

        submissaoRepository.save(submissao);
    }

    private Professor buscarProfessorPorMatricula(String codigoMatricula) {
        return professorRepository.findById(new Matricula(codigoMatricula))
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Professor não encontrado com matrícula: " + codigoMatricula));
    }

    @Transactional
    public void reprocessar(Long submissaoId, String matriculaProfessor) {
        if (submissaoId == null || matriculaProfessor == null || matriculaProfessor.isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "IDs de submissão e professor são obrigatórios."
            );
        }

        Professor professor = buscarProfessorPorMatricula(matriculaProfessor);
        Submissao s = buscarComObservadores(submissaoId);

        if (!s.getAtividade().getTurma().isResponsavel(professor.getMatriculaDocente())) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Este professor não é responsável pela turma desta atividade.");
        }

        try {
            s.reprocessar();
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "A submissão precisa estar em status FALHA para ser reprocessada."
            );
        }
        submissaoRepository.save(s);

        eventPublisher.publishEvent(new SubmissaoEnfileiradaEvent(s.getId()));
    }

    private Submissao buscarComObservadores(Long id) {
        if (id == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "ID da submissão é obrigatório."
            );
        }
        Submissao s = submissaoRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Submissão não encontrada."));

        if (notificadores != null) {
            notificadores.forEach(s::adicionarObservador);
        }
        return s;
    }

    /**
     * US11: Consulta o resultado da avaliação de uma submissão (somente para o estudante dono e após conclusão).
     */
    @Transactional(readOnly = true)
    public ConsultaResultadoAvaliacaoResponse consultarResultado(Long submissaoId, String matriculaEstudante) {
        if (submissaoId == null || matriculaEstudante == null || matriculaEstudante.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID da submissão e matrícula do estudante são obrigatórios.");
        }

        Submissao submissao = submissaoRepository.findById(submissaoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Submissão não encontrada com ID: " + submissaoId));
        Estudante estudante = buscarEstudantePorMatricula(matriculaEstudante);

        try {
            ConsultaResultadoAvaliacao consulta = new ConsultaResultadoAvaliacao(submissao, estudante);
            return ConsultaResultadoAvaliacaoResponse.from(consulta);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, e.getMessage());
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        }
    }

    /**
     * US13: Consulta o histórico completo de submissões do próprio estudante.
     */
    @Transactional(readOnly = true)
    public List<SubmissaoResponse> listarHistoricoPorEstudante(String matriculaEstudante) {
        if (matriculaEstudante == null || matriculaEstudante.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Matrícula do estudante é obrigatória.");
        }

        Estudante estudante = buscarEstudantePorMatricula(matriculaEstudante);

        return submissaoRepository.findByEstudanteOrderByDataHoraSubmissaoDesc(estudante)
                .stream()
                .map(SubmissaoResponse::fromEntity)
                .toList();
    }

    /**
     * US14: Lista as submissões de uma atividade para o professor responsável, com filtro opcional por status.
     */
    @Transactional(readOnly = true)
    public List<SubmissaoResponse> listarPorAtividadeEProfessor(
            Long atividadeId,
            String matriculaProfessor,
            StatusSubmissao status) {

        if (atividadeId == null || matriculaProfessor == null || matriculaProfessor.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "ID da atividade e matrícula do professor são obrigatórios.");
        }

        Atividade atividade = buscarAtividadePorId(atividadeId);
        Professor professor = buscarProfessorPorMatricula(matriculaProfessor);

        if (!atividade.pertenceAoProfessor(professor)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Acesso negado: o professor não é responsável pela turma desta atividade (US14)."
            );
        }

        List<Submissao> submissoes = (status != null)
                ? submissaoRepository.findByAtividadeAndStatusAtualOrderByDataHoraSubmissaoDesc(atividade, status)
                : submissaoRepository.findByAtividadeOrderByDataHoraSubmissaoDesc(atividade);

        return submissoes.stream()
                .map(SubmissaoResponse::fromEntity)
                .toList();
    }

}
