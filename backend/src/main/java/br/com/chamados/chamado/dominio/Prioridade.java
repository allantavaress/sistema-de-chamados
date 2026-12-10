package br.com.chamados.chamado.dominio;

import java.time.Duration;

/** Cada prioridade define o prazo (SLA) para resolver o chamado a partir da abertura. */
public enum Prioridade {
    BAIXA(Duration.ofHours(72)),
    MEDIA(Duration.ofHours(24)),
    ALTA(Duration.ofHours(8)),
    CRITICA(Duration.ofHours(4));

    private final Duration prazo;

    Prioridade(Duration prazo) {
        this.prazo = prazo;
    }

    public Duration getPrazo() {
        return prazo;
    }
}
