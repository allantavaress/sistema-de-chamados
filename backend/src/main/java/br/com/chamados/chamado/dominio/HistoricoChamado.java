package br.com.chamados.chamado.dominio;

import java.time.Instant;

import br.com.chamados.usuario.Usuario;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Trilha de auditoria: quem mudou o quê e quando. */
@Entity
@Table(name = "historico_chamados")
public class HistoricoChamado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "chamado_id", nullable = false)
    private Chamado chamado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "autor_id")
    private Usuario autor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoEvento tipo;

    @Column(name = "valor_anterior", length = 150)
    private String valorAnterior;

    @Column(name = "valor_novo", length = 150)
    private String valorNovo;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    protected HistoricoChamado() {
    }

    public HistoricoChamado(Chamado chamado, Usuario autor, TipoEvento tipo, String valorAnterior,
            String valorNovo) {
        this.chamado = chamado;
        this.autor = autor;
        this.tipo = tipo;
        this.valorAnterior = valorAnterior;
        this.valorNovo = valorNovo;
        this.criadoEm = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Usuario getAutor() {
        return autor;
    }

    public TipoEvento getTipo() {
        return tipo;
    }

    public String getValorAnterior() {
        return valorAnterior;
    }

    public String getValorNovo() {
        return valorNovo;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }
}
