import { Compass } from 'lucide-react'
import { Link, Route, Routes } from 'react-router'
import { RotaProtegida, SomenteVisitante } from './auth/RotaProtegida'
import { Layout } from './components/Layout'
import { EstadoVazio } from './components/ui'
import { CadastroPage } from './pages/CadastroPage'
import { ChamadoPage } from './pages/ChamadoPage'
import { ChamadosPage } from './pages/ChamadosPage'
import { LoginPage } from './pages/LoginPage'
import { NovoChamadoPage } from './pages/NovoChamadoPage'
import { PainelPage } from './pages/PainelPage'
import { PerfilPage } from './pages/PerfilPage'
import { UsuariosPage } from './pages/UsuariosPage'

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<SomenteVisitante><LoginPage /></SomenteVisitante>} />
      <Route path="/cadastro" element={<SomenteVisitante><CadastroPage /></SomenteVisitante>} />

      <Route element={<RotaProtegida><Layout /></RotaProtegida>}>
        <Route index element={<PainelPage />} />
        <Route path="chamados" element={<ChamadosPage />} />
        <Route path="chamados/novo" element={<NovoChamadoPage />} />
        <Route path="chamados/:id" element={<ChamadoPage />} />
        <Route path="perfil" element={<PerfilPage />} />
        <Route path="usuarios" element={<RotaProtegida perfis={['ADMIN']}><UsuariosPage /></RotaProtegida>} />
        <Route
          path="*"
          element={
            <div className="pagina">
              <EstadoVazio icone={<Compass size={28} />} titulo="Página não encontrada">
                <Link to="/">Voltar ao painel</Link>
              </EstadoVazio>
            </div>
          }
        />
      </Route>
    </Routes>
  )
}
