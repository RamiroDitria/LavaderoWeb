import { Navigate, Route, Routes } from 'react-router-dom'
import { Layout } from './components/Layout'
import { LoginPage } from './features/auth/LoginPage'
import { RequireAuth } from './features/auth/RequireAuth'
import { HistorialPage } from './features/historial/HistorialPage'
import { TableroPage } from './features/ordenes/TableroPage'
import { ServiciosPage } from './features/servicios/ServiciosPage'
import { SugerenciasPage } from './features/sugerencias/SugerenciasPage'
import { UsuariosPage } from './features/usuarios/UsuariosPage'

function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route element={<RequireAuth />}>
        <Route element={<Layout />}>
          <Route path="/" element={<TableroPage />} />
          <Route path="/servicios" element={<ServiciosPage />} />
          <Route path="/historial" element={<HistorialPage />} />
          <Route path="/usuarios" element={<UsuariosPage />} />
          <Route path="/sugerencias" element={<SugerenciasPage />} />
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}

export default App
