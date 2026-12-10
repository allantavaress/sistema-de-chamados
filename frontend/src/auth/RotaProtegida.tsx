import type { ReactNode } from 'react'
import { Navigate, useLocation } from 'react-router'
import type { Perfil } from '../api/types'
import { useAuth } from './AuthContext'

export function RotaProtegida({ children, perfis }: { children: ReactNode; perfis?: Perfil[] }) {
  const { usuario } = useAuth()
  const location = useLocation()

  if (!usuario) {
    return <Navigate to="/login" replace state={{ de: location.pathname + location.search }} />
  }
  if (perfis && !perfis.includes(usuario.perfil)) {
    return <Navigate to="/" replace />
  }
  return children
}

export function SomenteVisitante({ children }: { children: ReactNode }) {
  const { usuario } = useAuth()
  return usuario ? <Navigate to="/" replace /> : children
}
