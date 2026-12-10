package br.com.chamados.chamado;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import br.com.chamados.chamado.dominio.Categoria;
import br.com.chamados.chamado.dominio.Chamado;
import br.com.chamados.chamado.dominio.Prioridade;
import br.com.chamados.chamado.dominio.Status;
import br.com.chamados.usuario.Usuario;
import jakarta.persistence.criteria.Predicate;

/** Filtros da listagem de chamados, convertidos em uma consulta JPA (Specification). */
public record FiltroChamados(
        Set<Status> status,
        Prioridade prioridade,
        Categoria categoria,
        String busca,
        Atribuicao atribuicao,
        boolean somenteAtrasados) {

    public enum Atribuicao {
        TODOS, MEUS, SEM_TECNICO
    }

    public enum Ordem {
        RECENTES(Sort.by(Sort.Direction.DESC, "criadoEm")),
        ANTIGOS(Sort.by(Sort.Direction.ASC, "criadoEm")),
        ATUALIZADOS(Sort.by(Sort.Direction.DESC, "atualizadoEm")),
        PRAZO(Sort.by(Sort.Direction.ASC, "prazoResolucao"));

        private final Sort sort;

        Ordem(Sort sort) {
            this.sort = sort.and(Sort.by(Sort.Direction.DESC, "id"));
        }

        public Sort getSort() {
            return sort;
        }
    }

    public Specification<Chamado> paraUsuario(Usuario usuario) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();

            // Clientes só enxergam os próprios chamados
            if (!usuario.isEquipe()) {
                p.add(cb.equal(root.get("cliente").get("id"), usuario.getId()));
            }
            if (status != null && !status.isEmpty()) {
                p.add(root.get("status").in(status));
            }
            if (prioridade != null) {
                p.add(cb.equal(root.get("prioridade"), prioridade));
            }
            if (categoria != null) {
                p.add(cb.equal(root.get("categoria"), categoria));
            }
            if (atribuicao == Atribuicao.MEUS) {
                p.add(cb.equal(root.get("tecnico").get("id"), usuario.getId()));
            } else if (atribuicao == Atribuicao.SEM_TECNICO) {
                p.add(cb.isNull(root.get("tecnico")));
            }
            if (somenteAtrasados) {
                p.add(root.get("status").in(Status.ATIVOS));
                p.add(cb.lessThan(root.get("prazoResolucao"), Instant.now()));
            }
            if (busca != null && !busca.isBlank()) {
                String termo = busca.trim();
                String numero = termo.startsWith("#") ? termo.substring(1) : termo;
                Predicate porTitulo = cb.like(cb.lower(root.get("titulo")), "%" + termo.toLowerCase() + "%");
                if (numero.matches("\\d{1,18}")) {
                    p.add(cb.or(porTitulo, cb.equal(root.get("id"), Long.valueOf(numero))));
                } else {
                    p.add(porTitulo);
                }
            }
            return cb.and(p.toArray(Predicate[]::new));
        };
    }
}
