import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { Inbox, Plus, Search, X } from 'lucide-react'
import { useRef, useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { mensagemDeErro } from '../api/client'
import { chamadosApi } from '../api/endpoints'
import type { Atribuicao, Categoria, FiltrosChamados, Ordem, Prioridade, Status } from '../api/types'
import { useAuth } from '../auth/AuthContext'
import { ListaChamados } from '../components/ListaChamados'
import { Alerta, EstadoVazio, Paginacao, Spinner } from '../components/ui'
import {
  CATEGORIAS,
  CATEGORIA_LABEL,
  PRIORIDADE_LABEL,
  PRIORIDADE_ORDEM,
  STATUS_ATIVOS,
  STATUS_LABEL,
  STATUS_ORDEM,
} from '../lib/format'

const ORDEM_LABEL: Record<Ordem, string> = {
  RECENTES: 'Mais recentes',
  ANTIGOS: 'Mais antigos',
  ATUALIZADOS: 'Atualizados recentemente',
  PRAZO: 'Prazo mais próximo',
}

/** Os filtros vivem na URL: dá para compartilhar o link e o botão "voltar" funciona. */
function lerFiltros(params: URLSearchParams): FiltrosChamados {
  const status = params.get('status')
  return {
    status: status ? (status.split(',') as Status[]) : undefined,
    prioridade: (params.get('prioridade') as Prioridade) || undefined,
    categoria: (params.get('categoria') as Categoria) || undefined,
    busca: params.get('busca') || undefined,
    atribuicao: (params.get('atribuicao') as Atribuicao) || undefined,
    atrasados: params.get('atrasados') === 'true',
    ordem: (params.get('ordem') as Ordem) || undefined,
    pagina: Number(params.get('pagina') ?? 0),
    tamanho: 10,
  }
}

export function ChamadosPage() {
  const { isEquipe } = useAuth()
  const [params, setParams] = useSearchParams()
  const filtros = lerFiltros(params)
  const [busca, setBusca] = useState(filtros.busca ?? '')
  const timerBusca = useRef<number | undefined>(undefined)

  const { data, isPending, isFetching, error } = useQuery({
    queryKey: ['chamados', filtros],
    queryFn: () => chamadosApi.listar(filtros),
    placeholderData: keepPreviousData,
  })

  function atualizar(mudancas: Record<string, string | undefined>) {
    setParams(
      (atual) => {
        const novo = new URLSearchParams(atual)
        for (const [k, v] of Object.entries(mudancas)) {
          if (v) novo.set(k, v)
          else novo.delete(k)
        }
        if (!('pagina' in mudancas)) novo.delete('pagina')
        return novo
      },
      { replace: true },
    )
  }

  // Busca com atraso para não consultar a API a cada tecla
  function aoDigitarBusca(valor: string) {
    setBusca(valor)
    window.clearTimeout(timerBusca.current)
    timerBusca.current = window.setTimeout(() => atualizar({ busca: valor.trim() || undefined }), 350)
  }

  const statusSelecionados = new Set(filtros.status ?? [])
  const somenteAtivos =
    statusSelecionados.size === STATUS_ATIVOS.length && STATUS_ATIVOS.every((s) => statusSelecionados.has(s))

  function alternarStatus(s: Status) {
    const novo = new Set(statusSelecionados)
    if (novo.has(s)) novo.delete(s)
    else novo.add(s)
    atualizar({ status: novo.size ? STATUS_ORDEM.filter((x) => novo.has(x)).join(',') : undefined })
  }

  const temFiltro = [...params.keys()].some((k) => k !== 'pagina')

  return (
    <div className="pagina">
      <header className="pagina-cabecalho">
        <div>
          <h1>{isEquipe ? 'Chamados' : 'Meus chamados'}</h1>
          <p className="texto-suave">
            {isEquipe ? 'Todos os chamados abertos pelos usuários.' : 'Chamados que você abriu.'}
          </p>
        </div>
        <Link to="/chamados/novo" className="btn btn-primario">
          <Plus size={18} /> Novo chamado
        </Link>
      </header>

      <section className="cartao filtros">
        <div className="filtros-linha">
          <label className="busca">
            <Search size={16} />
            <input
              type="search"
              placeholder="Buscar por título ou número (#123)"
              value={busca}
              onChange={(e) => aoDigitarBusca(e.target.value)}
              aria-label="Buscar chamados"
            />
          </label>
          <select
            value={filtros.prioridade ?? ''}
            onChange={(e) => atualizar({ prioridade: e.target.value || undefined })}
            aria-label="Prioridade"
          >
            <option value="">Todas as prioridades</option>
            {PRIORIDADE_ORDEM.map((p) => (
              <option key={p} value={p}>
                {PRIORIDADE_LABEL[p]}
              </option>
            ))}
          </select>
          <select
            value={filtros.categoria ?? ''}
            onChange={(e) => atualizar({ categoria: e.target.value || undefined })}
            aria-label="Categoria"
          >
            <option value="">Todas as categorias</option>
            {CATEGORIAS.map((c) => (
              <option key={c} value={c}>
                {CATEGORIA_LABEL[c]}
              </option>
            ))}
          </select>
          {isEquipe && (
            <select
              value={filtros.atribuicao ?? 'TODOS'}
              onChange={(e) => atualizar({ atribuicao: e.target.value === 'TODOS' ? undefined : e.target.value })}
              aria-label="Atribuição"
            >
              <option value="TODOS">Qualquer técnico</option>
              <option value="MEUS">Atribuídos a mim</option>
              <option value="SEM_TECNICO">Sem técnico</option>
            </select>
          )}
          <select
            value={filtros.ordem ?? 'RECENTES'}
            onChange={(e) => atualizar({ ordem: e.target.value === 'RECENTES' ? undefined : e.target.value })}
            aria-label="Ordenação"
          >
            {(Object.keys(ORDEM_LABEL) as Ordem[]).map((o) => (
              <option key={o} value={o}>
                {ORDEM_LABEL[o]}
              </option>
            ))}
          </select>
        </div>

        <div className="filtros-linha">
          <div className="chips" role="group" aria-label="Status">
            <button
              className={somenteAtivos ? 'chip ativo' : 'chip'}
              aria-pressed={somenteAtivos}
              onClick={() => atualizar({ status: somenteAtivos ? undefined : STATUS_ATIVOS.join(',') })}
            >
              Em aberto
            </button>
            <span className="chips-separador" />
            {STATUS_ORDEM.map((s) => (
              <button
                key={s}
                className={statusSelecionados.has(s) ? 'chip ativo' : 'chip'}
                aria-pressed={statusSelecionados.has(s)}
                onClick={() => alternarStatus(s)}
              >
                {STATUS_LABEL[s]}
              </button>
            ))}
          </div>
          <label className="checkbox">
            <input
              type="checkbox"
              checked={!!filtros.atrasados}
              onChange={(e) => atualizar({ atrasados: e.target.checked ? 'true' : undefined })}
            />
            Só fora do prazo
          </label>
          {temFiltro && (
            <button
              className="btn btn-fantasma btn-sm"
              onClick={() => {
                window.clearTimeout(timerBusca.current)
                setBusca('')
                setParams(new URLSearchParams(), { replace: true })
              }}
            >
              <X size={14} /> Limpar filtros
            </button>
          )}
        </div>
      </section>

      {error && <Alerta>{mensagemDeErro(error)}</Alerta>}

      <section
        className={isFetching && !isPending ? 'cartao cartao-sem-padding atualizando' : 'cartao cartao-sem-padding'}
      >
        {isPending ? (
          <Spinner />
        ) : data && data.itens.length > 0 ? (
          <>
            <ListaChamados chamados={data.itens} mostrarSolicitante={isEquipe} />
            <Paginacao
              pagina={data.pagina}
              totalPaginas={data.totalPaginas}
              totalItens={data.totalItens}
              onChange={(p) => atualizar({ pagina: String(p) })}
            />
          </>
        ) : (
          <EstadoVazio icone={<Inbox size={28} />} titulo="Nenhum chamado encontrado">
            {temFiltro ? 'Tente remover alguns filtros.' : <Link to="/chamados/novo">Abrir um chamado</Link>}
          </EstadoVazio>
        )}
      </section>
    </div>
  )
}
