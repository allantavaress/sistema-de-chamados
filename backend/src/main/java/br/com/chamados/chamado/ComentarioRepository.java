package br.com.chamados.chamado;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import br.com.chamados.chamado.dominio.Comentario;

public interface ComentarioRepository extends JpaRepository<Comentario, Long> {

    @EntityGraph(attributePaths = "autor")
    List<Comentario> findByChamadoIdOrderByCriadoEmAscIdAsc(Long chamadoId);

    @EntityGraph(attributePaths = "autor")
    List<Comentario> findByChamadoIdAndInternoFalseOrderByCriadoEmAscIdAsc(Long chamadoId);
}
