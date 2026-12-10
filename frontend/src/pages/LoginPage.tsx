import { LogIn } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router'
import { mensagemDeErro } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { Alerta, Campo } from '../components/ui'
import { mascararCpf } from '../lib/format'
import { TelaAutenticacao } from './TelaAutenticacao'

const CONTAS_DEMO = [
  { perfil: 'Administrador', cpf: '529.982.247-25' },
  { perfil: 'Técnico', cpf: '111.444.777-35' },
  { perfil: 'Cliente', cpf: '123.456.789-09' },
]

export function LoginPage() {
  const { login, motivoSaida } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const destino = (location.state as { de?: string } | null)?.de ?? '/'

  const [cpf, setCpf] = useState('')
  const [senha, setSenha] = useState('')
  const [erro, setErro] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)

  async function entrar(e: FormEvent) {
    e.preventDefault()
    setErro(null)
    setEnviando(true)
    try {
      await login(cpf, senha)
      navigate(destino, { replace: true })
    } catch (err) {
      setErro(mensagemDeErro(err))
    } finally {
      setEnviando(false)
    }
  }

  return (
    <TelaAutenticacao titulo="Entrar" subtitulo="Acesse para abrir e acompanhar seus chamados.">
      {motivoSaida && !erro && <Alerta>{motivoSaida}</Alerta>}
      {erro && <Alerta>{erro}</Alerta>}

      <form onSubmit={entrar} className="form">
        <Campo label="CPF">
          {(p) => (
            <input
              {...p}
              inputMode="numeric"
              autoComplete="username"
              placeholder="000.000.000-00"
              value={cpf}
              onChange={(e) => setCpf(mascararCpf(e.target.value))}
              required
              autoFocus
            />
          )}
        </Campo>
        <Campo label="Senha">
          {(p) => (
            <input
              {...p}
              type="password"
              autoComplete="current-password"
              value={senha}
              onChange={(e) => setSenha(e.target.value)}
              required
            />
          )}
        </Campo>
        <button className="btn btn-primario btn-bloco" disabled={enviando}>
          <LogIn size={18} /> {enviando ? 'Entrando…' : 'Entrar'}
        </button>
      </form>

      <p className="auth-rodape">
        Ainda não tem conta? <Link to="/cadastro">Cadastre-se</Link>
      </p>

      {import.meta.env.DEV && (
        <div className="demo-box">
          <strong>Contas de demonstração</strong> (senha <code>Demo@1234</code>)
          <ul>
            {CONTAS_DEMO.map((c) => (
              <li key={c.cpf}>
                <button
                  type="button"
                  className="link"
                  onClick={() => {
                    setCpf(c.cpf)
                    setSenha('Demo@1234')
                  }}
                >
                  {c.perfil}
                </button>{' '}
                <span className="texto-suave">{c.cpf}</span>
              </li>
            ))}
          </ul>
        </div>
      )}
    </TelaAutenticacao>
  )
}
