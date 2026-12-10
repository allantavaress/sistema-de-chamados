package br.com.chamados.chamado;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.chamados.auth.UsuarioAtual;
import br.com.chamados.chamado.dominio.Chamado;
import br.com.chamados.chamado.dominio.Comentario;
import br.com.chamados.chamado.dominio.FluxoStatus;
import br.com.chamados.chamado.dominio.HistoricoChamado;
import br.com.chamados.chamado.dominio.Prioridade;
import br.com.chamados.chamado.dominio.Status;
import br.com.chamados.chamado.dominio.TipoEvento;
import br.com.chamados.chamado.dto.ChamadoDtos.Acoes;
import br.com.chamados.chamado.dto.ChamadoDtos.ChamadoDetalhe;
import br.com.chamados.chamado.dto.ChamadoDtos.ChamadoResumo;
import br.com.chamados.chamado.dto.ChamadoDtos.ComentarioRequest;
import br.com.chamados.chamado.dto.ChamadoDtos.ComentarioResponse;
import br.com.chamados.chamado.dto.ChamadoDtos.EventoResponse;
import br.com.chamados.chamado.dto.ChamadoDtos.NovoChamadoRequest;
import br.com.chamados.chamado.dto.ChamadoDtos.TransicaoRequest;
import br.com.chamados.comum.PageResponse;
import br.com.chamados.comum.erro.Erros;
import br.com.chamados.usuario.Usuario;
import br.com.chamados.usuario.UsuarioRepository;

@Service
public class ChamadoService {

    private final ChamadoRepository chamados;
    private final ComentarioRepository comentarios;
    private final HistoricoRepository historico;
    private final UsuarioRepository usuarios;
    private final UsuarioAtual usuarioAtual;

    public ChamadoService(ChamadoRepository chamados, ComentarioRepository comentarios, HistoricoRepository historico,
            UsuarioRepository usuarios, UsuarioAtual usuarioAtual) {
        this.chamados = chamados;
        this.comentarios = comentarios;
        this.historico = historico;
        this.usuarios = usuarios;
        this.usuarioAtual = usuarioAtual;
    }

    @Transactional(readOnly = true)
    public PageResponse<ChamadoResumo> listar(FiltroChamados filtro, Pageable pageable) {
        Usuario usuario = usuarioAtual.obter();
        return PageResponse.de(chamados.findAll(filtro.paraUsuario(usuario), pageable), ChamadoResumo::de);
    }

    @Transactional(readOnly = true)
    public ChamadoDetalhe detalhar(Long id) {
        Usuario usuario = usuarioAtual.obter();
        return montarDetalhe(buscarVisivel(id, usuario), usuario);
    }

    @Transactional
    public ChamadoDetalhe abrir(NovoChamadoRequest req) {
        Usuario usuario = usuarioAtual.obter();
        Chamado chamado = chamados.save(new Chamado(req.titulo().trim(), req.descricao().trim(), req.prioridade(),
                req.categoria(), usuario, Instant.now()));
        registrar(chamado, usuario, TipoEvento.CRIADO, null, Status.ABERTO.name());
        return montarDetalhe(chamado, usuario);
    }

    @Transactional
    public ChamadoDetalhe transicionar(Long id, TransicaoRequest req) {
        Usuario usuario = usuarioAtual.obter();
        Chamado chamado = buscarVisivel(id, usuario);
        Status destino = req.status();
        String comentario = req.comentario() == null ? "" : req.comentario().trim();

        Set<Status> permitidas = FluxoStatus.permitidas(chamado, usuario);
        if (!permitidas.contains(destino)) {
            throw new Erros.RegraNegocio("Não é possível mudar o chamado de \"" + chamado.getStatus().getRotulo()
                    + "\" para \"" + destino.getRotulo() + "\".");
        }
        if (destino == Status.RESOLVIDO && comentario.isEmpty()) {
            throw new Erros.RegraNegocio("Descreva a solução aplicada antes de marcar o chamado como resolvido.");
        }

        // Quem da equipe mexe no chamado sem técnico passa a ser o responsável
        if (usuario.isEquipe() && chamado.getTecnico() == null && destino != Status.CANCELADO) {
            atribuir(chamado, usuario, usuario);
        }

        Status anterior = chamado.getStatus();
        chamado.alterarStatus(destino);
        registrar(chamado, usuario, TipoEvento.STATUS_ALTERADO, anterior.name(), destino.name());

        if (!comentario.isEmpty()) {
            comentarios.save(new Comentario(chamado, usuario, comentario, false));
        }
        return montarDetalhe(chamado, usuario);
    }

    @Transactional
    public ChamadoDetalhe assumir(Long id) {
        Usuario usuario = usuarioAtual.obter();
        exigirEquipe(usuario);
        Chamado chamado = buscarVisivel(id, usuario);
        if (!chamado.getStatus().isAtivo()) {
            throw new Erros.RegraNegocio("Só é possível assumir chamados em aberto.");
        }
        if (chamado.getTecnico() != null && chamado.getTecnico().getId().equals(usuario.getId())) {
            throw new Erros.RegraNegocio("Você já é o responsável por este chamado.");
        }
        atribuir(chamado, usuario, usuario);
        if (chamado.getStatus() == Status.ABERTO) {
            chamado.alterarStatus(Status.EM_ANDAMENTO);
            registrar(chamado, usuario, TipoEvento.STATUS_ALTERADO, Status.ABERTO.name(), Status.EM_ANDAMENTO.name());
        }
        return montarDetalhe(chamado, usuario);
    }

