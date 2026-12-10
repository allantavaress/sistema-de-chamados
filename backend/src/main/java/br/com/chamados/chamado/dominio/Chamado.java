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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "chamados")
public class Chamado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false, columnDefinition = "text")
    private String descricao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Status status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Prioridade prioridade;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Categoria categoria;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Usuario cliente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tecnico_id")
    private Usuario tecnico;

    @Column(name = "prazo_resolucao", nullable = false)
    private Instant prazoResolucao;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @Column(name = "resolvido_em")
    private Instant resolvidoEm;

    @Column(name = "fechado_em")
    private Instant fechadoEm;

    /** Bloqueio otimista: impede que dois técnicos sobrescrevam a alteração um do outro. */
    @Version
    private Long versao;

    protected Chamado() {
    }

    public Chamado(String titulo, String descricao, Prioridade prioridade, Categoria categoria, Usuario cliente,
            Instant criadoEm) {
        this.titulo = titulo;
        this.descricao = descricao;
        this.prioridade = prioridade;
        this.categoria = categoria;
        this.cliente = cliente;
        this.status = Status.ABERTO;
        this.criadoEm = criadoEm;
        this.atualizadoEm = criadoEm;
        this.prazoResolucao = criadoEm.plus(prioridade.getPrazo());
    }

    @PreUpdate
    void aoAtualizar() {
        atualizadoEm = Instant.now();
    }

    /** Marca o chamado como atualizado mesmo quando só entra um comentário. */
    public void registrarAtividade() {
        atualizadoEm = Instant.now();
    }

    public void alterarStatus(Status novo) {
        Instant agora = Instant.now();
        if (novo == Status.RESOLVIDO) {
            resolvidoEm = agora;
        } else if (novo.isAtivo()) {
            resolvidoEm = null; // reaberto
        }
        fechadoEm = novo.isEncerrado() ? agora : null;
        status = novo;
        registrarAtividade();
    }

    public void alterarPrioridade(Prioridade nova) {
        prioridade = nova;
        prazoResolucao = criadoEm.plus(nova.getPrazo());
        registrarAtividade();
    }

    public void atribuirA(Usuario tecnico) {
        this.tecnico = tecnico;
        registrarAtividade();
    }

    public boolean isAtrasado() {
        return status.isAtivo() && Instant.now().isAfter(prazoResolucao);
    }

    public Long getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public Status getStatus() {
        return status;
    }

    public Prioridade getPrioridade() {
        return prioridade;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public Usuario getCliente() {
        return cliente;
    }

    public Usuario getTecnico() {
        return tecnico;
    }

    public Instant getPrazoResolucao() {
        return prazoResolucao;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    public Instant getResolvidoEm() {
        return resolvidoEm;
    }

    public Instant getFechadoEm() {
        return fechadoEm;
    }
}
