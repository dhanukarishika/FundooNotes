import { Route, Routes } from 'react-router-dom'
import AppShell from './components/AppShell.jsx'
import RequireAuth from './components/RequireAuth.jsx'
import { AuthProvider } from './auth/AuthContext.jsx'
import HomePage from './pages/HomePage.jsx'
import AuthPage from './pages/AuthPage.jsx'
import ComingSoonPage from './pages/ComingSoonPage.jsx'
import NotesDashboard from './pages/NotesDashboard.jsx'
import OrganizationPage from './pages/OrganizationPage.jsx'
import LabelsPage from './pages/LabelsPage.jsx'

export default function App() {
  return (
    <AuthProvider>
      <Routes>
        <Route element={<AppShell />}>
          <Route path="/" element={<HomePage />} />
          <Route path="/login" element={<AuthPage mode="login" />} />
          <Route path="/register" element={<AuthPage mode="register" />} />
          <Route element={<RequireAuth />}>
            <Route path="notes" element={<NotesDashboard />} />
            <Route path="reminders" element={<OrganizationPage />} />
            <Route path="archive" element={<OrganizationPage />} />
            <Route path="trash" element={<OrganizationPage />} />
            <Route path="labels" element={<LabelsPage />} />
          </Route>
          <Route path="*" element={<ComingSoonPage />} />
        </Route>
      </Routes>
    </AuthProvider>
  )
}