    @Transactional
    public ChamadoDetalhe atribuir(Long id, Long tecnicoId) {
        Usuario usuario = usuarioAtual.obter();
        exigirEquipe(usuario);
        Chamado chamado = buscarVisivel(id, usuario);
        if (!chamado.getStatus().isAtivo()) {
            throw new Erros.RegraNegocio("Só é possível atribuir chamados em aberto.");
        }
        Usuario tecnico = usuarios.findById(tecnicoId)
                .filter(u -> u.isEquipe() && u.isAtivo())
                .orElseThrow(() -> new Erros.RegraNegocio("Escolha um técnico ativo da equipe de suporte."));
        if (chamado.getTecnico() != null && chamado.getTecnico().getId().equals(tecnico.getId())) {
            return montarDetalhe(chamado, usuario);
        }
        atribuir(chamado, tecnico, usuario);
        return montarDetalhe(chamado, usuario);
    }

    @Transactional
    public ChamadoDetalhe alterarPrioridade(Long id, Prioridade prioridade) {
        Usuario usuario = usuarioAtual.obter();
        exigirEquipe(usuario);
        Chamado chamado = buscarVisivel(id, usuario);
        if (!chamado.getStatus().isAtivo()) {
            throw new Erros.RegraNegocio("Só é possível alterar a prioridade de chamados em aberto.");
        }
        if (chamado.getPrioridade() != prioridade) {
            Prioridade anterior = chamado.getPrioridade();
            chamado.alterarPrioridade(prioridade);
            registrar(chamado, usuario, TipoEvento.PRIORIDADE_ALTERADA, anterior.name(), prioridade.name());
        }
        return montarDetalhe(chamado, usuario);
    }

    @Transactional
    public ChamadoDetalhe comentar(Long id, ComentarioRequest req) {
        Usuario usuario = usuarioAtual.obter();
        Chamado chamado = buscarVisivel(id, usuario);
        if (chamado.getStatus().isEncerrado()) {
            throw new Erros.RegraNegocio("Este chamado está encerrado e não aceita novos comentários.");
        }
        boolean interno = req.marcadoComoInterno();
        if (interno && !usuario.isEquipe()) {
            throw new Erros.AcessoNegado("Apenas a equipe de suporte pode criar notas internas.");
        }
        comentarios.save(new Comentario(chamado, usuario, req.texto().trim(), interno));
        chamado.registrarAtividade();

        // Resposta do solicitante devolve o chamado para a fila da equipe
        boolean ehSolicitante = chamado.getCliente().getId().equals(usuario.getId());
        if (ehSolicitante && !interno && chamado.getStatus() == Status.AGUARDANDO_CLIENTE) {
            chamado.alterarStatus(Status.EM_ANDAMENTO);
            registrar(chamado, usuario, TipoEvento.STATUS_ALTERADO, Status.AGUARDANDO_CLIENTE.name(),
                    Status.EM_ANDAMENTO.name());
        }
        return montarDetalhe(chamado, usuario);
    }

    // ---------- Auxiliares ----------

    /** Cliente que tenta abrir chamado de outra pessoa recebe 404, para não revelar que o ID existe. */
    private Chamado buscarVisivel(Long id, Usuario usuario) {
        Chamado chamado = chamados.findComPessoasById(id)
                .orElseThrow(() -> new Erros.NaoEncontrado("Chamado #" + id + " não encontrado."));
        if (!usuario.isEquipe() && !chamado.getCliente().getId().equals(usuario.getId())) {
            throw new Erros.NaoEncontrado("Chamado #" + id + " não encontrado.");
        }
        return chamado;
    }

    private void exigirEquipe(Usuario usuario) {
        if (!usuario.isEquipe()) {
            throw new Erros.AcessoNegado("Apenas a equipe de suporte pode realizar esta operação.");
        }
    }

    private void atribuir(Chamado chamado, Usuario tecnico, Usuario autor) {
        String anterior = chamado.getTecnico() == null ? null : chamado.getTecnico().getNome();
        chamado.atribuirA(tecnico);
        registrar(chamado, autor, TipoEvento.ATRIBUIDO, anterior, tecnico.getNome());
    }

    private void registrar(Chamado chamado, Usuario autor, TipoEvento tipo, String anterior, String novo) {
        historico.save(new HistoricoChamado(chamado, autor, tipo, anterior, novo));
    }

    private ChamadoDetalhe montarDetalhe(Chamado chamado, Usuario usuario) {
        List<ComentarioResponse> listaComentarios = (usuario.isEquipe()
                ? comentarios.findByChamadoIdOrderByCriadoEmAscIdAsc(chamado.getId())
                : comentarios.findByChamadoIdAndInternoFalseOrderByCriadoEmAscIdAsc(chamado.getId()))
                .stream().map(ComentarioResponse::de).toList();
        List<EventoResponse> eventos = historico.findByChamadoIdOrderByCriadoEmAscIdAsc(chamado.getId())
                .stream().map(EventoResponse::de).toList();
        return ChamadoDetalhe.de(chamado, listaComentarios, eventos, acoesPara(chamado, usuario));
    }

    private Acoes acoesPara(Chamado chamado, Usuario usuario) {
        boolean equipe = usuario.isEquipe();
        boolean ativo = chamado.getStatus().isAtivo();
        boolean ehResponsavel = chamado.getTecnico() != null && chamado.getTecnico().getId().equals(usuario.getId());
        boolean podeComentar = !chamado.getStatus().isEncerrado();
        return new Acoes(
                FluxoStatus.permitidas(chamado, usuario),
                equipe && ativo && !ehResponsavel,
                equipe && ativo,
                equipe && ativo,
                podeComentar,
                equipe && podeComentar);
    }
}
