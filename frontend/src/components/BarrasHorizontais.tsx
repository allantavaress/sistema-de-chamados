import { Link } from 'react-router'

export interface Barra {
  rotulo: string
  valor: number
  link?: string
}

/**
 * Gráfico de barras horizontais de uma única série: uma cor só, valor na ponta da barra,
 * tooltip ao passar o mouse/focar e cada linha leva à lista filtrada.
 */
export function BarrasHorizontais({ barras, descricao }: { barras: Barra[]; descricao: string }) {
  const max = Math.max(1, ...barras.map((b) => b.valor))
  const total = barras.reduce((s, b) => s + b.valor, 0)

  return (
    <ul className="barras" aria-label={descricao}>
      {barras.map((b) => {
        const pct = total ? Math.round((b.valor / total) * 100) : 0
        const conteudo = (
          <>
            <span className="barras-rotulo">{b.rotulo}</span>
            <span className="barras-trilho">
              <span
                className="barras-barra"
                style={{ width: b.valor ? `max(4px, ${(b.valor / max) * 100}%)` : 0 }}
              />
              <span className="barras-valor">{b.valor}</span>
            </span>
            <span className="barras-tooltip" role="tooltip">
              <strong>{b.rotulo}</strong>
              {b.valor} chamado(s) · {pct}% do total
            </span>
          </>
        )
        return (
          <li key={b.rotulo}>
            {b.link ? (
              <Link to={b.link} className="barras-linha" aria-label={`${b.rotulo}: ${b.valor} (${pct}%)`}>
                {conteudo}
              </Link>
            ) : (
              <div className="barras-linha" tabIndex={0} aria-label={`${b.rotulo}: ${b.valor} (${pct}%)`}>
                {conteudo}
              </div>
            )}
          </li>
        )
      })}
    </ul>
  )
}
