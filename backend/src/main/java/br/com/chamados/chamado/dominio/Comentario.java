package br.com.chamados.chamado.dominio;

import java.time.Instant;

import br.com.chamados.usuario.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "comentarios")
public class Comentario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "chamado_id", nullable = false)
    private Chamado chamado;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "autor_id", nullable = false)
    private Usuario autor;

    @Column(nullable = false, columnDefinition = "text")
    private String texto;

    /** Nota interna: visível só para a equipe de suporte. */
    @Column(nullable = false)
    private boolean interno;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    protected Comentario() {
    }

    public Comentario(Chamado chamado, Usuario autor, String texto, boolean interno) {
        this.chamado = chamado;
        this.autor = autor;
        this.texto = texto;
        this.interno = interno;
        this.criadoEm = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Chamado getChamado() {
        return chamado;
    }

    public Usuario getAutor() {
        return autor;
    }

    public String getTexto() {
        return texto;
    }

    public boolean isInterno() {
        return interno;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }
}
