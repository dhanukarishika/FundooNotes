import { useCallback, useEffect, useState } from 'react'
import { Archive, Bell, CalendarClock, CheckCircle2, Clock, Pin, RotateCcw, Trash2 } from 'lucide-react'
import { Link, useLocation } from 'react-router-dom'
import {
  archiveNote, clearReminder, listArchived, listReminders, listTrash,
  permanentlyDeleteNote, restoreNote
} from '../api/organization.js'

const configurations = {
  '/archive': { title: 'Your archive', intro: 'Safely tucked away for later.', fetcher: listArchived, Icon: Archive },
  '/trash': { title: 'Trash', intro: 'Restore your notes or permanently remove them.', fetcher: listTrash, Icon: Trash2 },
  '/reminders': { title: 'Your reminders', intro: 'Upcoming things worth remembering.', fetcher: listReminders, Icon: Bell }
}

export default function OrganizationPage() {
  const { pathname } = useLocation()
  const config = configurations[pathname] || configurations['/archive']
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  const [pendingId, setPendingId] = useState(null)
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')

  const load = useCallback(async () => {
    setLoading(true)
    try {
      const response = await config.fetcher()
      setItems(Array.isArray(response) ? response : [])
      setError('')
    } catch (failure) {
      setError(failure.message || 'Could not load this page.')
    } finally {
      setLoading(false)
    }
  }, [config])

  useEffect(() => { load() }, [load])

  async function action(id, operation, success, destructive = false) {
    if (destructive && !window.confirm('Permanently delete this note? This cannot be undone.')) return
    setPendingId(id)
    setError('')
    setMessage('')
    try {
      await operation(id)
      setMessage(success)
      await load()
    } catch (failure) {
      setError(failure.message || 'The operation failed.')
    } finally {
      setPendingId(null)
    }
  }

  return <section className="organization-view">
    <div className="organization-header">
      <span className="eyebrow">FUNDOO NOTES</span>
      <div className="organization-icon"><config.Icon size={23}/></div>
      <h1>{config.title}</h1>
      <p>{config.intro}</p>
    </div>
    {error && <p role="alert" className="notes-error">{error}</p>}
    {message && <p role="status" className="notes-notice">{message}</p>}
    {loading ? <div className="notes-state">Loading…</div>
      : items.length === 0 ? <div className="notes-state">
        <CheckCircle2 size={30}/>
        <h2>Nothing here yet.</h2>
        <p>Any matching notes will appear here.</p>
        <Link className="secondary-button" to="/notes">Return to notes</Link>
      </div> : <div className="organization-list">{items.map(item => {
        const isReminder = pathname === '/reminders'
        const id = isReminder ? item.noteId : item.id
        return <article className="organization-card" key={id}>
          <div className="organization-info">
            <h2>{item.title}</h2>
            {isReminder ? <p className="reminder-date"><Clock size={15}/>
              {new Date(item.reminderAt).toLocaleString()}</p>
              : <p>{item.description || 'No description'}</p>}
          </div>
          <div className="organization-actions">
            {pathname === '/archive' && <button disabled={pendingId === id}
              onClick={() => action(id, n => archiveNote(n, false), 'Note unarchived.')}>
              <RotateCcw size={16}/> Unarchive</button>}
            {pathname === '/trash' && <>
              <button disabled={pendingId === id}
                onClick={() => action(id, restoreNote, 'Note restored.')}>
                <RotateCcw size={16}/> Restore</button>
              <button className="danger-action" disabled={pendingId === id}
                onClick={() => action(id, permanentlyDeleteNote, 'Note permanently deleted.', true)}>
                <Trash2 size={16}/> Delete forever</button>
            </>}
            {isReminder && <button disabled={pendingId === id}
              onClick={() => action(id, clearReminder, 'Reminder removed.')}>
              <CalendarClock size={16}/> Clear reminder</button>}
          </div>
        </article>
      })}</div>}
  </section>
}
