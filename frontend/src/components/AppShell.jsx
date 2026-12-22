import { NavLink, Link, Outlet } from 'react-router-dom'
import { Archive, Bell, Lightbulb, LogOut, Search, Tags, Trash2, UserRound } from 'lucide-react'
import { useAuth } from '../auth/AuthContext.jsx'

const links = [
  { to: '/notes', label: 'Notes', Icon: Lightbulb },
  { to: '/reminders', label: 'Reminders', Icon: Bell },
  { to: '/labels', label: 'Labels', Icon: Tags },
  { to: '/archive', label: 'Archive', Icon: Archive },
  { to: '/trash', label: 'Trash', Icon: Trash2 }
]

export default function AppShell() {
  const { user, logout } = useAuth()
  return (
    <div className="shell">
      <header className="topbar">
        <Link className="brand" to="/" aria-label="Fundoo Notes home">
          <span className="brand-icon"><Lightbulb size={22} strokeWidth={2.2} /></span>
          <span>fundoo<span className="brand-strong">notes</span></span>
        </Link>
        <div className="search-shell" aria-label="Search coming soon">
          <Search size={18} />
          <span>Search your notes</span>
          <kbd>Coming soon</kbd>
        </div>
        <div className="auth-topbar">
          {user ? <><span className="signed-user"><UserRound size={16} />{user.firstName}</span>
            <button onClick={logout} className="topbar-action"><LogOut size={16} /> Sign out</button></>
            : <><Link to="/login" className="topbar-action">Sign in</Link>
              <Link to="/register" className="topbar-register">Get started</Link></>}
        </div>
      </header>
      <div className="app-layout">
        <aside className="sidebar" aria-label="Main navigation">
          <div className="sidebar-label">WORKSPACE</div>
          <nav>
            {links.map(({ to, label, Icon }) =>
              <NavLink key={to} to={to} className={({ isActive }) =>
                `nav-link${isActive ? ' active' : ''}`}>
                <Icon size={19} />
                <span>{label}</span>
              </NavLink>
            )}
          </nav>
          <div className="sidebar-bottom">
            <span className="badge-beta">EARLY ACCESS</span>
            <p>A calmer place to collect your thoughts.</p>
          </div>
        </aside>
        <main id="main-content" className="main-content"><Outlet /></main>
      </div>
    </div>
  )
}
