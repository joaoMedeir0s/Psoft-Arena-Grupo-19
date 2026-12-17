package _9.PsoftArena.domain.model;

import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;

@Entity
@Getter
@Table(name = "tb_professor")
public class Professor extends Usuario {

    @EmbeddedId
    private Matricula matriculaDocente;

    @OneToMany(mappedBy = "professor")
    private Set<Turma> turmas = new HashSet<>();

    protected Professor() {
    }

     @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((matriculaDocente == null) ? 0 : matriculaDocente.hashCode());
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        Professor other = (Professor) obj;
        if (matriculaDocente == null) {
            if (other.matriculaDocente != null)
                return false;
        } else if (!matriculaDocente.equals(other.matriculaDocente))
            return false;
        return true;
    }

    // Construtor padrao exigido pelo JPA / Hibernate
    public Professor(String codigoMatriculaDocente, String nome, String email) {
        super(nome, email);
        this.matriculaDocente = new Matricula(codigoMatriculaDocente);
    }
}