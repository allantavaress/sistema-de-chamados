import { useMutation } from '@tanstack/react-query'
import { KeyRound } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { ApiError, mensagemDeErro } from '../api/client'
import { authApi } from '../api/endpoints'
import { useAuth } from '../auth/AuthContext'
import { useToast } from '../components/Toast'
import { Alerta, Avatar, Campo } from '../components/ui'
import { PERFIL_LABEL, SENHA_DICA, SENHA_REGRA, dataHora, mascararCpf } from '../lib/format'

export function PerfilPage() {
  const { usuario } = useAuth()
  const toast = useToast()
  const [form, setForm] = useState({ atual: '', nova: '', confirmacao: '' })
  const [erros, setErros] = useState<Record<string, string>>({})

  const alterar = useMutation({
    mutationFn: () => authApi.alterarSenha(form.atual, form.nova),
    onSuccess: () => {
      setForm({ atual: '', nova: '', confirmacao: '' })
      toast.sucesso('Senha alterada com sucesso.')
    },
    onError: (err) => {
      if (err instanceof ApiError && Object.keys(err.erros).length)
        setErros({ atual: err.erros.senhaAtual, nova: err.erros.novaSenha })
    },
  })

  function enviar(e: FormEvent) {
    e.preventDefault()
    const v: Record<string, string> = {}
    if (!form.atual) v.atual = 'Informe sua senha atual.'
    if (!SENHA_REGRA.test(form.nova)) v.nova = SENHA_DICA
    if (form.nova !== form.confirmacao) v.confirmacao = 'As senhas não conferem.'
    setErros(v)
    if (!Object.keys(v).length) alterar.mutate()
  }

  if (!usuario) return null

  return (
    <div className="pagina pagina-estreita">
      <header className="pagina-cabecalho">
        <h1>Meu perfil</h1>
      </header>

      <section className="cartao perfil-cartao">
        <Avatar nome={usuario.nome} tamanho={56} />
        <div>
          <h2>{usuario.nome}</h2>
          <p className="texto-suave">
            {PERFIL_LABEL[usuario.perfil]} · CPF {mascararCpf(usuario.cpf)} · desde {dataHora(usuario.criadoEm)}
          </p>
        </div>
      </section>

      <form className="cartao form" onSubmit={enviar} noValidate>
        <h2 className="cartao-titulo">Alterar senha</h2>
        {alterar.error && !(alterar.error instanceof ApiError && Object.keys(alterar.error.erros).length) && (
          <Alerta>{mensagemDeErro(alterar.error)}</Alerta>
        )}
        <Campo label="Senha atual" erro={erros.atual}>
          {(p) => (
            <input
              {...p}
              type="password"
              autoComplete="current-password"
              value={form.atual}
              onChange={(e) => setForm({ ...form, atual: e.target.value })}
            />
          )}
        </Campo>
        <Campo label="Nova senha" erro={erros.nova} dica={SENHA_DICA}>
          {(p) => (
            <input
              {...p}
              type="password"
              autoComplete="new-password"
              value={form.nova}
              onChange={(e) => setForm({ ...form, nova: e.target.value })}
            />
          )}
        </Campo>
        <Campo label="Confirme a nova senha" erro={erros.confirmacao}>
          {(p) => (
            <input
              {...p}
              type="password"
              autoComplete="new-password"
              value={form.confirmacao}
              onChange={(e) => setForm({ ...form, confirmacao: e.target.value })}
            />
          )}
        </Campo>
        <div className="form-acoes">
          <button className="btn btn-primario" disabled={alterar.isPending}>
            <KeyRound size={16} /> {alterar.isPending ? 'Salvando…' : 'Alterar senha'}
          </button>
        </div>
      </form>
    </div>
  )
}
