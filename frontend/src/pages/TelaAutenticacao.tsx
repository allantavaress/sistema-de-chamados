import { BellRing, ShieldCheck, Timer } from 'lucide-react'
import type { ReactNode } from 'react'
import { Marca } from '../components/Layout'

export function TelaAutenticacao({
  titulo,
  subtitulo,
  children,
}: {
  titulo: string
  subtitulo: string
  children: ReactNode
}) {
  return (
    <div className="auth">
      <section className="auth-lado">
        <Marca />
        <div>
          <h1>Suporte de TI sem e-mails perdidos.</h1>
          <p>Abra chamados, acompanhe cada etapa e converse com a equipe técnica em um só lugar.</p>
          <ul className="auth-beneficios">
            <li>
              <Timer size={18} /> Prazos de atendimento por prioridade
            </li>
            <li>
              <BellRing size={18} /> Histórico completo de cada chamado
            </li>
            <li>
              <ShieldCheck size={18} /> Acesso seguro por perfil
            </li>
          </ul>
        </div>
        <small>Sistema de Chamados de TI</small>
      </section>

      <section className="auth-form">
        <div className="auth-card">
          <h2>{titulo}</h2>
          <p className="texto-suave">{subtitulo}</p>
          {children}
        </div>
      </section>
    </div>
  )
}
