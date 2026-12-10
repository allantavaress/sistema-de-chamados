import { useMutation, useQueryClient } from '@tanstack/react-query'
import { ArrowLeft, Send } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { ApiError, mensagemDeErro } from '../api/client'
import { chamadosApi } from '../api/endpoints'
import type { Categoria, Prioridade } from '../api/types'
import { useToast } from '../components/Toast'
import { Alerta, Campo, PrioridadeBadge } from '../components/ui'
import { CATEGORIAS, CATEGORIA_LABEL, PRIORIDADE_PRAZO } from '../lib/format'

const PRIORIDADES: { valor: Prioridade; quando: string }[] = [
  { valor: 'BAIXA', quando: 'Dúvidas, pedidos sem urgência' },
  { valor: 'MEDIA', quando: 'Atrapalha, mas dá para trabalhar' },
  { valor: 'ALTA', quando: 'Impede o seu trabalho' },
  { valor: 'CRITICA', quando: 'Afeta vários usuários ou setor parado' },
]

export function NovoChamadoPage() {
  const navigate = useNavigate()
  const toast = useToast()
  const queryClient = useQueryClient()
  const [titulo, setTitulo] = useState('')
  const [descricao, setDescricao] = useState('')
  const [categoria, setCategoria] = useState<Categoria | ''>('')
  const [prioridade, setPrioridade] = useState<Prioridade>('MEDIA')
  const [erros, setErros] = useState<Record<string, string>>({})

  const abrir = useMutation({
    mutationFn: chamadosApi.abrir,
    onSuccess: (chamado) => {
      queryClient.setQueryData(['chamado', chamado.id], chamado)
      queryClient.invalidateQueries({ queryKey: ['chamados'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard'] })
      toast.sucesso(`Chamado #${chamado.id} aberto com sucesso.`)
      navigate(`/chamados/${chamado.id}`)
    },
    onError: (err) => {
      if (err instanceof ApiError && Object.keys(err.erros).length) setErros(err.erros)
    },
  })

  function enviar(e: FormEvent) {
    e.preventDefault()
    const v: Record<string, string> = {}
    if (titulo.trim().length < 5) v.titulo = 'Use pelo menos 5 caracteres.'
    if (descricao.trim().length < 10) v.descricao = 'Descreva o problema com pelo menos 10 caracteres.'
    if (!categoria) v.categoria = 'Escolha uma categoria.'
    setErros(v)
    if (Object.keys(v).length || !categoria) return
    abrir.mutate({ titulo, descricao, categoria, prioridade })
  }

  const erroGeral = abrir.error && !(abrir.error instanceof ApiError && Object.keys(abrir.error.erros).length)

  return (
    <div className="pagina pagina-estreita">
      <Link to="/chamados" className="voltar">
        <ArrowLeft size={16} /> Voltar para chamados
      </Link>
      <header className="pagina-cabecalho">
        <div>
          <h1>Novo chamado</h1>
          <p className="texto-suave">Quanto mais detalhes, mais rápido conseguimos ajudar.</p>
        </div>
      </header>

      {erroGeral && <Alerta>{mensagemDeErro(abrir.error)}</Alerta>}

      <form className="cartao form" onSubmit={enviar} noValidate>
        <Campo label="Título" erro={erros.titulo} dica="Resuma o problema em uma frase.">
          {(p) => (
            <input
              {...p}
              maxLength={150}
              placeholder="Ex.: Impressora do 2º andar não imprime"
              value={titulo}
              onChange={(e) => setTitulo(e.target.value)}
              autoFocus
            />
          )}
        </Campo>

        <Campo label="Categoria" erro={erros.categoria}>
          {(p) => (
            <select {...p} value={categoria} onChange={(e) => setCategoria(e.target.value as Categoria)}>
              <option value="" disabled>
                Selecione…
              </option>
              {CATEGORIAS.map((c) => (
                <option key={c} value={c}>
                  {CATEGORIA_LABEL[c]}
                </option>
              ))}
            </select>
          )}
        </Campo>

        <fieldset className="campo">
          <legend>Prioridade</legend>
          <div className="opcoes-prioridade">
            {PRIORIDADES.map((p) => (
              <label key={p.valor} className={prioridade === p.valor ? 'opcao selecionada' : 'opcao'}>
                <input
                  type="radio"
                  name="prioridade"
                  value={p.valor}
                  checked={prioridade === p.valor}
                  onChange={() => setPrioridade(p.valor)}
                />
                <PrioridadeBadge prioridade={p.valor} />
                <span>{p.quando}</span>
                <small className="texto-suave">{PRIORIDADE_PRAZO[p.valor]}</small>
              </label>
            ))}
          </div>
        </fieldset>

        <Campo label="Descrição" erro={erros.descricao} dica={`${descricao.length}/5000 caracteres`}>
          {(p) => (
            <textarea
              {...p}
              rows={7}
              maxLength={5000}
              placeholder="O que aconteceu? Desde quando? Aparece alguma mensagem de erro? Já tentou algo?"
              value={descricao}
              onChange={(e) => setDescricao(e.target.value)}
            />
          )}
        </Campo>

        <div className="form-acoes">
          <Link to="/chamados" className="btn btn-secundario">
            Cancelar
          </Link>
          <button className="btn btn-primario" disabled={abrir.isPending}>
            <Send size={16} /> {abrir.isPending ? 'Enviando…' : 'Abrir chamado'}
          </button>
        </div>
      </form>
    </div>
  )
}
