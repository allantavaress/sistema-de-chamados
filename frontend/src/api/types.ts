// Tipos espelhando os DTOs do back-end (br.com.chamados.*.dto)

export type Perfil = 'CLIENTE' | 'TECNICO' | 'ADMIN'
export type Status =
  | 'ABERTO'
  | 'EM_ANDAMENTO'
  | 'AGUARDANDO_CLIENTE'
  | 'RESOLVIDO'
  | 'FECHADO'
  | 'CANCELADO'
export type Prioridade = 'BAIXA' | 'MEDIA' | 'ALTA' | 'CRITICA'
export type Categoria = 'HARDWARE' | 'SOFTWARE' | 'REDE' | 'ACESSO' | 'EMAIL' | 'IMPRESSORA' | 'OUTROS'
export type TipoEvento = 'CRIADO' | 'STATUS_ALTERADO' | 'ATRIBUIDO' | 'PRIORIDADE_ALTERADA'
export type Atribuicao = 'TODOS' | 'MEUS' | 'SEM_TECNICO'
export type Ordem = 'RECENTES' | 'ANTIGOS' | 'ATUALIZADOS' | 'PRAZO'

export interface Usuario {
  id: number
  nome: string
  cpf: string
  perfil: Perfil
  ativo: boolean
  criadoEm: string
}

export interface UsuarioResumo {
  id: number
  nome: string
  perfil: Perfil
}

export interface TokenResponse {
  token: string
  expiraEm: string
  usuario: Usuario
}

export interface Pagina<T> {
  itens: T[]
  pagina: number
  tamanho: number
  totalItens: number
  totalPaginas: number
}

export interface ChamadoResumo {
  id: number
  titulo: string
  status: Status
  prioridade: Prioridade
  categoria: Categoria
  cliente: UsuarioResumo
  tecnico: UsuarioResumo | null
  criadoEm: string
  atualizadoEm: string
  prazoResolucao: string
  atrasado: boolean
}

export interface Acoes {
  transicoes: Status[]
  assumir: boolean
  atribuir: boolean
  alterarPrioridade: boolean
  comentar: boolean
  comentarInterno: boolean
}

export interface Comentario {
  id: number
  texto: string
  interno: boolean
  autor: UsuarioResumo
  criadoEm: string
}

export interface Evento {
  id: number
  tipo: TipoEvento
  valorAnterior: string | null
  valorNovo: string | null
  autor: UsuarioResumo | null
  criadoEm: string
}

export interface ChamadoDetalhe extends ChamadoResumo {
  descricao: string
  resolvidoEm: string | null
  fechadoEm: string | null
  comentarios: Comentario[]
  historico: Evento[]
  acoes: Acoes
}

export interface Dashboard {
  porStatus: Record<Status, number>
  ativosPorPrioridade: Record<Prioridade, number>
  ativos: number
  atrasados: number
  atribuidosAMim: number | null
  semTecnico: number | null
  tempoMedioResolucaoHoras: number | null
  recentes: ChamadoResumo[]
}

export interface FiltrosChamados {
  status?: Status[]
  prioridade?: Prioridade
  categoria?: Categoria
  busca?: string
  atribuicao?: Atribuicao
  atrasados?: boolean
  ordem?: Ordem
  pagina?: number
  tamanho?: number
}
