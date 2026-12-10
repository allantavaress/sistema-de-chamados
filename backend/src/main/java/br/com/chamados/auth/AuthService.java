package br.com.chamados.auth;

import java.time.Duration;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.chamados.auth.dto.AuthDtos.AlterarSenhaRequest;
import br.com.chamados.auth.dto.AuthDtos.LoginRequest;
import br.com.chamados.auth.dto.AuthDtos.RegistroRequest;
import br.com.chamados.auth.dto.AuthDtos.TokenResponse;
import br.com.chamados.comum.cpf.CpfUtils;
import br.com.chamados.comum.erro.Erros;
import br.com.chamados.usuario.Perfil;
import br.com.chamados.usuario.Usuario;
import br.com.chamados.usuario.UsuarioRepository;
import br.com.chamados.usuario.UsuarioService;
import br.com.chamados.usuario.dto.UsuarioDtos.UsuarioResponse;

@Service
public class AuthService {

    private final UsuarioRepository repository;
    private final UsuarioService usuarioService;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final LoginAttemptService tentativas;
    private final UsuarioAtual usuarioAtual;
    /** Hash usado quando o CPF não existe, para que a resposta demore o mesmo tempo (evita descobrir CPFs). */
    private final String hashFalso;

    public AuthService(UsuarioRepository repository, UsuarioService usuarioService, PasswordEncoder passwordEncoder,
            TokenService tokenService, LoginAttemptService tentativas, UsuarioAtual usuarioAtual) {
        this.repository = repository;
        this.usuarioService = usuarioService;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.tentativas = tentativas;
        this.usuarioAtual = usuarioAtual;
        this.hashFalso = passwordEncoder.encode("senha-inexistente-para-timing");
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest req) {
        String cpf = CpfUtils.normalizar(req.cpf());
        Duration bloqueio = tentativas.tempoRestanteDeBloqueio(cpf);
        if (!bloqueio.isZero()) {
            long minutos = Math.max(1, bloqueio.toMinutes() + (bloqueio.toSecondsPart() > 0 ? 1 : 0));
            throw new Erros.MuitasTentativas(
                    "Muitas tentativas de login. Tente novamente em " + minutos + " minuto(s).");
        }

        Optional<Usuario> encontrado = repository.findByCpf(cpf);
        String hash = encontrado.map(Usuario::getSenhaHash).orElse(hashFalso);
        boolean senhaConfere = passwordEncoder.matches(req.senha(), hash);

        if (encontrado.isEmpty() || !senhaConfere) {
            tentativas.registrarFalha(cpf);
            throw new Erros.NaoAutenticado("CPF ou senha incorretos.");
        }
        Usuario usuario = encontrado.get();
        if (!usuario.isAtivo()) {
            throw new Erros.AcessoNegado("Sua conta está desativada. Procure o administrador do sistema.");
        }
        tentativas.registrarSucesso(cpf);
        return emitirToken(usuario);
    }

    /** Cadastro público: sempre cria um CLIENTE. Técnicos e admins são criados pelo administrador. */
    @Transactional
    public TokenResponse registrar(RegistroRequest req) {
        Usuario usuario = usuarioService.criar(req.nome(), req.cpf(), req.senha(), Perfil.CLIENTE);
        return emitirToken(usuario);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse eu() {
        return UsuarioResponse.de(usuarioAtual.obter());
    }

    @Transactional
    public void alterarSenha(AlterarSenhaRequest req) {
        Usuario usuario = usuarioAtual.obter();
        if (!passwordEncoder.matches(req.senhaAtual(), usuario.getSenhaHash())) {
            throw new Erros.RegraNegocio("A senha atual está incorreta.");
        }
        usuario.setSenhaHash(passwordEncoder.encode(req.novaSenha()));
    }

    private TokenResponse emitirToken(Usuario usuario) {
        TokenService.TokenGerado token = tokenService.gerar(usuario);
        return new TokenResponse(token.token(), token.expiraEm(), UsuarioResponse.de(usuario));
    }
}
