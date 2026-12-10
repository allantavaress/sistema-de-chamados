import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  ArrowLeft,
  CircleCheck,
  CircleDot,
  CircleX,
  Hand,
  Lock,
  MessageCircleQuestion,
  Play,
  RotateCcw,
  Send,
  type LucideIcon,
} from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { Link, useParams } from 'react-router'
import { mensagemDeErro } from '../api/client'
import { chamadosApi, usuariosApi } from '../api/endpoints'
import type { ChamadoDetalhe, Comentario, Evento, Prioridade, Status } from '../api/types'
import { useAuth } from '../auth/AuthContext'
import { useToast } from '../components/Toast'
import { Alerta, Avatar, Modal, Prazo, PrioridadeBadge, Spinner, StatusBadge } from '../components/ui'
import {
  CATEGORIA_LABEL,
  PRIORIDADE_LABEL,
  PRIORIDADE_ORDEM,
  STATUS_LABEL,
  dataHora,
  relativo,
} from '../lib/format'

interface ConfigTransicao {
  texto: string
  icone: LucideIcon
  variante: 'primario' | 'secundario' | 'perigo'
  comentarioObrigatorio?: boolean
  placeholder: string
  sucesso: string
}

function configTransicao(atual: Status, destino: Status): ConfigTransicao {
  switch (destino) {
    case 'EM_ANDAMENTO':
      if (atual === 'RESOLVIDO')
        return {
          texto: 'Reabrir chamado',
          icone: RotateCcw,
          variante: 'secundario',
          placeholder: 'Explique o que ainda não está funcionando (opcional).',
          sucesso: 'Chamado reaberto.',
        }
      return {
        texto: atual === 'AGUARDANDO_CLIENTE' ? 'Retomar atendimento' : 'Iniciar atendimento',
        icone: Play,
        variante: 'primario',
        placeholder: 'Mensagem para o solicitante (opcional).',
        sucesso: 'Atendimento em andamento.',
      }
    case 'AGUARDANDO_CLIENTE':
      return {
        texto: 'Pedir informação',
        icone: MessageCircleQuestion,
        variante: 'secundario',
        placeholder: 'O que você precisa que o solicitante responda?',
        sucesso: 'Chamado aguardando resposta do solicitante.',
      }
    case 'RESOLVIDO':
      return {
        texto: 'Marcar como resolvido',
        icone: CircleCheck,
        variante: 'primario',
        comentarioObrigatorio: true,
        placeholder: 'Descreva a solução aplicada. O solicitante vai ver esta mensagem.',
        sucesso: 'Chamado resolvido.',
      }
    case 'FECHADO':
      return {
        texto: 'Confirmar solução',
        icone: CircleCheck,
        variante: 'primario',
        placeholder: 'Deixe um agradecimento ou observação (opcional).',
        sucesso: 'Obrigado! Chamado encerrado.',
      }
    case 'CANCELADO':
      return {
        texto: 'Cancelar chamado',
        icone: CircleX,
        variante: 'perigo',
        placeholder: 'Motivo do cancelamento (opcional).',
        sucesso: 'Chamado cancelado.',
      }
    default:
      return { texto: STATUS_LABEL[destino], icone: CircleDot, variante: 'secundario', placeholder: '', sucesso: 'Status alterado.' }
  }
}

const ORDEM_BOTOES: Status[] = ['FECHADO', 'EM_ANDAMENTO', 'RESOLVIDO', 'AGUARDANDO_CLIENTE', 'CANCELADO']

