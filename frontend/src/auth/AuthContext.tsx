import { useQueryClient } from '@tanstack/react-query'
import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { definirAoExpirarSessao, tokenStorage } from '../api/client'
import { authApi } from '../api/endpoints'
import type { TokenResponse, Usuario } from '../api/types'

const USUARIO_KEY = 'chamados.usuario'

interface AuthContextValue {
  usuario: Usuario | null
  isEquipe: boolean
  isAdmin: boolean
  login: (cpf: string, senha: string) => Promise<void>
  registrar: (nome: string, cpf: string, senha: string) => Promise<void>
  logout: (motivo?: string) => void
  motivoSaida: string | null
}

const AuthContext = createContext<AuthContextValue | null>(null)

function usuarioSalvo(): Usuario | null {
  if (!tokenStorage.get()) return null
  try {
    return JSON.parse(localStorage.getItem(USUARIO_KEY) ?? 'null') as Usuario | null
  } catch {
    return null
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient()
  const [usuario, setUsuario] = useState<Usuario | null>(usuarioSalvo)
  const [motivoSaida, setMotivoSaida] = useState<string | null>(null)

  const iniciarSessao = useCallback((resp: TokenResponse) => {
    tokenStorage.set(resp.token)
    localStorage.setItem(USUARIO_KEY, JSON.stringify(resp.usuario))
    setMotivoSaida(null)
    setUsuario(resp.usuario)
  }, [])

  const logout = useCallback(
    (motivo?: string) => {
      tokenStorage.clear()
      localStorage.removeItem(USUARIO_KEY)
      queryClient.clear()
      setMotivoSaida(motivo ?? null)
      setUsuario(null)
    },
    [queryClient],
  )

  // Token expirado ou conta desativada: a API responde 401 e voltamos ao login
  useEffect(() => {
    definirAoExpirarSessao(() => logout('Sua sessão expirou. Entre novamente.'))
  }, [logout])

  // Ao abrir o app, confirma no servidor que o token ainda vale e atualiza o perfil
  useEffect(() => {
    if (!tokenStorage.get()) return
    authApi
      .eu()
      .then((u) => {
        localStorage.setItem(USUARIO_KEY, JSON.stringify(u))
        setUsuario(u)
      })
      .catch(() => {
        /* 401 já tratado pelo handler acima */
      })
  }, [])

  const value = useMemo<AuthContextValue>(
    () => ({
      usuario,
      isEquipe: usuario?.perfil === 'TECNICO' || usuario?.perfil === 'ADMIN',
      isAdmin: usuario?.perfil === 'ADMIN',
      login: async (cpf, senha) => iniciarSessao(await authApi.login(cpf, senha)),
      registrar: async (nome, cpf, senha) => iniciarSessao(await authApi.registrar(nome, cpf, senha)),
      logout,
      motivoSaida,
    }),
    [usuario, iniciarSessao, logout, motivoSaida],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

// oxlint-disable-next-line react/only-export-components -- hook do próprio contexto
export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth precisa estar dentro de <AuthProvider>')
  return ctx
}
