import { ChevronLeft, ChevronRight, CircleAlert, Clock, LoaderCircle, X } from 'lucide-react'
import { useEffect, useId, useRef, type ReactNode } from 'react'
import type { Prioridade, Status } from '../api/types'
import { PRIORIDADE_LABEL, STATUS_LABEL, iniciais, textoPrazo } from '../lib/format'

export function StatusBadge({ status }: { status: Status }) {
  return <span className={`badge status-${status}`}>{STATUS_LABEL[status]}</span>
}

export function PrioridadeBadge({ prioridade }: { prioridade: Prioridade }) {
  return (
    <span className={`prioridade prioridade-${prioridade}`}>
      <span className="prioridade-barras" aria-hidden="true">
        <i />
        <i />
        <i />
        <i />
      </span>
      {PRIORIDADE_LABEL[prioridade]}
    </span>
  )
}

export function Prazo({ prazo, atrasado, ativo }: { prazo: string; atrasado: boolean; ativo: boolean }) {
  if (!ativo) return <span className="texto-suave">—</span>
  return (
    <span className={atrasado ? 'prazo prazo-atrasado' : 'prazo'}>
      {atrasado ? <CircleAlert size={14} /> : <Clock size={14} />}
      {textoPrazo(prazo, atrasado)}
    </span>
  )
}

export function Avatar({ nome, tamanho = 28 }: { nome: string; tamanho?: number }) {
  return (
    <span className="avatar" style={{ width: tamanho, height: tamanho, fontSize: tamanho * 0.4 }} aria-hidden="true">
      {iniciais(nome)}
    </span>
  )
}

export function Spinner({ texto = 'Carregando…' }: { texto?: string }) {
  return (
    <div className="carregando" role="status">
      <LoaderCircle className="girando" size={20} />
      <span>{texto}</span>
    </div>
  )
}

export function EstadoVazio({ icone, titulo, children }: { icone: ReactNode; titulo: string; children?: ReactNode }) {
  return (
    <div className="estado-vazio">
      <div className="estado-vazio-icone">{icone}</div>
      <h3>{titulo}</h3>
      {children && <div className="texto-suave">{children}</div>}
    </div>
  )
}

export function Alerta({ children }: { children: ReactNode }) {
  return (
    <div className="alerta" role="alert">
      <CircleAlert size={18} />
      <div>{children}</div>
    </div>
  )
}

interface CampoProps {
  label: string
  erro?: string
  dica?: string
  children: (props: { id: string; 'aria-invalid': boolean; 'aria-describedby'?: string }) => ReactNode
}

/** Label + input + mensagem de erro, com acessibilidade ligada automaticamente. */
export function Campo({ label, erro, dica, children }: CampoProps) {
  const id = useId()
  const descId = `${id}-desc`
  return (
    <div className={erro ? 'campo campo-erro' : 'campo'}>
      <label htmlFor={id}>{label}</label>
      {children({ id, 'aria-invalid': !!erro, 'aria-describedby': erro || dica ? descId : undefined })}
      {(erro || dica) && (
        <small id={descId} className={erro ? 'campo-msg-erro' : 'campo-dica'}>
          {erro ?? dica}
        </small>
      )}
    </div>
  )
}

export function Paginacao({
  pagina,
  totalPaginas,
  totalItens,
  onChange,
}: {
  pagina: number
  totalPaginas: number
  totalItens: number
  onChange: (p: number) => void
}) {
  if (totalPaginas <= 1) {
    return <div className="paginacao texto-suave">{totalItens} resultado(s)</div>
  }
  return (
    <div className="paginacao">
      <span className="texto-suave">
        Página {pagina + 1} de {totalPaginas} · {totalItens} resultado(s)
      </span>
      <div className="paginacao-botoes">
        <button className="btn btn-secundario btn-sm" disabled={pagina === 0} onClick={() => onChange(pagina - 1)}>
          <ChevronLeft size={16} /> Anterior
        </button>
        <button
          className="btn btn-secundario btn-sm"
          disabled={pagina + 1 >= totalPaginas}
          onClick={() => onChange(pagina + 1)}
        >
          Próxima <ChevronRight size={16} />
        </button>
      </div>
    </div>
  )
}

export function Modal({
  titulo,
  aberto,
  onFechar,
  children,
}: {
  titulo: string
  aberto: boolean
  onFechar: () => void
  children: ReactNode
}) {
  const ref = useRef<HTMLDialogElement>(null)

  useEffect(() => {
    const dialog = ref.current
    if (!dialog) return
    if (aberto && !dialog.open) dialog.showModal()
    if (!aberto && dialog.open) dialog.close()
  }, [aberto])

  return (
    <dialog
      ref={ref}
      className="modal"
      onClose={onFechar}
      onClick={(e) => {
        if (e.target === ref.current) onFechar()
      }}
    >
      {aberto && (
        <div className="modal-conteudo">
          <div className="modal-cabecalho">
            <h2>{titulo}</h2>
            <button className="icon-btn" onClick={onFechar} aria-label="Fechar">
              <X size={18} />
            </button>
          </div>
          {children}
        </div>
      )}
    </dialog>
  )
}