export function ChamadoPage() {
  const id = Number(useParams().id)
  const { usuario } = useAuth()
  const toast = useToast()
  const queryClient = useQueryClient()

  const { data: chamado, isPending, error } = useQuery({
    queryKey: ['chamado', id],
    queryFn: () => chamadosApi.detalhar(id),
    enabled: Number.isFinite(id),
  })

  const { data: equipe } = useQuery({
    queryKey: ['equipe'],
    queryFn: usuariosApi.equipe,
    enabled: !!chamado?.acoes.atribuir,
    staleTime: 5 * 60_000,
  })

  const [transicao, setTransicao] = useState<Status | null>(null)
  const [comentarioTransicao, setComentarioTransicao] = useState('')
  const [texto, setTexto] = useState('')
  const [interno, setInterno] = useState(false)

  /** Toda ação devolve o chamado atualizado: colocamos direto no cache e atualizamos listas/painel. */
  function aoAtualizar(atualizado: ChamadoDetalhe, mensagem?: string) {
    queryClient.setQueryData(['chamado', id], atualizado)
    queryClient.invalidateQueries({ queryKey: ['chamados'] })
    queryClient.invalidateQueries({ queryKey: ['dashboard'] })
    if (mensagem) toast.sucesso(mensagem)
  }
  const aoFalhar = (err: unknown) => toast.erro(mensagemDeErro(err))

  const mudarStatus = useMutation({
    mutationFn: ({ status, comentario }: { status: Status; comentario: string }) =>
      chamadosApi.transicionar(id, status, comentario || undefined),
    onSuccess: (c, vars) => {
      aoAtualizar(c, configTransicao(chamado!.status, vars.status).sucesso)
      setTransicao(null)
      setComentarioTransicao('')
    },
    onError: aoFalhar,
  })
  const assumir = useMutation({
    mutationFn: () => chamadosApi.assumir(id),
    onSuccess: (c) => aoAtualizar(c, 'Você assumiu este chamado.'),
    onError: aoFalhar,
  })
  const atribuir = useMutation({
    mutationFn: (tecnicoId: number) => chamadosApi.atribuir(id, tecnicoId),
    onSuccess: (c) => aoAtualizar(c, `Chamado atribuído a ${c.tecnico?.nome}.`),
    onError: aoFalhar,
  })
  const prioridade = useMutation({
    mutationFn: (p: Prioridade) => chamadosApi.alterarPrioridade(id, p),
    onSuccess: (c) => aoAtualizar(c, 'Prioridade atualizada e prazo recalculado.'),
    onError: aoFalhar,
  })
  const comentar = useMutation({
    mutationFn: () => chamadosApi.comentar(id, texto.trim(), interno),
    onSuccess: (c) => {
      aoAtualizar(c)
      setTexto('')
      setInterno(false)
    },
    onError: aoFalhar,
  })

  if (isPending) return <div className="pagina"><Spinner /></div>
  if (error || !chamado) {
    return (
      <div className="pagina">
        <Link to="/chamados" className="voltar">
          <ArrowLeft size={16} /> Voltar para chamados
        </Link>
        <Alerta>{error ? mensagemDeErro(error) : 'Chamado não encontrado.'}</Alerta>
      </div>
    )
  }

  const { acoes } = chamado
  const transicoes = ORDEM_BOTOES.filter((s) => acoes.transicoes.includes(s))
  const config = transicao ? configTransicao(chamado.status, transicao) : null
  const ativo = ['ABERTO', 'EM_ANDAMENTO', 'AGUARDANDO_CLIENTE'].includes(chamado.status)
  const ocupado = mudarStatus.isPending || assumir.isPending || atribuir.isPending || prioridade.isPending

  function enviarComentario(e: FormEvent) {
    e.preventDefault()
    if (texto.trim()) comentar.mutate()
  }

  return (
    <div className="pagina">
      <Link to="/chamados" className="voltar">
        <ArrowLeft size={16} /> Voltar para chamados
      </Link>

      <header className="chamado-cabecalho">
        <div className="chamado-cabecalho-tags">
          <span className="chamado-id">#{chamado.id}</span>
          <StatusBadge status={chamado.status} />
          <PrioridadeBadge prioridade={chamado.prioridade} />
        </div>
        <h1>{chamado.titulo}</h1>
        <p className="texto-suave">
          Aberto por <strong>{chamado.cliente.nome}</strong> {relativo(chamado.criadoEm)} ·{' '}
          {CATEGORIA_LABEL[chamado.categoria]}
        </p>
      </header>

      {chamado.status === 'RESOLVIDO' && acoes.transicoes.includes('FECHADO') && (
        <div className="aviso-resolvido">
          <CircleCheck size={20} />
          <div>
            <strong>A equipe marcou este chamado como resolvido.</strong>
            <p>O problema foi resolvido? Confirme para encerrar ou reabra se ainda precisar de ajuda.</p>
          </div>
        </div>
      )}

      <div className="chamado-grade">
        <div className="chamado-principal">
          <section className="cartao">
            <h2 className="cartao-titulo">Descrição</h2>
            <p className="descricao">{chamado.descricao}</p>
          </section>

          <section className="cartao">
            <h2 className="cartao-titulo">Atividade</h2>
            <Linha chamado={chamado} usuarioId={usuario?.id} />

            {acoes.comentar ? (
              <form className={interno ? 'comentar comentar-interno' : 'comentar'} onSubmit={enviarComentario}>
                <textarea
                  rows={3}
                  maxLength={5000}
                  placeholder={
                    interno
                      ? 'Nota interna — visível apenas para a equipe de TI'
                      : chamado.status === 'AGUARDANDO_CLIENTE' && !acoes.comentarInterno
                        ? 'Responda à equipe de TI…'
                        : 'Escreva uma mensagem…'
                  }
                  value={texto}
                  onChange={(e) => setTexto(e.target.value)}
                  aria-label="Comentário"
                />
                <div className="comentar-rodape">
                  {acoes.comentarInterno ? (
                    <label className="checkbox">
                      <input type="checkbox" checked={interno} onChange={(e) => setInterno(e.target.checked)} />
                      <Lock size={14} /> Nota interna
                    </label>
                  ) : (
                    <span />
                  )}
                  <button className="btn btn-primario btn-sm" disabled={!texto.trim() || comentar.isPending}>
                    <Send size={14} /> {comentar.isPending ? 'Enviando…' : 'Enviar'}
                  </button>
                </div>
              </form>
            ) : (
              <p className="texto-suave encerrado">Este chamado foi encerrado e não aceita novas mensagens.</p>
            )}
          </section>
        </div>

        <aside className="chamado-lateral">
          {(transicoes.length > 0 || acoes.assumir) && (
            <section className="cartao">
              <h2 className="cartao-titulo">Ações</h2>
              <div className="acoes">
                {acoes.assumir && (
                  <button className="btn btn-primario btn-bloco" disabled={ocupado} onClick={() => assumir.mutate()}>
                    <Hand size={16} /> {chamado.tecnico ? 'Assumir para mim' : 'Assumir chamado'}
                  </button>
                )}
                {transicoes.map((s) => {
                  const c = configTransicao(chamado.status, s)
                  const Icone = c.icone
                  return (
                    <button
                      key={s}
                      className={`btn btn-${c.variante} btn-bloco`}
                      disabled={ocupado}
                      onClick={() => setTransicao(s)}
                    >
                      <Icone size={16} /> {c.texto}
                    </button>
                  )
                })}
              </div>
            </section>
          )}

          <section className="cartao">
            <h2 className="cartao-titulo">Detalhes</h2>
            <dl className="detalhes">
              <dt>Solicitante</dt>
              <dd className="pessoa">
                <Avatar nome={chamado.cliente.nome} tamanho={22} /> {chamado.cliente.nome}
              </dd>

              <dt>Técnico responsável</dt>
              <dd>
                {acoes.atribuir && equipe ? (
                  <select
                    value={chamado.tecnico?.id ?? ''}
                    disabled={ocupado}
                    onChange={(e) => atribuir.mutate(Number(e.target.value))}
                    aria-label="Técnico responsável"
                  >
                    <option value="" disabled>
                      Não atribuído
                    </option>
                    {equipe.map((u) => (
                      <option key={u.id} value={u.id}>
                        {u.nome}
                      </option>
                    ))}
                  </select>
                ) : chamado.tecnico ? (
                  <span className="pessoa">
                    <Avatar nome={chamado.tecnico.nome} tamanho={22} /> {chamado.tecnico.nome}
                  </span>
                ) : (
                  <span className="texto-suave">Aguardando um técnico</span>
                )}
              </dd>

              <dt>Prioridade</dt>
              <dd>
                {acoes.alterarPrioridade ? (
                  <select
                    value={chamado.prioridade}
                    disabled={ocupado}
                    onChange={(e) => prioridade.mutate(e.target.value as Prioridade)}
                    aria-label="Prioridade"
                  >
                    {PRIORIDADE_ORDEM.map((p) => (
                      <option key={p} value={p}>
                        {PRIORIDADE_LABEL[p]}
                      </option>
                    ))}
                  </select>
                ) : (
                  <PrioridadeBadge prioridade={chamado.prioridade} />
                )}
              </dd>

              <dt>Prazo de solução</dt>
              <dd>
                {ativo ? (
                  <>
                    <Prazo prazo={chamado.prazoResolucao} atrasado={chamado.atrasado} ativo />
                    <small className="texto-suave bloco">{dataHora(chamado.prazoResolucao)}</small>
                  </>
                ) : (
                  <span className="texto-suave">{dataHora(chamado.prazoResolucao)}</span>
                )}
              </dd>

              <dt>Aberto em</dt>
              <dd>{dataHora(chamado.criadoEm)}</dd>

              {chamado.resolvidoEm && (
                <>
                  <dt>Resolvido em</dt>
                  <dd>{dataHora(chamado.resolvidoEm)}</dd>
                </>
              )}
              {chamado.fechadoEm && (
                <>
                  <dt>{chamado.status === 'CANCELADO' ? 'Cancelado em' : 'Fechado em'}</dt>
                  <dd>{dataHora(chamado.fechadoEm)}</dd>
                </>
              )}
            </dl>
          </section>
        </aside>
      </div>

      <Modal titulo={config?.texto ?? ''} aberto={!!transicao} onFechar={() => setTransicao(null)}>
        {config && transicao && (
          <form
            className="form"
            onSubmit={(e) => {
              e.preventDefault()
              mudarStatus.mutate({ status: transicao, comentario: comentarioTransicao.trim() })
            }}
          >
            <p className="texto-suave">
              O chamado passará de <strong>{STATUS_LABEL[chamado.status]}</strong> para{' '}
              <strong>{STATUS_LABEL[transicao]}</strong>.
            </p>
            <textarea
              rows={4}
              maxLength={5000}
              placeholder={config.placeholder}
              value={comentarioTransicao}
              onChange={(e) => setComentarioTransicao(e.target.value)}
              aria-label="Mensagem"
              required={config.comentarioObrigatorio}
              autoFocus
            />
            <div className="form-acoes">
              <button type="button" className="btn btn-secundario" onClick={() => setTransicao(null)}>
                Voltar
              </button>
              <button
                className={`btn btn-${config.variante === 'secundario' ? 'primario' : config.variante}`}
                disabled={mudarStatus.isPending || (config.comentarioObrigatorio && !comentarioTransicao.trim())}
              >
                {mudarStatus.isPending ? 'Salvando…' : config.texto}
              </button>
            </div>
          </form>
        )}
      </Modal>
    </div>
  )
}

