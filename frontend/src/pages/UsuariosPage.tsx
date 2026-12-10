import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { KeyRound, Search, UserPlus } from 'lucide-react'
import { useEffect, useState, type FormEvent } from 'react'
import { ApiError, mensagemDeErro } from '../api/client'
import { usuariosApi } from '../api/endpoints'
import type { Perfil, Usuario } from '../api/types'
import { useAuth } from '../auth/AuthContext'
import { useToast } from '../components/Toast'
import { Alerta, Avatar, Campo, Modal, Paginacao, Spinner } from '../components/ui'
import { PERFIL_LABEL, SENHA_DICA, SENHA_REGRA, cpfValido, dataHora, mascararCpf } from '../lib/format'

const PERFIS: Perfil[] = ['CLIENTE', 'TECNICO', 'ADMIN']

export function UsuariosPage() {
  const { usuario: eu } = useAuth()
  const toast = useToast()
  const queryClient = useQueryClient()
  const [busca, setBusca] = useState('')
  const [buscaAplicada, setBuscaAplicada] = useState('')
  const [pagina, setPagina] = useState(0)
  const [criando, setCriando] = useState(false)
  const [senhaDe, setSenhaDe] = useState<Usuario | null>(null)

  useEffect(() => {
    const t = setTimeout(() => {
      setBuscaAplicada(busca.trim())
      setPagina(0)
    }, 350)
    return () => clearTimeout(t)
  }, [busca])

  const { data, isPending, error } = useQuery({
    queryKey: ['usuarios', buscaAplicada, pagina],
    queryFn: () => usuariosApi.listar(buscaAplicada, pagina),
    placeholderData: keepPreviousData,
  })

  const atualizar = useMutation({
    mutationFn: ({ id, dados }: { id: number; dados: { perfil?: Perfil; ativo?: boolean } }) =>
      usuariosApi.atualizar(id, dados),
    onSuccess: (u) => {
      queryClient.invalidateQueries({ queryKey: ['usuarios'] })
      queryClient.invalidateQueries({ queryKey: ['equipe'] })
      toast.sucesso(`${u.nome} atualizado.`)
    },
    onError: (err) => toast.erro(mensagemDeErro(err)),
  })

  return (
    <div className="pagina">
      <header className="pagina-cabecalho">
        <div>
          <h1>Usuários</h1>
          <p className="texto-suave">Cadastre técnicos, ajuste perfis e controle quem tem acesso.</p>
        </div>
        <button className="btn btn-primario" onClick={() => setCriando(true)}>
          <UserPlus size={18} /> Novo usuário
        </button>
      </header>

      <section className="cartao filtros">
        <label className="busca">
          <Search size={16} />
          <input
            type="search"
            placeholder="Buscar por nome ou CPF"
            value={busca}
            onChange={(e) => setBusca(e.target.value)}
            aria-label="Buscar usuários"
          />
        </label>
      </section>

      {error && <Alerta>{mensagemDeErro(error)}</Alerta>}

      <section className="cartao cartao-sem-padding">
        {isPending ? (
          <Spinner />
        ) : (
          data && (
            <>
              <table className="tabela tabela-usuarios">
                <thead>
                  <tr>
                    <th>Nome</th>
                    <th>CPF</th>
                    <th>Perfil</th>
                    <th>Situação</th>
                    <th>Cadastro</th>
                    <th>
                      <span className="sr-only">Ações</span>
                    </th>
                  </tr>
                </thead>
                <tbody>
                  {data.itens.map((u) => {
                    const souEu = u.id === eu?.id
                    return (
                      <tr key={u.id} className={u.ativo ? '' : 'linha-inativa'}>
                        <td data-col="Nome">
                          <span className="pessoa">
                            <Avatar nome={u.nome} tamanho={28} /> {u.nome} {souEu && <span className="tag">você</span>}
                          </span>
                        </td>
                        <td data-col="CPF" className="numerico">
                          {mascararCpf(u.cpf)}
                        </td>
                        <td data-col="Perfil">
                          <select
                            value={u.perfil}
                            disabled={souEu || atualizar.isPending}
                            onChange={(e) => atualizar.mutate({ id: u.id, dados: { perfil: e.target.value as Perfil } })}
                            aria-label={`Perfil de ${u.nome}`}
                          >
                            {PERFIS.map((p) => (
                              <option key={p} value={p}>
                                {PERFIL_LABEL[p]}
                              </option>
                            ))}
                          </select>
                        </td>
                        <td data-col="Situação">
                          <label className="switch">
                            <input
                              type="checkbox"
                              role="switch"
                              checked={u.ativo}
                              disabled={souEu || atualizar.isPending}
                              onChange={(e) => atualizar.mutate({ id: u.id, dados: { ativo: e.target.checked } })}
                            />
                            <span>{u.ativo ? 'Ativo' : 'Desativado'}</span>
                          </label>
                        </td>
                        <td data-col="Cadastro" className="texto-suave">
                          {dataHora(u.criadoEm)}
                        </td>
                        <td>
                          <button className="btn btn-fantasma btn-sm" onClick={() => setSenhaDe(u)}>
                            <KeyRound size={14} /> Redefinir senha
                          </button>
                        </td>
                      </tr>
                    )
                  })}
                </tbody>
              </table>
              <Paginacao
                pagina={data.pagina}
                totalPaginas={data.totalPaginas}
                totalItens={data.totalItens}
                onChange={setPagina}
              />
            </>
          )
        )}
      </section>

      <Modal titulo="Novo usuário" aberto={criando} onFechar={() => setCriando(false)}>
        <FormNovoUsuario
          onCriado={(u) => {
            setCriando(false)
            queryClient.invalidateQueries({ queryKey: ['usuarios'] })
            queryClient.invalidateQueries({ queryKey: ['equipe'] })
            toast.sucesso(`${u.nome} cadastrado como ${PERFIL_LABEL[u.perfil]}.`)
          }}
        />
      </Modal>

      <Modal titulo={`Redefinir senha de ${senhaDe?.nome ?? ''}`} aberto={!!senhaDe} onFechar={() => setSenhaDe(null)}>
        {senhaDe && (
          <FormRedefinirSenha
            usuario={senhaDe}
            onConcluido={() => {
              setSenhaDe(null)
              toast.sucesso('Senha redefinida. Informe a nova senha ao usuário.')
            }}
          />
        )}
      </Modal>
    </div>
  )
}

