import { Route, Routes } from 'react-router-dom'
import AppShell from './components/AppShell.jsx'
import HomePage from './pages/HomePage.jsx'
import ComingSoonPage from './pages/ComingSoonPage.jsx'

export default function App() {
  return (
    <Routes>
      <Route element={<AppShell />}>
        <Route path="/" element={<HomePage />} />
        {['notes', 'reminders', 'labels', 'archive', 'trash', 'login', 'register', '*'].map(path =>
          <Route key={path} path={path} element={<ComingSoonPage />} />
        )}
      </Route>
    </Routes>
  )
}