// ---------------- Linha do tempo ----------------

type Item = { tipo: 'comentario'; data: Comentario } | { tipo: 'evento'; data: Evento }

function Linha({ chamado, usuarioId }: { chamado: ChamadoDetalhe; usuarioId?: number }) {
  const itens: Item[] = [
    ...chamado.comentarios.map((c) => ({ tipo: 'comentario' as const, data: c })),
    ...chamado.historico.map((h) => ({ tipo: 'evento' as const, data: h })),
  ].sort(
    (a, b) =>
      Date.parse(a.data.criadoEm) - Date.parse(b.data.criadoEm) ||
      (a.tipo === b.tipo ? a.data.id - b.data.id : a.tipo === 'evento' ? -1 : 1),
  )

  return (
    <ol className="linha-tempo">
      {itens.map((item) =>
        item.tipo === 'evento' ? (
          <li key={`e${item.data.id}`} className="evento">
            <span className="evento-ponto" aria-hidden="true" />
            <span>
              {textoEvento(item.data)} <time title={dataHora(item.data.criadoEm)}>{relativo(item.data.criadoEm)}</time>
            </span>
          </li>
        ) : (
          <li
            key={`c${item.data.id}`}
            className={[
              'comentario',
              item.data.interno ? 'comentario-interno' : '',
              item.data.autor.id === usuarioId ? 'comentario-meu' : '',
            ].join(' ')}
          >
            <Avatar nome={item.data.autor.nome} tamanho={32} />
            <div className="comentario-corpo">
              <div className="comentario-cabecalho">
                <strong>{item.data.autor.nome}</strong>
                {item.data.autor.perfil !== 'CLIENTE' && <span className="tag">Equipe de TI</span>}
                {item.data.interno && (
                  <span className="tag tag-interna">
                    <Lock size={11} /> Nota interna
                  </span>
                )}
                <time title={dataHora(item.data.criadoEm)}>{relativo(item.data.criadoEm)}</time>
              </div>
              <p>{item.data.texto}</p>
            </div>
          </li>
        ),
      )}
    </ol>
  )
}

