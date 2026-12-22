import { Navigate, Route, Routes } from 'react-router-dom'
import { Layout } from './components/Layout'
import { LoginPage } from './features/auth/LoginPage'
import { RequireAuth } from './features/auth/RequireAuth'
import { ConfiguracionPage } from './features/configuracion/ConfiguracionPage'
import { HistorialPage } from './features/historial/HistorialPage'
import { TableroPage } from './features/ordenes/TableroPage'
import { IngresoPublicoPage } from './features/publico/IngresoPublicoPage'
import { ReportesPage } from './features/reportes/ReportesPage'
import { ServiciosPage } from './features/servicios/ServiciosPage'
import { SugerenciasPage } from './features/sugerencias/SugerenciasPage'
import { UsuariosPage } from './features/usuarios/UsuariosPage'

function App() {
  return (
    <Routes>
      {/* Público: el cliente del lavadero entra por el QR, sin cuenta ni login. */}
      <Route path="/r/:slug" element={<IngresoPublicoPage />} />

      <Route path="/login" element={<LoginPage />} />
      <Route element={<RequireAuth />}>
        <Route element={<Layout />}>
          <Route path="/" element={<TableroPage />} />
          <Route path="/servicios" element={<ServiciosPage />} />
          <Route path="/historial" element={<HistorialPage />} />
          <Route path="/reportes" element={<ReportesPage />} />
          <Route path="/usuarios" element={<UsuariosPage />} />
          <Route path="/sugerencias" element={<SugerenciasPage />} />
          <Route path="/configuracion" element={<ConfiguracionPage />} />
        </Route>
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}

export default App
