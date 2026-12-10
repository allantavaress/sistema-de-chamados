package br.com.chamados.chamado.dto;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import br.com.chamados.chamado.dominio.Categoria;
import br.com.chamados.chamado.dominio.Chamado;
import br.com.chamados.chamado.dominio.Comentario;
import br.com.chamados.chamado.dominio.HistoricoChamado;
import br.com.chamados.chamado.dominio.Prioridade;
import br.com.chamados.chamado.dominio.Status;
import br.com.chamados.chamado.dominio.TipoEvento;
import br.com.chamados.usuario.dto.UsuarioDtos.UsuarioResumo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class ChamadoDtos {

    private ChamadoDtos() {
    }

    // ---------- Requisições ----------

    public record NovoChamadoRequest(
            @NotBlank @Size(min = 5, max = 150) String titulo,
            @NotBlank @Size(min = 10, max = 5000) String descricao,
            @NotNull Prioridade prioridade,
            @NotNull Categoria categoria) {
    }

    public record TransicaoRequest(@NotNull Status status, @Size(max = 5000) String comentario) {
    }

    public record AtribuicaoRequest(@NotNull Long tecnicoId) {
    }

    public record PrioridadeRequest(@NotNull Prioridade prioridade) {
    }

    public record ComentarioRequest(@NotBlank @Size(max = 5000) String texto, Boolean interno) {

        public boolean marcadoComoInterno() {
            return Boolean.TRUE.equals(interno);
        }
    }

    // ---------- Respostas ----------

    public record ChamadoResumo(
            Long id, String titulo, Status status, Prioridade prioridade, Categoria categoria,
            UsuarioResumo cliente, UsuarioResumo tecnico,
            Instant criadoEm, Instant atualizadoEm, Instant prazoResolucao, boolean atrasado) {

        public static ChamadoResumo de(Chamado c) {
            return new ChamadoResumo(c.getId(), c.getTitulo(), c.getStatus(), c.getPrioridade(), c.getCategoria(),
                    UsuarioResumo.de(c.getCliente()), UsuarioResumo.de(c.getTecnico()),
                    c.getCriadoEm(), c.getAtualizadoEm(), c.getPrazoResolucao(), c.isAtrasado());
        }
    }

    /** O que o usuário logado pode fazer neste chamado. O front-end só desenha o que vier aqui. */
    public record Acoes(
            Set<Status> transicoes,
            boolean assumir,
            boolean atribuir,
            boolean alterarPrioridade,
            boolean comentar,
            boolean comentarInterno) {
    }

    public record ChamadoDetalhe(
            Long id, String titulo, String descricao, Status status, Prioridade prioridade, Categoria categoria,
            UsuarioResumo cliente, UsuarioResumo tecnico,
            Instant criadoEm, Instant atualizadoEm, Instant prazoResolucao, Instant resolvidoEm, Instant fechadoEm,
            boolean atrasado,
            List<ComentarioResponse> comentarios,
            List<EventoResponse> historico,
            Acoes acoes) {

        public static ChamadoDetalhe de(Chamado c, List<ComentarioResponse> comentarios,
                List<EventoResponse> historico, Acoes acoes) {
            return new ChamadoDetalhe(c.getId(), c.getTitulo(), c.getDescricao(), c.getStatus(), c.getPrioridade(),
                    c.getCategoria(), UsuarioResumo.de(c.getCliente()), UsuarioResumo.de(c.getTecnico()),
                    c.getCriadoEm(), c.getAtualizadoEm(), c.getPrazoResolucao(), c.getResolvidoEm(),
                    c.getFechadoEm(), c.isAtrasado(), comentarios, historico, acoes);
        }
    }

    public record ComentarioResponse(Long id, String texto, boolean interno, UsuarioResumo autor, Instant criadoEm) {

        public static ComentarioResponse de(Comentario c) {
            return new ComentarioResponse(c.getId(), c.getTexto(), c.isInterno(), UsuarioResumo.de(c.getAutor()),
                    c.getCriadoEm());
        }
    }

    public record EventoResponse(Long id, TipoEvento tipo, String valorAnterior, String valorNovo,
            UsuarioResumo autor, Instant criadoEm) {

        public static EventoResponse de(HistoricoChamado h) {
            return new EventoResponse(h.getId(), h.getTipo(), h.getValorAnterior(), h.getValorNovo(),
                    UsuarioResumo.de(h.getAutor()), h.getCriadoEm());
        }
    }
}