function textoEvento(e: Evento) {
  const autor = <strong>{e.autor?.nome ?? 'Sistema'}</strong>
  switch (e.tipo) {
    case 'CRIADO':
      return <>{autor} abriu o chamado</>
    case 'STATUS_ALTERADO':
      return (
        <>
          {autor} mudou o status de <b>{STATUS_LABEL[e.valorAnterior as Status]}</b> para{' '}
          <b>{STATUS_LABEL[e.valorNovo as Status]}</b>
        </>
      )
    case 'ATRIBUIDO':
      if (e.autor?.nome === e.valorNovo && !e.valorAnterior) return <>{autor} assumiu o chamado</>
      if (e.valorAnterior)
        return (
          <>
            {autor} transferiu de <b>{e.valorAnterior}</b> para <b>{e.valorNovo}</b>
          </>
        )
      return (
        <>
          {autor} atribuiu a <b>{e.valorNovo}</b>
        </>
      )
    case 'PRIORIDADE_ALTERADA':
      return (
        <>
          {autor} mudou a prioridade de <b>{PRIORIDADE_LABEL[e.valorAnterior as Prioridade]}</b> para{' '}
          <b>{PRIORIDADE_LABEL[e.valorNovo as Prioridade]}</b>
        </>
      )
  }
}
