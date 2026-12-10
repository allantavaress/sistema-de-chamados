import { CircleAlert, CircleCheck, X } from 'lucide-react'
import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from 'react'

type Tipo = 'sucesso' | 'erro'
interface Toast {
  id: number
  tipo: Tipo
  mensagem: string
}

interface ToastContextValue {
  sucesso: (mensagem: string) => void
  erro: (mensagem: string) => void
}

const ToastContext = createContext<ToastContextValue | null>(null)
let proximoId = 1

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([])

  const remover = useCallback((id: number) => setToasts((t) => t.filter((x) => x.id !== id)), [])

  const mostrar = useCallback(
    (tipo: Tipo, mensagem: string) => {
      const id = proximoId++
      setToasts((t) => [...t.slice(-3), { id, tipo, mensagem }])
      setTimeout(() => remover(id), tipo === 'erro' ? 6000 : 3500)
    },
    [remover],
  )

  const value = useMemo(
    () => ({ sucesso: (m: string) => mostrar('sucesso', m), erro: (m: string) => mostrar('erro', m) }),
    [mostrar],
  )

  return (
    <ToastContext.Provider value={value}>
      {children}
      <div className="toasts" role="status" aria-live="polite">
        {toasts.map((t) => (
          <div key={t.id} className={`toast toast-${t.tipo}`}>
            {t.tipo === 'sucesso' ? <CircleCheck size={18} /> : <CircleAlert size={18} />}
            <span>{t.mensagem}</span>
            <button className="icon-btn" onClick={() => remover(t.id)} aria-label="Fechar aviso">
              <X size={16} />
            </button>
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  )
}

// oxlint-disable-next-line react/only-export-components -- hook do próprio contexto
export function useToast(): ToastContextValue {
  const ctx = useContext(ToastContext)
  if (!ctx) throw new Error('useToast precisa estar dentro de <ToastProvider>')
  return ctx
}
