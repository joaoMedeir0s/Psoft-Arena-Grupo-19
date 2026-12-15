package _9.PsoftArena.domain.model;

import java.time.LocalDateTime;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;

@Entity
@Table(name = "tb_feedback_avaliacao")
@Getter
public class FeedBackAvaliacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(columnDefinition = "TEXT")
    private String comentario;

    @Column(nullable = false)
    private boolean concordo;

    @Column(nullable = false)
    private LocalDateTime dataHoraEnvio;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "avaliacao_final_id", nullable = false)
    private AvaliacaoFinal avaliacaoFinal;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "estudante_matricula", nullable = false)
    private Estudante estudante;

    protected FeedBackAvaliacao() {
    }

    public FeedBackAvaliacao(AvaliacaoFinal avaliacaoFinal, Estudante estudante, boolean concordo, String comentario) {
        if (avaliacaoFinal == null) {
            throw new IllegalArgumentException("A avaliação final é obrigatória para enviar feedback.");
        }
        if (estudante == null) {
            throw new IllegalArgumentException("O estudante é obrigatório para enviar feedback.");
        }
        this.avaliacaoFinal = avaliacaoFinal;
        this.estudante = estudante;
        this.concordo = concordo;
        this.comentario = comentario != null ? comentario.trim() : "";
        this.dataHoraEnvio = LocalDateTime.now();
    }

    public boolean isConcordo() {
        return concordo;
    }

    public boolean pertenceAoEstudante(Estudante outroEstudante) {
        if (outroEstudante == null || this.estudante == null) {
            return false;
        }
        return Objects.equals(this.estudante, outroEstudante);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FeedBackAvaliacao that)) return false;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}