import { api } from './client'
import type {
  Categoria,
  ChamadoDetalhe,
  ChamadoResumo,
  Dashboard,
  FiltrosChamados,
  Pagina,
  Perfil,
  Prioridade,
  Status,
  TokenResponse,
  Usuario,
  UsuarioResumo,
} from './types'

export const authApi = {
  login: (cpf: string, senha: string) =>
    api<TokenResponse>('/auth/login', { method: 'POST', body: { cpf, senha } }),
  registrar: (nome: string, cpf: string, senha: string) =>
    api<TokenResponse>('/auth/registro', { method: 'POST', body: { nome, cpf, senha } }),
  eu: () => api<Usuario>('/auth/eu'),
  alterarSenha: (senhaAtual: string, novaSenha: string) =>
    api<void>('/auth/senha', { method: 'PUT', body: { senhaAtual, novaSenha } }),
}

export const chamadosApi = {
  listar: (f: FiltrosChamados) =>
    api<Pagina<ChamadoResumo>>('/chamados', {
      query: {
        status: f.status,
        prioridade: f.prioridade,
        categoria: f.categoria,
        busca: f.busca,
        atribuicao: f.atribuicao,
        atrasados: f.atrasados || undefined,
        ordem: f.ordem,
        pagina: f.pagina,
        tamanho: f.tamanho,
      },
    }),
  detalhar: (id: number) => api<ChamadoDetalhe>(`/chamados/${id}`),
  abrir: (dados: { titulo: string; descricao: string; prioridade: Prioridade; categoria: Categoria }) =>
    api<ChamadoDetalhe>('/chamados', { method: 'POST', body: dados }),
  transicionar: (id: number, status: Status, comentario?: string) =>
    api<ChamadoDetalhe>(`/chamados/${id}/transicoes`, { method: 'POST', body: { status, comentario } }),
  assumir: (id: number) => api<ChamadoDetalhe>(`/chamados/${id}/assumir`, { method: 'POST' }),
  atribuir: (id: number, tecnicoId: number) =>
    api<ChamadoDetalhe>(`/chamados/${id}/tecnico`, { method: 'PUT', body: { tecnicoId } }),
  alterarPrioridade: (id: number, prioridade: Prioridade) =>
    api<ChamadoDetalhe>(`/chamados/${id}/prioridade`, { method: 'PUT', body: { prioridade } }),
  comentar: (id: number, texto: string, interno: boolean) =>
    api<ChamadoDetalhe>(`/chamados/${id}/comentarios`, { method: 'POST', body: { texto, interno } }),
}

export const dashboardApi = {
  obter: () => api<Dashboard>('/dashboard'),
}

export const usuariosApi = {
  listar: (busca: string, pagina: number) =>
    api<Pagina<Usuario>>('/usuarios', { query: { busca, pagina, tamanho: 15 } }),
  equipe: () => api<UsuarioResumo[]>('/usuarios/equipe'),
  criar: (dados: { nome: string; cpf: string; senha: string; perfil: Perfil }) =>
    api<Usuario>('/usuarios', { method: 'POST', body: dados }),
  atualizar: (id: number, dados: { perfil?: Perfil; ativo?: boolean; nome?: string }) =>
    api<Usuario>(`/usuarios/${id}`, { method: 'PATCH', body: dados }),
  redefinirSenha: (id: number, novaSenha: string) =>
    api<void>(`/usuarios/${id}/senha`, { method: 'PUT', body: { novaSenha } }),
}
