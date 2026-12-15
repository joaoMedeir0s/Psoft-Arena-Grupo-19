package _9.PsoftArena.domain.model;

import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

@Entity
@Table(name = "tb_modelo_llm")
public class ModeloLLM {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Getter
    private Long id;

    @Column(nullable = false)
    @Getter
    private String nomeModelo;

    @Column(nullable = false)
    @Getter
    private String urlApi;

    // Sem @Getter público para proteger a credencial nas consultas (US18)
    @Column(nullable = false)
    private String chaveApi;

    protected ModeloLLM() {
    }

    public ModeloLLM(String nomeModelo, String urlApi, String chaveApi) {
        validarCampos(nomeModelo, urlApi, chaveApi);
        this.nomeModelo = nomeModelo.trim();
        this.urlApi = urlApi.trim();
        this.chaveApi = chaveApi.trim();
    }

    public void atualizar(String nomeModelo, String urlApi, String novaChaveApi) {
        if (nomeModelo == null || nomeModelo.isBlank()) {
            throw new IllegalArgumentException("Nome do modelo LLM é obrigatório.");
        }
        if (urlApi == null || urlApi.isBlank()) {
            throw new IllegalArgumentException("URL da API é obrigatória.");
        }
        this.nomeModelo = nomeModelo.trim();
        this.urlApi = urlApi.trim();
        if (novaChaveApi != null && !novaChaveApi.isBlank()) {
            this.chaveApi = novaChaveApi.trim();
        }
    }

    // Acesso restrito ao pacote de domínio para integração com ClienteLLM
    String acessarChaveApiSegura() {
        return chaveApi;
    }

    private static void validarCampos(String nomeModelo, String urlApi, String chaveApi) {
        if (nomeModelo == null || nomeModelo.isBlank()) {
            throw new IllegalArgumentException("Nome do modelo LLM é obrigatório.");
        }
        if (urlApi == null || urlApi.isBlank()) {
            throw new IllegalArgumentException("URL da API é obrigatória.");
        }
        if (chaveApi == null || chaveApi.isBlank()) {
            throw new IllegalArgumentException("Chave da API é obrigatória.");
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ModeloLLM that)) return false;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
