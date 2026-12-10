package br.com.chamados.dashboard;

import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.chamados.auth.UsuarioAtual;
import br.com.chamados.chamado.ChamadoRepository;
import br.com.chamados.chamado.dominio.Chamado;
import br.com.chamados.chamado.dominio.Prioridade;
import br.com.chamados.chamado.dominio.Status;
import br.com.chamados.chamado.dto.ChamadoDtos.ChamadoResumo;
import br.com.chamados.usuario.Usuario;

@Service
public class DashboardService {

    private final ChamadoRepository chamados;
    private final UsuarioAtual usuarioAtual;

    public DashboardService(ChamadoRepository chamados, UsuarioAtual usuarioAtual) {
        this.chamados = chamados;
        this.usuarioAtual = usuarioAtual;
    }

    /**
     * Indicadores do painel. A equipe vê o sistema inteiro; o cliente vê só os próprios chamados.
     *
     * @param atribuidosAMim e semTecnico vêm nulos para clientes
     */
    public record DashboardResponse(
            Map<Status, Long> porStatus,
            Map<Prioridade, Long> ativosPorPrioridade,
            long ativos,
            long atrasados,
            Long atribuidosAMim,
            Long semTecnico,
            Double tempoMedioResolucaoHoras,
            List<ChamadoResumo> recentes) {
    }

    @Transactional(readOnly = true)
    public DashboardResponse obter() {
        Usuario usuario = usuarioAtual.obter();
        Instant agora = Instant.now();
        boolean equipe = usuario.isEquipe();
        Long id = usuario.getId();

        Map<Status, Long> porStatus = new EnumMap<>(Status.class);
        for (Status s : Status.values()) {
            porStatus.put(s, 0L);
        }
        (equipe ? chamados.contarPorStatus() : chamados.contarPorStatusDoCliente(id))
                .forEach(c -> porStatus.put(c.getStatus(), c.getTotal()));

        Map<Prioridade, Long> porPrioridade = new EnumMap<>(Prioridade.class);
        for (Prioridade p : Prioridade.values()) {
            porPrioridade.put(p, 0L);
        }
        (equipe ? chamados.contarPorPrioridade(Status.ATIVOS)
                : chamados.contarPorPrioridadeDoCliente(Status.ATIVOS, id))
                .forEach(c -> porPrioridade.put(c.getPrioridade(), c.getTotal()));

        long ativos = Status.ATIVOS.stream().mapToLong(porStatus::get).sum();
        long atrasados = equipe
                ? chamados.countByStatusInAndPrazoResolucaoBefore(Status.ATIVOS, agora)
                : chamados.countByClienteIdAndStatusInAndPrazoResolucaoBefore(id, Status.ATIVOS, agora);
        Double tempoMedio = equipe ? chamados.tempoMedioResolucaoHoras()
                : chamados.tempoMedioResolucaoHorasDoCliente(id);
        List<Chamado> recentes = equipe ? chamados.findTop5ByOrderByAtualizadoEmDesc()
                : chamados.findTop5ByClienteIdOrderByAtualizadoEmDesc(id);

        return new DashboardResponse(
                porStatus,
                porPrioridade,
                ativos,
                atrasados,
                equipe ? chamados.countByTecnicoIdAndStatusIn(id, Status.ATIVOS) : null,
                equipe ? chamados.countByTecnicoIsNullAndStatusIn(Status.ATIVOS) : null,
                tempoMedio,
                recentes.stream().map(ChamadoResumo::de).toList());
    }
}
