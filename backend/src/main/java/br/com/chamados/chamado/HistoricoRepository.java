package br.com.chamados.chamado;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import br.com.chamados.chamado.dominio.HistoricoChamado;

public interface HistoricoRepository extends JpaRepository<HistoricoChamado, Long> {

    @EntityGraph(attributePaths = "autor")
    List<HistoricoChamado> findByChamadoIdOrderByCriadoEmAscIdAsc(Long chamadoId);
}
