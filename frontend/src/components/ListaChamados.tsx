import { useNavigate } from 'react-router'
import type { ChamadoResumo } from '../api/types'
import { CATEGORIA_LABEL, relativo } from '../lib/format'
import { Avatar, Prazo, PrioridadeBadge, StatusBadge } from './ui'

/** Tabela de chamados em telas largas; vira cartões empilhados no celular (via CSS). */
export function ListaChamados({
  chamados,
  mostrarSolicitante,
}: {
  chamados: ChamadoResumo[]
  mostrarSolicitante: boolean
}) {
  const navigate = useNavigate()

  return (
    <table className="tabela tabela-chamados">
      <thead>
        <tr>
          <th>Chamado</th>
          <th>Status</th>
          <th>Prioridade</th>
          {mostrarSolicitante && <th>Solicitante</th>}
          <th>Técnico</th>
          <th>Prazo</th>
          <th>Atualizado</th>
        </tr>
      </thead>
      <tbody>
        {chamados.map((c) => {
          const abrir = () => navigate(`/chamados/${c.id}`)
          return (
            <tr
              key={c.id}
              className="linha-clicavel"
              onClick={abrir}
              onKeyDown={(e) => e.key === 'Enter' && abrir()}
              tabIndex={0}
              aria-label={`Abrir chamado #${c.id}: ${c.titulo}`}
            >
              <td data-col="Chamado">
                <div className="chamado-titulo">
                  <span className="chamado-id">#{c.id}</span> {c.titulo}
                </div>
                <small className="texto-suave">{CATEGORIA_LABEL[c.categoria]}</small>
              </td>
              <td data-col="Status">
                <StatusBadge status={c.status} />
              </td>
              <td data-col="Prioridade">
                <PrioridadeBadge prioridade={c.prioridade} />
              </td>
              {mostrarSolicitante && <td data-col="Solicitante">{c.cliente.nome}</td>}
              <td data-col="Técnico">
                {c.tecnico ? (
                  <span className="pessoa">
                    <Avatar nome={c.tecnico.nome} tamanho={22} /> {c.tecnico.nome}
                  </span>
                ) : (
                  <span className="texto-suave">Não atribuído</span>
                )}
              </td>
              <td data-col="Prazo">
                <Prazo prazo={c.prazoResolucao} atrasado={c.atrasado} ativo={['ABERTO', 'EM_ANDAMENTO', 'AGUARDANDO_CLIENTE'].includes(c.status)} />
              </td>
              <td data-col="Atualizado" className="texto-suave" title={c.atualizadoEm}>
                {relativo(c.atualizadoEm)}
              </td>
            </tr>
          )
        })}
      </tbody>
    </table>
  )
}
