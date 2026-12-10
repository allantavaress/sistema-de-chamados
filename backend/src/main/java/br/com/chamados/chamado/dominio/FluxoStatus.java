package br.com.chamados.chamado.dominio;

import static br.com.chamados.chamado.dominio.Status.ABERTO;
import static br.com.chamados.chamado.dominio.Status.AGUARDANDO_CLIENTE;
import static br.com.chamados.chamado.dominio.Status.CANCELADO;
import static br.com.chamados.chamado.dominio.Status.EM_ANDAMENTO;
import static br.com.chamados.chamado.dominio.Status.FECHADO;
import static br.com.chamados.chamado.dominio.Status.RESOLVIDO;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import br.com.chamados.usuario.Usuario;

/**
 * Regras de transição de status. É a única fonte da verdade: o back-end valida com ela
 * e devolve ao front-end as transições permitidas, que viram os botões da tela.
 *
 * <pre>
 *  ABERTO ──► EM_ANDAMENTO ◄──► AGUARDANDO_CLIENTE
 *    │             │                   │
 *    ▼             ▼                   ▼
 * CANCELADO    RESOLVIDO ◄─────────────┘
 *                  │  ▲ (reabrir)
 *                  ▼  │
 *               FECHADO (confirmado pelo solicitante)
 * </pre>
 */
public final class FluxoStatus {

    private static final Map<Status, Set<Status>> EQUIPE = Map.of(
            ABERTO, EnumSet.of(EM_ANDAMENTO, CANCELADO),
            EM_ANDAMENTO, EnumSet.of(AGUARDANDO_CLIENTE, RESOLVIDO),
            AGUARDANDO_CLIENTE, EnumSet.of(EM_ANDAMENTO, RESOLVIDO),
            RESOLVIDO, EnumSet.of(EM_ANDAMENTO));

    private static final Map<Status, Set<Status>> SOLICITANTE = Map.of(
            ABERTO, EnumSet.of(CANCELADO),
            RESOLVIDO, EnumSet.of(FECHADO, EM_ANDAMENTO));

    private FluxoStatus() {
    }

    public static Set<Status> permitidas(Chamado chamado, Usuario usuario) {
        Set<Status> resultado = EnumSet.noneOf(Status.class);
        if (usuario.isEquipe()) {
            resultado.addAll(EQUIPE.getOrDefault(chamado.getStatus(), Set.of()));
        }
        if (chamado.getCliente().getId().equals(usuario.getId())) {
            resultado.addAll(SOLICITANTE.getOrDefault(chamado.getStatus(), Set.of()));
        }
        return resultado;
    }
}
