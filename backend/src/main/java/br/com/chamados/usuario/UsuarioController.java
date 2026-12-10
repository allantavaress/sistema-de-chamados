package br.com.chamados.usuario;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.chamados.comum.PageResponse;
import br.com.chamados.usuario.dto.UsuarioDtos.AtualizarUsuarioRequest;
import br.com.chamados.usuario.dto.UsuarioDtos.CriarUsuarioRequest;
import br.com.chamados.usuario.dto.UsuarioDtos.RedefinirSenhaRequest;
import br.com.chamados.usuario.dto.UsuarioDtos.UsuarioResponse;
import br.com.chamados.usuario.dto.UsuarioDtos.UsuarioResumo;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/usuarios")
@Validated
@Tag(name = "Usuários")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<UsuarioResponse> listar(@RequestParam(required = false) String busca,
            @RequestParam(defaultValue = "0") @Min(0) int pagina,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int tamanho) {
        return service.listar(busca, PageRequest.of(pagina, tamanho, Sort.by("nome")));
    }

    @GetMapping("/equipe")
    @PreAuthorize("hasAnyRole('TECNICO', 'ADMIN')")
    public List<UsuarioResumo> equipe() {
        return service.listarEquipe();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public UsuarioResponse criar(@Valid @RequestBody CriarUsuarioRequest req) {
        return service.criarPeloAdmin(req);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public UsuarioResponse atualizar(@PathVariable Long id, @Valid @RequestBody AtualizarUsuarioRequest req) {
        return service.atualizar(id, req);
    }

    @PutMapping("/{id}/senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void redefinirSenha(@PathVariable Long id, @Valid @RequestBody RedefinirSenhaRequest req) {
        service.redefinirSenha(id, req.novaSenha());
    }
}
