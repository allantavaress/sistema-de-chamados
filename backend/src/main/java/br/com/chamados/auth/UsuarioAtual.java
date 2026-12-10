package br.com.chamados.auth;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import br.com.chamados.comum.erro.Erros;
import br.com.chamados.usuario.Usuario;
import br.com.chamados.usuario.UsuarioRepository;

/**
 * Carrega do banco o usuário dono do token da requisição atual.
 * Consultar o banco garante que uma conta desativada perca o acesso na hora,
 * mesmo que o token dela ainda não tenha expirado.
 */
@Component
public class UsuarioAtual {

    private final UsuarioRepository repository;

    public UsuarioAtual(UsuarioRepository repository) {
        this.repository = repository;
    }

    public Usuario obter() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) {
            throw new Erros.NaoAutenticado("Faça login para continuar.");
        }
        Long id = Long.valueOf(jwt.getSubject());
        return repository.findById(id)
                .filter(Usuario::isAtivo)
                .orElseThrow(() -> new Erros.NaoAutenticado("Sua sessão não é mais válida. Faça login novamente."));
    }
}
