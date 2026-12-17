package _9.PsoftArena.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import _9.PsoftArena.domain.model.ModeloLLM;

public interface ModeloLLMRepository extends JpaRepository<ModeloLLM, Long> {

    Optional<ModeloLLM> findByNomeModeloIgnoreCaseAndUrlApiIgnoreCase(String nomeModelo, String urlApi);

    boolean existsByNomeModeloIgnoreCaseAndUrlApiIgnoreCase(String nomeModelo, String urlApi);
}