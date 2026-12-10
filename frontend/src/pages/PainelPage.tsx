import { useQuery } from '@tanstack/react-query'
import { CircleAlert, Inbox, Plus } from 'lucide-react'
import { Link } from 'react-router'
import { mensagemDeErro } from '../api/client'
import { dashboardApi } from '../api/endpoints'
import { useAuth } from '../auth/AuthContext'
import { BarrasHorizontais } from '../components/BarrasHorizontais'
import { ListaChamados } from '../components/ListaChamados'
import { Alerta, EstadoVazio, Spinner } from '../components/ui'
import { PRIORIDADE_LABEL, PRIORIDADE_ORDEM, STATUS_LABEL, STATUS_ORDEM, duracao } from '../lib/format'

function saudacao() {
  const h = new Date().getHours()
  return h < 12 ? 'Bom dia' : h < 18 ? 'Boa tarde' : 'Boa noite'
}

export function PainelPage() {
  const { usuario, isEquipe } = useAuth()
  const { data, isPending, error } = useQuery({ queryKey: ['dashboard'], queryFn: dashboardApi.obter })

  const primeiroNome = usuario?.nome.split(' ')[0]

  return (
    <div className="pagina">
      <header className="pagina-cabecalho">
        <div>
          <h1>
            {saudacao()}, {primeiroNome}
          </h1>
          <p className="texto-suave">
            {isEquipe ? 'Visão geral do atendimento da equipe.' : 'Acompanhe o andamento dos seus chamados.'}
          </p>
        </div>
        <Link to="/chamados/novo" className="btn btn-primario">
          <Plus size={18} /> Novo chamado
        </Link>
      </header>

      {isPending && <Spinner />}
      {error && <Alerta>{mensagemDeErro(error)}</Alerta>}

      {data && (
        <>
          <section className="kpis">
            <div className="kpi kpi-destaque">
              <span className="kpi-rotulo">Chamados em aberto</span>
              <span className="kpi-valor">{data.ativos}</span>
              <Link to="/chamados?status=ABERTO,EM_ANDAMENTO,AGUARDANDO_CLIENTE" className="kpi-link">
                Ver lista
              </Link>
            </div>
            <div className="kpi">
              <span className="kpi-rotulo">Fora do prazo</span>
              <span className="kpi-valor">{data.atrasados}</span>
              {data.atrasados > 0 ? (
                <Link to="/chamados?atrasados=true" className="kpi-status kpi-status-critico">
                  <CircleAlert size={14} /> Precisam de atenção
                </Link>
              ) : (
                <span className="kpi-status kpi-status-ok">Tudo dentro do prazo</span>
              )}
            </div>
            {isEquipe && (
              <>
                <div className="kpi">
                  <span className="kpi-rotulo">Atribuídos a mim</span>
                  <span className="kpi-valor">{data.atribuidosAMim ?? 0}</span>
                  <Link to="/chamados?atribuicao=MEUS&status=ABERTO,EM_ANDAMENTO,AGUARDANDO_CLIENTE" className="kpi-link">
                    Minha fila
                  </Link>
                </div>
                <div className="kpi">
                  <span className="kpi-rotulo">Sem técnico</span>
                  <span className="kpi-valor">{data.semTecnico ?? 0}</span>
                  <Link to="/chamados?atribuicao=SEM_TECNICO&status=ABERTO,EM_ANDAMENTO,AGUARDANDO_CLIENTE" className="kpi-link">
                    Pegar um chamado
                  </Link>
                </div>
              </>
            )}
            <div className="kpi">
              <span className="kpi-rotulo">Tempo médio de resolução</span>
              <span className="kpi-valor">
                {data.tempoMedioResolucaoHoras != null ? duracao(data.tempoMedioResolucaoHoras) : '—'}
              </span>
              <span className="kpi-legenda">da abertura até a solução</span>
            </div>
          </section>

          <section className="grade-2">
            <div className="cartao">
              <h2 className="cartao-titulo">Chamados por status</h2>
              <p className="cartao-subtitulo">Todos os chamados{isEquipe ? ' do sistema' : ' que você abriu'}</p>
              <BarrasHorizontais
                descricao="Quantidade de chamados por status"
                barras={STATUS_ORDEM.map((s) => ({
                  rotulo: STATUS_LABEL[s],
                  valor: data.porStatus[s] ?? 0,
                  link: `/chamados?status=${s}`,
                }))}
              />
            </div>
            <div className="cartao">
              <h2 className="cartao-titulo">Em aberto por prioridade</h2>
              <p className="cartao-subtitulo">Chamados que ainda aguardam solução</p>
              <BarrasHorizontais
                descricao="Chamados em aberto por prioridade"
                barras={PRIORIDADE_ORDEM.map((p) => ({
                  rotulo: PRIORIDADE_LABEL[p],
                  valor: data.ativosPorPrioridade[p] ?? 0,
                  link: `/chamados?prioridade=${p}&status=ABERTO,EM_ANDAMENTO,AGUARDANDO_CLIENTE`,
                }))}
              />
            </div>
          </section>

          <section className="cartao cartao-sem-padding">
            <div className="cartao-cabecalho">
              <h2 className="cartao-titulo">Atividade recente</h2>
              <Link to="/chamados?ordem=ATUALIZADOS">Ver todos</Link>
            </div>
            {data.recentes.length ? (
              <ListaChamados chamados={data.recentes} mostrarSolicitante={isEquipe} />
            ) : (
              <EstadoVazio icone={<Inbox size={28} />} titulo="Nenhum chamado por aqui ainda">
                <Link to="/chamados/novo">Abra seu primeiro chamado</Link>
              </EstadoVazio>
            )}
          </section>
        </>
      )}
    </div>
  )
}
