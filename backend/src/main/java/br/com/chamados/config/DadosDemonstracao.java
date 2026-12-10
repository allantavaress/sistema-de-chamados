package br.com.chamados.config;

import java.time.Duration;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.com.chamados.chamado.ChamadoRepository;
import br.com.chamados.chamado.ComentarioRepository;
import br.com.chamados.chamado.HistoricoRepository;
import br.com.chamados.chamado.dominio.Categoria;
import br.com.chamados.chamado.dominio.Chamado;
import br.com.chamados.chamado.dominio.Comentario;
import br.com.chamados.chamado.dominio.HistoricoChamado;
import br.com.chamados.chamado.dominio.Prioridade;
import br.com.chamados.chamado.dominio.Status;
import br.com.chamados.chamado.dominio.TipoEvento;
import br.com.chamados.usuario.Perfil;
import br.com.chamados.usuario.Usuario;
import br.com.chamados.usuario.UsuarioRepository;
import br.com.chamados.usuario.UsuarioService;

/**
 * Popula o banco vazio com usuários e chamados de exemplo. Só roda com o perfil "demo".
 * Todos os usuários de demonstração usam a senha Demo@1234.
 */
@Component
@Profile("demo")
@Order(1)
public class DadosDemonstracao implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DadosDemonstracao.class);
    private static final String SENHA = "Demo@1234";

    private final UsuarioRepository usuarios;
    private final UsuarioService usuarioService;
    private final ChamadoRepository chamados;
    private final ComentarioRepository comentarios;
    private final HistoricoRepository historico;

    public DadosDemonstracao(UsuarioRepository usuarios, UsuarioService usuarioService, ChamadoRepository chamados,
            ComentarioRepository comentarios, HistoricoRepository historico) {
        this.usuarios = usuarios;
        this.usuarioService = usuarioService;
        this.chamados = chamados;
        this.comentarios = comentarios;
        this.historico = historico;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (usuarios.count() > 0) {
            return;
        }
        Usuario admin = usuarioService.criar("Ana Administradora", "52998224725", SENHA, Perfil.ADMIN);
        Usuario bruno = usuarioService.criar("Bruno Técnico", "11144477735", SENHA, Perfil.TECNICO);
        Usuario carla = usuarioService.criar("Carla Suporte", "93541134780", SENHA, Perfil.TECNICO);
        Usuario daniel = usuarioService.criar("Daniel Souza", "12345678909", SENHA, Perfil.CLIENTE);
        Usuario elisa = usuarioService.criar("Elisa Financeiro", "98765432100", SENHA, Perfil.CLIENTE);

        Instant agora = Instant.now();

        criar("Computador não liga após queda de energia",
                "Desde a queda de energia de hoje cedo o computador da recepção não liga. A luz da fonte fica "
                        + "piscando e nada acontece ao apertar o botão.",
                Prioridade.ALTA, Categoria.HARDWARE, daniel, agora.minus(Duration.ofHours(10)), null, Status.ABERTO);

        Chamado vpn = criar("Sem acesso à VPN em home office",
                "Ao conectar na VPN aparece o erro 'autenticação falhou'. Já reiniciei o notebook e troquei de rede.",
                Prioridade.MEDIA, Categoria.REDE, elisa, agora.minus(Duration.ofHours(5)), bruno,
                Status.EM_ANDAMENTO);
        comentarios.save(new Comentario(vpn, bruno,
                "Olá Elisa, verifiquei que sua senha de rede expirou ontem. Vou te enviar o link para redefinir.",
                false));
        comentarios.save(new Comentario(vpn, bruno, "Conta bloqueada no AD por excesso de tentativas.", true));

        Chamado impressora = criar("Impressora do financeiro imprimindo manchada",
                "Todas as páginas saem com uma faixa preta no lado esquerdo.",
                Prioridade.BAIXA, Categoria.IMPRESSORA, elisa, agora.minus(Duration.ofDays(2)), carla,
                Status.AGUARDANDO_CLIENTE);
        comentarios.save(new Comentario(impressora, carla,
                "Pode me dizer o modelo da impressora e se o toner foi trocado recentemente?", false));

        Chamado email = criar("Não recebo e-mails externos",
                "Desde segunda não chegam e-mails de fornecedores. Internos chegam normalmente.",
                Prioridade.CRITICA, Categoria.EMAIL, daniel, agora.minus(Duration.ofDays(1)), carla,
                Status.RESOLVIDO);
        comentarios.save(new Comentario(email, carla,
                "A regra antispam estava bloqueando o domínio dos fornecedores. Ajustei e liberei a fila.", false));

        criar("Instalar Power BI Desktop",
                "Preciso do Power BI Desktop instalado para os relatórios do mês.",
                Prioridade.BAIXA, Categoria.SOFTWARE, daniel, agora.minus(Duration.ofDays(6)), bruno, Status.FECHADO);

        criar("Liberar acesso à pasta Compras",
                "Fui transferida para o setor de compras e preciso de acesso à pasta compartilhada.",
                Prioridade.MEDIA, Categoria.ACESSO, elisa, agora.minus(Duration.ofHours(30)), null, Status.ABERTO);

        log.info("Dados de demonstração criados. Logins (senha {}): admin {}, técnico {}, cliente {}.",
                SENHA, admin.getCpf(), bruno.getCpf(), daniel.getCpf());
    }

    private Chamado criar(String titulo, String descricao, Prioridade prioridade, Categoria categoria,
            Usuario cliente, Instant criadoEm, Usuario tecnico, Status status) {
        Chamado c = chamados.save(new Chamado(titulo, descricao, prioridade, categoria, cliente, criadoEm));
        historico.save(new HistoricoChamado(c, cliente, TipoEvento.CRIADO, null, Status.ABERTO.name()));
        if (tecnico != null) {
            c.atribuirA(tecnico);
            historico.save(new HistoricoChamado(c, tecnico, TipoEvento.ATRIBUIDO, null, tecnico.getNome()));
        }
        if (status != Status.ABERTO) {
            Status anterior = Status.ABERTO;
            for (Status passo : caminhoAte(status)) {
                c.alterarStatus(passo);
                historico.save(new HistoricoChamado(c, tecnico, TipoEvento.STATUS_ALTERADO, anterior.name(),
                        passo.name()));
                anterior = passo;
            }
        }
        return c;
    }

    private static Status[] caminhoAte(Status destino) {
        return switch (destino) {
            case EM_ANDAMENTO -> new Status[] {Status.EM_ANDAMENTO};
            case AGUARDANDO_CLIENTE -> new Status[] {Status.EM_ANDAMENTO, Status.AGUARDANDO_CLIENTE};
            case RESOLVIDO -> new Status[] {Status.EM_ANDAMENTO, Status.RESOLVIDO};
            case FECHADO -> new Status[] {Status.EM_ANDAMENTO, Status.RESOLVIDO, Status.FECHADO};
            default -> new Status[] {destino};
        };
    }
}
