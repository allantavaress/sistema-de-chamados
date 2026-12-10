package br.com.chamados.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import br.com.chamados.comum.cpf.CpfUtils;
import br.com.chamados.usuario.Perfil;
import br.com.chamados.usuario.UsuarioRepository;
import br.com.chamados.usuario.UsuarioService;
import br.com.chamados.usuario.dto.UsuarioDtos;

/**
 * Cria o primeiro administrador a partir de ADMIN_CPF / ADMIN_SENHA, apenas se ainda não houver nenhum.
 * Depois disso o próprio admin cadastra técnicos pela tela de Usuários.
 */
@Component
@Order(2)
public class AdminInicial implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInicial.class);

    private final UsuarioRepository repository;
    private final UsuarioService usuarioService;
    private final AppProperties.Admin config;

    public AdminInicial(UsuarioRepository repository, UsuarioService usuarioService, AppProperties props) {
        this.repository = repository;
        this.usuarioService = usuarioService;
        this.config = props.admin();
    }

    @Override
    public void run(ApplicationArguments args) {
        if (repository.existsByPerfil(Perfil.ADMIN)) {
            return;
        }
        if (isBlank(config.cpf()) || isBlank(config.senha())) {
            log.warn("Nenhum administrador cadastrado. Defina ADMIN_CPF e ADMIN_SENHA para criar o primeiro.");
            return;
        }
        if (!CpfUtils.isValido(config.cpf())) {
            throw new IllegalStateException("ADMIN_CPF não é um CPF válido.");
        }
        if (!config.senha().matches(UsuarioDtos.SENHA_REGEX)) {
            throw new IllegalStateException("ADMIN_SENHA: " + UsuarioDtos.SENHA_MENSAGEM + ".");
        }
        usuarioService.criar(config.nome(), config.cpf(), config.senha(), Perfil.ADMIN);
        log.info("Administrador inicial criado (CPF {}).", CpfUtils.mascarar(config.cpf()));
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
