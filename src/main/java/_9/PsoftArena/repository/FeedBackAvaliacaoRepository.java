package _9.PsoftArena.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import _9.PsoftArena.domain.model.Estudante;
import _9.PsoftArena.domain.model.FeedBackAvaliacao;
import _9.PsoftArena.domain.model.Matricula;

public interface FeedBackAvaliacaoRepository extends JpaRepository<FeedBackAvaliacao, Long> {

    List<FeedBackAvaliacao> findByAvaliacaoFinalIdOrderByDataHoraEnvioDesc(Long avaliacaoFinalId);

    List<FeedBackAvaliacao> findByEstudanteOrderByDataHoraEnvioDesc(Estudante estudante);

    List<FeedBackAvaliacao> findByEstudanteMatriculaOrderByDataHoraEnvioDesc(Matricula matricula);
}