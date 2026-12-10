package br.com.chamados.chamado;

import java.net.URI;
import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.chamados.chamado.dominio.Categoria;
import br.com.chamados.chamado.dominio.Prioridade;
import br.com.chamados.chamado.dominio.Status;
import br.com.chamados.chamado.dto.ChamadoDtos.AtribuicaoRequest;
import br.com.chamados.chamado.dto.ChamadoDtos.ChamadoDetalhe;
import br.com.chamados.chamado.dto.ChamadoDtos.ChamadoResumo;
import br.com.chamados.chamado.dto.ChamadoDtos.ComentarioRequest;
import br.com.chamados.chamado.dto.ChamadoDtos.NovoChamadoRequest;
import br.com.chamados.chamado.dto.ChamadoDtos.PrioridadeRequest;
import br.com.chamados.chamado.dto.ChamadoDtos.TransicaoRequest;
import br.com.chamados.comum.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/chamados")
@Validated
@Tag(name = "Chamados")
public class ChamadoController {

    private final ChamadoService service;

    public ChamadoController(ChamadoService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lista chamados com filtros e paginação (clientes veem só os próprios)")
    public PageResponse<ChamadoResumo> listar(
            @RequestParam(required = false) Set<Status> status,
            @RequestParam(required = false) Prioridade prioridade,
            @RequestParam(required = false) Categoria categoria,
            @RequestParam(required = false) String busca,
            @RequestParam(defaultValue = "TODOS") FiltroChamados.Atribuicao atribuicao,
            @RequestParam(defaultValue = "false") boolean atrasados,
            @RequestParam(defaultValue = "RECENTES") FiltroChamados.Ordem ordem,
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int tamanho) {
        FiltroChamados filtro = new FiltroChamados(status, prioridade, categoria, busca, atribuicao, atrasados);
        return service.listar(filtro, PageRequest.of(pagina, tamanho, ordem.getSort()));
    }

    @PostMapping
    @Operation(summary = "Abre um novo chamado")
    public ResponseEntity<ChamadoDetalhe> abrir(@Valid @RequestBody NovoChamadoRequest req) {
        ChamadoDetalhe criado = service.abrir(req);
        return ResponseEntity.created(URI.create("/api/chamados/" + criado.id())).body(criado);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalhes, comentários, histórico e ações permitidas")
    public ChamadoDetalhe detalhar(@PathVariable Long id) {
        return service.detalhar(id);
    }

    @PostMapping("/{id}/transicoes")
    @Operation(summary = "Muda o status do chamado (respeitando o fluxo permitido)")
    public ChamadoDetalhe transicionar(@PathVariable Long id, @Valid @RequestBody TransicaoRequest req) {
        return service.transicionar(id, req);
    }

    @PostMapping("/{id}/assumir")
    @Operation(summary = "O técnico logado assume o chamado")
    public ChamadoDetalhe assumir(@PathVariable Long id) {
        return service.assumir(id);
    }

    @PutMapping("/{id}/tecnico")
    @Operation(summary = "Atribui o chamado a um técnico")
    public ChamadoDetalhe atribuir(@PathVariable Long id, @Valid @RequestBody AtribuicaoRequest req) {
        return service.atribuir(id, req.tecnicoId());
    }

    @PutMapping("/{id}/prioridade")
    @Operation(summary = "Altera a prioridade (e recalcula o prazo)")
    public ChamadoDetalhe alterarPrioridade(@PathVariable Long id, @Valid @RequestBody PrioridadeRequest req) {
        return service.alterarPrioridade(id, req.prioridade());
    }

    @PostMapping("/{id}/comentarios")
    @Operation(summary = "Adiciona um comentário (ou nota interna, para a equipe)")
    public ChamadoDetalhe comentar(@PathVariable Long id, @Valid @RequestBody ComentarioRequest req) {
        return service.comentar(id, req);
    }
}
