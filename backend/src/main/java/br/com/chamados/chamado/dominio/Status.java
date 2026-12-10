package br.com.chamados.chamado.dominio;

import java.util.EnumSet;
import java.util.Set;

public enum Status {
    ABERTO("Aberto"),
    EM_ANDAMENTO("Em andamento"),
    AGUARDANDO_CLIENTE("Aguardando cliente"),
    RESOLVIDO("Resolvido"),
    FECHADO("Fechado"),
    CANCELADO("Cancelado");

    public static final Set<Status> ATIVOS = EnumSet.of(ABERTO, EM_ANDAMENTO, AGUARDANDO_CLIENTE);

    private final String rotulo;

    Status(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }

    /** Ainda precisa de trabalho da equipe (conta para SLA). */
    public boolean isAtivo() {
        return ATIVOS.contains(this);
    }

    /** Não aceita mais interação. */
    public boolean isEncerrado() {
        return this == FECHADO || this == CANCELADO;
    }
}
