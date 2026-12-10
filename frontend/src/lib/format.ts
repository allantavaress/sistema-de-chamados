import type { Categoria, Perfil, Prioridade, Status } from '../api/types'

export const STATUS_LABEL: Record<Status, string> = {
  ABERTO: 'Aberto',
  EM_ANDAMENTO: 'Em andamento',
  AGUARDANDO_CLIENTE: 'Aguardando cliente',
  RESOLVIDO: 'Resolvido',
  FECHADO: 'Fechado',
  CANCELADO: 'Cancelado',
}
export const STATUS_ORDEM: Status[] = [
  'ABERTO',
  'EM_ANDAMENTO',
  'AGUARDANDO_CLIENTE',
  'RESOLVIDO',
  'FECHADO',
  'CANCELADO',
]
export const STATUS_ATIVOS: Status[] = ['ABERTO', 'EM_ANDAMENTO', 'AGUARDANDO_CLIENTE']

export const PRIORIDADE_LABEL: Record<Prioridade, string> = {
  BAIXA: 'Baixa',
  MEDIA: 'Média',
  ALTA: 'Alta',
  CRITICA: 'Crítica',
}
export const PRIORIDADE_ORDEM: Prioridade[] = ['CRITICA', 'ALTA', 'MEDIA', 'BAIXA']
export const PRIORIDADE_PRAZO: Record<Prioridade, string> = {
  BAIXA: 'Resolver em até 72 h',
  MEDIA: 'Resolver em até 24 h',
  ALTA: 'Resolver em até 8 h',
  CRITICA: 'Resolver em até 4 h',
}

export const CATEGORIA_LABEL: Record<Categoria, string> = {
  HARDWARE: 'Hardware',
  SOFTWARE: 'Software',
  REDE: 'Rede / Internet',
  ACESSO: 'Acessos e permissões',
  EMAIL: 'E-mail',
  IMPRESSORA: 'Impressora',
  OUTROS: 'Outros',
}
export const CATEGORIAS = Object.keys(CATEGORIA_LABEL) as Categoria[]

export const PERFIL_LABEL: Record<Perfil, string> = {
  CLIENTE: 'Cliente',
  TECNICO: 'Técnico',
  ADMIN: 'Administrador',
}

/** Aplica a máscara 000.000.000-00 enquanto o usuário digita. */
export function mascararCpf(valor: string): string {
  const d = valor.replace(/\D/g, '').slice(0, 11)
  return d
    .replace(/^(\d{3})(\d)/, '$1.$2')
    .replace(/^(\d{3})\.(\d{3})(\d)/, '$1.$2.$3')
    .replace(/\.(\d{3})(\d{1,2})$/, '.$1-$2')
}

export function cpfValido(valor: string): boolean {
  const d = valor.replace(/\D/g, '')
  if (d.length !== 11 || /^(\d)\1{10}$/.test(d)) return false
  const dv = (n: number) => {
    let soma = 0
    for (let i = 0; i < n; i++) soma += Number(d[i]) * (n + 1 - i)
    const resto = soma % 11
    return resto < 2 ? 0 : 11 - resto
  }
  return dv(9) === Number(d[9]) && dv(10) === Number(d[10])
}

export const SENHA_REGRA = /^(?=.*[A-Za-z])(?=.*\d).{8,72}$/
export const SENHA_DICA = 'Mínimo de 8 caracteres, com letras e números.'

const dataHoraFmt = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' })
const relativoFmt = new Intl.RelativeTimeFormat('pt-BR', { numeric: 'auto' })

export function dataHora(iso: string): string {
  return dataHoraFmt.format(new Date(iso))
}

export function relativo(iso: string, agora = Date.now()): string {
  const seg = Math.round((new Date(iso).getTime() - agora) / 1000)
  const abs = Math.abs(seg)
  if (abs < 60) return 'agora mesmo'
  if (abs < 3600) return relativoFmt.format(Math.round(seg / 60), 'minute')
  if (abs < 86400) return relativoFmt.format(Math.round(seg / 3600), 'hour')
  if (abs < 86400 * 30) return relativoFmt.format(Math.round(seg / 86400), 'day')
  return dataHoraFmt.format(new Date(iso))
}

export function duracao(horas: number): string {
  if (horas < 1) return `${Math.max(1, Math.round(horas * 60))} min`
  if (horas < 48) return `${horas.toFixed(1).replace('.', ',').replace(',0', '')} h`
  return `${(horas / 24).toFixed(1).replace('.', ',').replace(',0', '')} dias`
}

/** "vence em 3 horas" / "atrasado há 2 horas" */
export function textoPrazo(prazoIso: string, atrasado: boolean): string {
  const r = relativo(prazoIso)
  if (atrasado) return `Atrasado · venceu ${r}`
  return `Vence ${r}`
}

export function iniciais(nome: string): string {
  const partes = nome.trim().split(/\s+/)
  return ((partes[0]?.[0] ?? '') + (partes.length > 1 ? partes[partes.length - 1][0] : '')).toUpperCase()
}
