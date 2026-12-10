import { Headset, LayoutDashboard, ListChecks, LogOut, Menu, Plus, UserRound, Users, X } from 'lucide-react'
import { useState } from 'react'
import { NavLink, Outlet } from 'react-router'
import { useAuth } from '../auth/AuthContext'
import { PERFIL_LABEL } from '../lib/format'
import { Avatar } from './ui'

export function Layout() {
  const { usuario, isAdmin, logout } = useAuth()
  const [menuAberto, setMenuAberto] = useState(false)

  if (!usuario) return null

  return (
    <div className="app">
      <header className="topbar-mobile">
        <button className="icon-btn" onClick={() => setMenuAberto(true)} aria-label="Abrir menu">
          <Menu size={22} />
        </button>
        <Marca />
      </header>

      {/* No celular, fecha o menu ao escolher um link */}
      <aside
        className={menuAberto ? 'sidebar aberta' : 'sidebar'}
        onClick={(e) => {
          if ((e.target as HTMLElement).closest('a')) setMenuAberto(false)
        }}
      >
        <div className="sidebar-topo">
          <Marca />
          <button className="icon-btn so-mobile" onClick={() => setMenuAberto(false)} aria-label="Fechar menu">
            <X size={20} />
          </button>
        </div>

        <NavLink to="/chamados/novo" className="btn btn-primario btn-bloco">
          <Plus size={18} /> Novo chamado
        </NavLink>

        <nav className="nav">
          <NavLink to="/" end>
            <LayoutDashboard size={18} /> Painel
          </NavLink>
          <NavLink to="/chamados" end>
            <ListChecks size={18} /> Chamados
          </NavLink>
          {isAdmin && (
            <NavLink to="/usuarios">
              <Users size={18} /> Usuários
            </NavLink>
          )}
          <NavLink to="/perfil">
            <UserRound size={18} /> Meu perfil
          </NavLink>
        </nav>

        <div className="sidebar-usuario">
          <Avatar nome={usuario.nome} tamanho={36} />
          <div className="sidebar-usuario-info">
            <strong>{usuario.nome}</strong>
            <small>{PERFIL_LABEL[usuario.perfil]}</small>
          </div>
          <button className="icon-btn" onClick={() => logout()} aria-label="Sair" title="Sair">
            <LogOut size={18} />
          </button>
        </div>
      </aside>
      {menuAberto && <div className="sidebar-fundo" onClick={() => setMenuAberto(false)} />}

      <main className="conteudo">
        <Outlet />
      </main>
    </div>
  )
}

export function Marca() {
  return (
    <div className="marca">
      <span className="marca-icone">
        <Headset size={18} />
      </span>
      <span>Central de Chamados</span>
    </div>
  )
}
