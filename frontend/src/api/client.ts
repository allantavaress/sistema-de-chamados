const BASE_URL = (import.meta.env.VITE_API_URL as string | undefined)?.replace(/\/$/, '') ?? ''
const TOKEN_KEY = 'chamados.token'

/** Erro vindo da API no formato ProblemDetail (RFC 9457). */
export class ApiError extends Error {
  status: number
  erros: Record<string, string>

  constructor(status: number, mensagem: string, erros: Record<string, string> = {}) {
    super(mensagem)
    this.status = status
    this.erros = erros
  }
}

export const tokenStorage = {
  get: () => localStorage.getItem(TOKEN_KEY),
  set: (token: string) => localStorage.setItem(TOKEN_KEY, token),
  clear: () => localStorage.removeItem(TOKEN_KEY),
}

let aoExpirarSessao: (() => void) | null = null

/** O AuthProvider registra aqui o que fazer quando a API responde 401 (sessão expirada). */
export function definirAoExpirarSessao(fn: () => void) {
  aoExpirarSessao = fn
}

type Query = Record<string, string | number | boolean | string[] | undefined | null>

interface Opcoes {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  body?: unknown
  query?: Query
}

export async function api<T>(caminho: string, { method = 'GET', body, query }: Opcoes = {}): Promise<T> {
  const params = new URLSearchParams()
  for (const [chave, valor] of Object.entries(query ?? {})) {
    if (valor === undefined || valor === null || valor === '') continue
    if (Array.isArray(valor)) valor.forEach((v) => params.append(chave, v))
    else params.append(chave, String(valor))
  }
  const qs = params.toString()
  const url = `${BASE_URL}/api${caminho}${qs ? `?${qs}` : ''}`

  const headers: Record<string, string> = { Accept: 'application/json' }
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  const token = tokenStorage.get()
  if (token) headers.Authorization = `Bearer ${token}`

  let resposta: Response
  try {
    resposta = await fetch(url, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) })
  } catch {
    throw new ApiError(0, 'Não foi possível conectar ao servidor. Verifique sua conexão.')
  }

  const texto = await resposta.text()
  const dados = texto ? safeJson(texto) : null

  if (!resposta.ok) {
    if (resposta.status === 401 && token) aoExpirarSessao?.()
    const problema = (dados ?? {}) as { detail?: string; title?: string; erros?: Record<string, string> }
    throw new ApiError(
      resposta.status,
      problema.detail ?? problema.title ?? `Erro ${resposta.status}`,
      problema.erros ?? {},
    )
  }
  return dados as T
}

function safeJson(texto: string): unknown {
  try {
    return JSON.parse(texto)
  } catch {
    return null
  }
}

export function mensagemDeErro(erro: unknown): string {
  return erro instanceof Error ? erro.message : 'Algo deu errado. Tente novamente.'
}