function FormNovoUsuario({ onCriado }: { onCriado: (u: Usuario) => void }) {
  const [form, setForm] = useState({ nome: '', cpf: '', senha: '', perfil: 'TECNICO' as Perfil })
  const [erros, setErros] = useState<Record<string, string>>({})
  const criar = useMutation({
    mutationFn: usuariosApi.criar,
    onSuccess: onCriado,
    onError: (err) => {
      if (err instanceof ApiError && Object.keys(err.erros).length) setErros(err.erros)
    },
  })

  function enviar(e: FormEvent) {
    e.preventDefault()
    const v: Record<string, string> = {}
    if (form.nome.trim().length < 3) v.nome = 'Informe o nome completo.'
    if (!cpfValido(form.cpf)) v.cpf = 'CPF inválido.'
    if (!SENHA_REGRA.test(form.senha)) v.senha = SENHA_DICA
    setErros(v)
    if (!Object.keys(v).length) criar.mutate(form)
  }

  return (
    <form className="form" onSubmit={enviar} noValidate>
      {criar.error && !Object.keys(erros).length && <Alerta>{mensagemDeErro(criar.error)}</Alerta>}
      <Campo label="Nome completo" erro={erros.nome}>
        {(p) => <input {...p} value={form.nome} onChange={(e) => setForm({ ...form, nome: e.target.value })} autoFocus />}
      </Campo>
      <Campo label="CPF" erro={erros.cpf}>
        {(p) => (
          <input
            {...p}
            inputMode="numeric"
            placeholder="000.000.000-00"
            value={form.cpf}
            onChange={(e) => setForm({ ...form, cpf: mascararCpf(e.target.value) })}
          />
        )}
      </Campo>
      <Campo label="Senha inicial" erro={erros.senha} dica={SENHA_DICA}>
        {(p) => (
          <input
            {...p}
            type="password"
            autoComplete="new-password"
            value={form.senha}
            onChange={(e) => setForm({ ...form, senha: e.target.value })}
          />
        )}
      </Campo>
      <Campo label="Perfil">
        {(p) => (
          <select {...p} value={form.perfil} onChange={(e) => setForm({ ...form, perfil: e.target.value as Perfil })}>
            {PERFIS.map((x) => (
              <option key={x} value={x}>
                {PERFIL_LABEL[x]}
              </option>
            ))}
          </select>
        )}
      </Campo>
      <div className="form-acoes">
        <button className="btn btn-primario" disabled={criar.isPending}>
          {criar.isPending ? 'Salvando…' : 'Cadastrar'}
        </button>
      </div>
    </form>
  )
}

function FormRedefinirSenha({ usuario, onConcluido }: { usuario: Usuario; onConcluido: () => void }) {
  const [senha, setSenha] = useState('')
  const [erro, setErro] = useState<string>()
  const redefinir = useMutation({
    mutationFn: () => usuariosApi.redefinirSenha(usuario.id, senha),
    onSuccess: onConcluido,
    onError: (err) => setErro(mensagemDeErro(err)),
  })

  return (
    <form
      className="form"
      onSubmit={(e) => {
        e.preventDefault()
        if (!SENHA_REGRA.test(senha)) return setErro(SENHA_DICA)
        setErro(undefined)
        redefinir.mutate()
      }}
      noValidate
    >
      <Campo label="Nova senha" erro={erro} dica={SENHA_DICA}>
        {(p) => (
          <input {...p} type="password" autoComplete="new-password" value={senha} onChange={(e) => setSenha(e.target.value)} autoFocus />
        )}
      </Campo>
      <div className="form-acoes">
        <button className="btn btn-primario" disabled={redefinir.isPending}>
          {redefinir.isPending ? 'Salvando…' : 'Redefinir senha'}
        </button>
      </div>
    </form>
  )
}
