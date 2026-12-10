package br.com.chamados.chamado;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import br.com.chamados.chamado.dominio.Chamado;
import br.com.chamados.chamado.dominio.Prioridade;
import br.com.chamados.chamado.dominio.Status;

public interface ChamadoRepository extends JpaRepository<Chamado, Long>, JpaSpecificationExecutor<Chamado> {

    /** Carrega cliente e técnico junto, evitando N+1 consultas na listagem. */
    @Override
    @EntityGraph(attributePaths = {"cliente", "tecnico"})
    Page<Chamado> findAll(Specification<Chamado> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"cliente", "tecnico"})
    Optional<Chamado> findComPessoasById(Long id);

    @EntityGraph(attributePaths = {"cliente", "tecnico"})
    List<Chamado> findTop5ByOrderByAtualizadoEmDesc();

    @EntityGraph(attributePaths = {"cliente", "tecnico"})
    List<Chamado> findTop5ByClienteIdOrderByAtualizadoEmDesc(Long clienteId);

    // ---- Indicadores do painel ----

    interface ContagemPorStatus {
        Status getStatus();

        long getTotal();
    }

    interface ContagemPorPrioridade {
        Prioridade getPrioridade();

        long getTotal();
    }

    @Query("select c.status as status, count(c) as total from Chamado c group by c.status")
    List<ContagemPorStatus> contarPorStatus();

    @Query("select c.status as status, count(c) as total from Chamado c where c.cliente.id = :clienteId group by c.status")
    List<ContagemPorStatus> contarPorStatusDoCliente(Long clienteId);

    @Query("select c.prioridade as prioridade, count(c) as total from Chamado c where c.status in :status group by c.prioridade")
    List<ContagemPorPrioridade> contarPorPrioridade(Collection<Status> status);

    @Query("""
            select c.prioridade as prioridade, count(c) as total from Chamado c
            where c.status in :status and c.cliente.id = :clienteId group by c.prioridade""")
    List<ContagemPorPrioridade> contarPorPrioridadeDoCliente(Collection<Status> status, Long clienteId);

    long countByStatusInAndPrazoResolucaoBefore(Collection<Status> status, Instant agora);

    long countByClienteIdAndStatusInAndPrazoResolucaoBefore(Long clienteId, Collection<Status> status, Instant agora);

    long countByTecnicoIdAndStatusIn(Long tecnicoId, Collection<Status> status);

    long countByTecnicoIsNullAndStatusIn(Collection<Status> status);

    @Query(value = """
            select cast(avg(extract(epoch from (resolvido_em - criado_em))) / 3600 as double precision)
            from chamados where resolvido_em is not null""", nativeQuery = true)
    Double tempoMedioResolucaoHoras();

    @Query(value = """
            select cast(avg(extract(epoch from (resolvido_em - criado_em))) / 3600 as double precision)
            from chamados where resolvido_em is not null and cliente_id = :clienteId""", nativeQuery = true)
    Double tempoMedioResolucaoHorasDoCliente(Long clienteId);
}
