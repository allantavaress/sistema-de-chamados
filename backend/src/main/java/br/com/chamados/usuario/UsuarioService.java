package br.com.chamados.usuario;

import java.util.EnumSet;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.chamados.auth.UsuarioAtual;
import br.com.chamados.comum.PageResponse;
import br.com.chamados.comum.cpf.CpfUtils;
import br.com.chamados.comum.erro.Erros;
import br.com.chamados.usuario.dto.UsuarioDtos.AtualizarUsuarioRequest;
import br.com.chamados.usuario.dto.UsuarioDtos.CriarUsuarioRequest;
import br.com.chamados.usuario.dto.UsuarioDtos.UsuarioResponse;
import br.com.chamados.usuario.dto.UsuarioDtos.UsuarioResumo;

@Service
public class UsuarioService {

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioAtual usuarioAtual;

    public UsuarioService(UsuarioRepository repository, PasswordEncoder passwordEncoder, UsuarioAtual usuarioAtual) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.usuarioAtual = usuarioAtual;
    }

    /** Cria um usuário. Usado pelo cadastro público (sempre CLIENTE) e pelo administrador. */
    @Transactional
    public Usuario criar(String nome, String cpf, String senha, Perfil perfil) {
        String cpfNormalizado = CpfUtils.normalizar(cpf);
        if (repository.existsByCpf(cpfNormalizado)) {
            throw new Erros.Conflito("Já existe uma conta cadastrada com este CPF.");
        }
        Usuario usuario = new Usuario(nome.trim(), cpfNormalizado, passwordEncoder.encode(senha), perfil);
        return repository.save(usuario);
    }

    @Transactional
    public UsuarioResponse criarPeloAdmin(CriarUsuarioRequest req) {
        return UsuarioResponse.de(criar(req.nome(), req.cpf(), req.senha(), req.perfil()));
    }

    @Transactional(readOnly = true)
    public PageResponse<UsuarioResponse> listar(String busca, Pageable pageable) {
        String termo = busca == null ? "" : busca.trim();
        return PageResponse.de(repository.buscar(termo, pageable), UsuarioResponse::de);
    }

    /** Técnicos e administradores ativos — usado para atribuir chamados. */
    @Transactional(readOnly = true)
    public List<UsuarioResumo> listarEquipe() {
        return repository.findByPerfilInAndAtivoTrueOrderByNome(EnumSet.of(Perfil.TECNICO, Perfil.ADMIN))
                .stream().map(UsuarioResumo::de).toList();
    }

    @Transactional
    public UsuarioResponse atualizar(Long id, AtualizarUsuarioRequest req) {
        Usuario admin = usuarioAtual.obter();
        Usuario usuario = buscar(id);
        boolean ehVoceMesmo = usuario.getId().equals(admin.getId());

        if (req.nome() != null) {
            usuario.setNome(req.nome().trim());
        }
        if (req.perfil() != null && req.perfil() != usuario.getPerfil()) {
            if (ehVoceMesmo) {
                throw new Erros.RegraNegocio("Você não pode alterar o seu próprio perfil.");
            }
            garantirOutroAdminAtivo(usuario);
            usuario.setPerfil(req.perfil());
        }
        if (req.ativo() != null && req.ativo() != usuario.isAtivo()) {
            if (ehVoceMesmo) {
                throw new Erros.RegraNegocio("Você não pode desativar a sua própria conta.");
            }
            if (!req.ativo()) {
                garantirOutroAdminAtivo(usuario);
            }
            usuario.setAtivo(req.ativo());
        }
        return UsuarioResponse.de(usuario);
    }

    @Transactional
    public void redefinirSenha(Long id, String novaSenha) {
        buscar(id).setSenhaHash(passwordEncoder.encode(novaSenha));
    }

    private void garantirOutroAdminAtivo(Usuario alvo) {
        if (alvo.getPerfil() == Perfil.ADMIN && alvo.isAtivo()
                && repository.countByPerfilAndAtivoTrue(Perfil.ADMIN) <= 1) {
            throw new Erros.RegraNegocio("O sistema precisa de pelo menos um administrador ativo.");
        }
    }

    private Usuario buscar(Long id) {
        return repository.findById(id).orElseThrow(() -> new Erros.NaoEncontrado("Usuário não encontrado."));
    }
}
