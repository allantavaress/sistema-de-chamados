package br.com.chamados.comum;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;

/** Formato estável de paginação para o front-end (evita serializar PageImpl diretamente). */
public record PageResponse<T>(List<T> itens, int pagina, int tamanho, long totalItens, int totalPaginas) {

    public static <E, T> PageResponse<T> de(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(page.getContent().stream().map(mapper).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
