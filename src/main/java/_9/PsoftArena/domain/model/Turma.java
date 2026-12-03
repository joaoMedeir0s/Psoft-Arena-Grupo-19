package _9.PsoftArena.domain.model;

import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity 
@Table(name = "tb_turma")
@Getter 
@Setter
public class Turma {
   
    @Column(nullable = false)
    private String nome;

    @Id
    @Column(nullable = false, unique = true)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long codigo;


    @Column(nullable = false)
    private String periodoLetivo;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusTurma statusTurma;

    @ManyToMany 
    @JoinTable(
            name = "turma_estudante",
            joinColumns = @JoinColumn(name = "turma_id"),
            inverseJoinColumns = @JoinColumn(name = "estudante_id"))
    private Set<Estudante> estudantes = new HashSet<>();

    @ManyToOne
    @JoinColumn(name = "professor_matricula", nullable = false)
    private Professor professor;


    protected Turma(){
    }

    public Turma(String nome, String periodoLetivo, Professor professor) {
        this.nome = nome;
        this.periodoLetivo = periodoLetivo;
        this.statusTurma = StatusTurma.ATIVA; 
        this.professor = professor;
    }

    public void encerrar() {
        this.statusTurma = StatusTurma.ENCERRADA;
    }

    public boolean isAtiva() {
        return this.statusTurma == StatusTurma.ATIVA;
    }

    public boolean podeReceberMatriculas(Estudante estudante) {
        return statusTurma == StatusTurma.ATIVA && !estudantes.contains(estudante);
    }

    public boolean podeReceberAtividades() {
        return statusTurma == StatusTurma.ATIVA;
    }

    public void adicionarEstudante(Estudante estudante) {
        if (!podeReceberMatriculas(estudante)) {
            throw new IllegalStateException("Turma já encerrada");
        }
        estudantes.add(estudante);
    }

    public boolean podeRemoverEstudante(Estudante estudante) {
        return statusTurma == StatusTurma.ATIVA && estudantes.contains(estudante);
    }

    public void removerEstudante(Estudante estudante) {
        if (statusTurma == StatusTurma.ENCERRADA) {
            throw new IllegalStateException("Turma encerrada nao pode ter estudantes removidos");
        }
        if (!estudantes.contains(estudante)) {
            throw new IllegalStateException("Estudante nao esta associado a esta turma");
        }
        estudantes.remove(estudante);
    }

    public boolean podeParticiparAtividade(Estudante estudante) {
        return estudante != null && this.estudantes.contains(estudante);
    }

    public boolean isResponsavel(Matricula matricula) {
        return matricula != null
            && this.professor != null
            && matricula.equals(this.professor.getMatriculaDocente());
    }
}
