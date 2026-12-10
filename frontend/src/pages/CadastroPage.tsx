import { UserPlus } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { ApiError, mensagemDeErro } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { Alerta, Campo } from '../components/ui'
import { SENHA_DICA, SENHA_REGRA, cpfValido, mascararCpf } from '../lib/format'
import { TelaAutenticacao } from './TelaAutenticacao'

export function CadastroPage() {
  const { registrar } = useAuth()
  const navigate = useNavigate()
  const [form, setForm] = useState({ nome: '', cpf: '', senha: '', confirmacao: '' })
  const [erros, setErros] = useState<Record<string, string>>({})
  const [erroGeral, setErroGeral] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)

  const set = (campo: keyof typeof form) => (valor: string) => setForm((f) => ({ ...f, [campo]: valor }))

  function validar(): Record<string, string> {
    const e: Record<string, string> = {}
    if (form.nome.trim().length < 3) e.nome = 'Informe seu nome completo.'
    if (!cpfValido(form.cpf)) e.cpf = 'CPF inválido.'
    if (!SENHA_REGRA.test(form.senha)) e.senha = SENHA_DICA
    if (form.confirmacao !== form.senha) e.confirmacao = 'As senhas não conferem.'
    return e
  }

  async function enviar(ev: FormEvent) {
    ev.preventDefault()
    setErroGeral(null)
    const e = validar()
    setErros(e)
    if (Object.keys(e).length) return

    setEnviando(true)
    try {
      await registrar(form.nome, form.cpf, form.senha)
      navigate('/', { replace: true })
    } catch (err) {
      if (err instanceof ApiError && Object.keys(err.erros).length) setErros(err.erros)
      else setErroGeral(mensagemDeErro(err))
    } finally {
      setEnviando(false)
    }
  }

  return (
    <TelaAutenticacao titulo="Criar conta" subtitulo="Cadastre-se para abrir chamados com a equipe de TI.">
      {erroGeral && <Alerta>{erroGeral}</Alerta>}
      <form onSubmit={enviar} className="form" noValidate>
        <Campo label="Nome completo" erro={erros.nome}>
          {(p) => <input {...p} autoComplete="name" value={form.nome} onChange={(e) => set('nome')(e.target.value)} />}
        </Campo>
        <Campo label="CPF" erro={erros.cpf}>
          {(p) => (
            <input
              {...p}
              inputMode="numeric"
              placeholder="000.000.000-00"
              value={form.cpf}
              onChange={(e) => set('cpf')(mascararCpf(e.target.value))}
            />
          )}
        </Campo>
        <Campo label="Senha" erro={erros.senha} dica={SENHA_DICA}>
          {(p) => (
            <input
              {...p}
              type="password"
              autoComplete="new-password"
              value={form.senha}
              onChange={(e) => set('senha')(e.target.value)}
            />
          )}
        </Campo>
        <Campo label="Confirme a senha" erro={erros.confirmacao}>
          {(p) => (
            <input
              {...p}
              type="password"
              autoComplete="new-password"
              value={form.confirmacao}
              onChange={(e) => set('confirmacao')(e.target.value)}
            />
          )}
        </Campo>
        <button className="btn btn-primario btn-bloco" disabled={enviando}>
          <UserPlus size={18} /> {enviando ? 'Criando conta…' : 'Criar conta'}
        </button>
      </form>
      <p className="auth-rodape">
        Já tem conta? <Link to="/login">Entrar</Link>
      </p>
    </TelaAutenticacao>
  )
}
