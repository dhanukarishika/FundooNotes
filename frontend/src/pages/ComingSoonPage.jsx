import { ArrowLeft, Construction } from 'lucide-react'
import { Link, useLocation } from 'react-router-dom'

const pages = {
  '/notes': ['Your notes, your way.', 'Create, edit and explore notes in UC24.'],
  '/reminders': ['Keep what matters close.', 'Reminder management arrives in UC25.'],
  '/labels': ['Make sense of everything.', 'Label management arrives in UC25.'],
  '/archive': ['A place for later.', 'Archived notes arrive in UC25.'],
  '/trash': ['Nothing lost by accident.', 'Trash and restore controls arrive in UC25.'],
  '/login': ['Welcome back.', 'Sign-in screens arrive in UC23.'],
  '/register': ['Start something good.', 'Registration screens arrive in UC23.']
}

export default function ComingSoonPage() {
  const { pathname } = useLocation()
  const [title, description] = pages[pathname] || ['Page not found.', 'This route is not available.']
  return (
    <div className="placeholder-page">
      <div className="placeholder-icon"><Construction size={26} /></div>
      <span className="eyebrow">IN THE WORKS</span>
      <h1>{title}</h1>
      <p>{description}</p>
      <Link to="/" className="back-link"><ArrowLeft size={16} /> Back to home</Link>
    </div>
  )
}
