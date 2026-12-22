import { useCallback, useEffect, useState } from 'react'
import { Archive, Bell, Check, FileText, Loader2, Pencil, Pin, Plus, Search, StickyNote, Trash2, X } from 'lucide-react'
import { archiveNote, pinNote, setReminder } from '../api/organization.js'
import { createNote, listNotes, moveNoteToTrash, searchNotes, updateNote } from '../api/notes.js'
import { useAuth } from '../auth/AuthContext.jsx'

const EMPTY_DRAFT = { title: '', description: '' }

export default function NotesDashboard() {
  const { user } = useAuth()
  const [notes, setNotes] = useState([])
  const [query, setQuery] = useState('')
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [editing, setEditing] = useState(null)
  const [draft, setDraft] = useState(EMPTY_DRAFT)

  const load = useCallback(async (text = '') => {
    setLoading(true)
    setError('')
    try {
      const result = text.trim() ? await searchNotes(text) : await listNotes()
      setNotes(Array.isArray(result) ? result : [])
    } catch (failure) {
      setError(failure.message || 'Could not load your notes.')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { load() }, [load])

  function startNew() {
    setEditing('new')
    setDraft({ ...EMPTY_DRAFT })
    setError('')
    setNotice('')
  }

  function startEdit(note) {
    setEditing(note.id)
    setDraft({ title: note.title, description: note.description || '' })
    setError('')
    setNotice('')
  }

  async function save(event) {
    event.preventDefault()
    const title = draft.title.trim()
    if (!title) { setError('A note title is required.'); return }
    if (title.length > 255 || draft.description.length > 10000) {
      setError('Title must be at most 255 characters and description at most 10,000.')
      return
    }
    setSaving(true)
    setError('')
    try {
      if (editing === 'new') {
        await createNote({ title, description: draft.description })
        setNotice('Note created.')
      } else {
        await updateNote(editing, { title, description: draft.description })
        setNotice('Note saved.')
      }
      setEditing(null)
      setQuery('')
      await load()
    } catch (failure) {
      setError(failure.details?.message || failure.message || 'Could not save note.')
    } finally {
      setSaving(false)
    }
  }

  async function trash(note) {
    if (!window.confirm(`Move "${note.title}" to trash?`)) return
    setError('')
    setNotice('')
    try {
      await moveNoteToTrash(note.id)
      setNotice('Note moved to trash.')
      await load(query)
    } catch (failure) {
      setError(failure.message || 'Could not move note to trash.')
    }
  }

  async function changeState(note, operation, label) {
    setError('')
    setNotice('')
    try {
      await operation()
      setNotice(label)
      await load(query)
    } catch (failure) {
      setError(failure.message || 'Could not update note.')
    }
  }

  function scheduleReminder(note) {
    // datetime-local represents the device's timezone. toISOString converts to UTC.
    const input = window.prompt('Reminder date and time (YYYY-MM-DDTHH:mm)', '')
    if (input === null) return
    const when = new Date(input)
    if (!input.trim() || !Number.isFinite(when.getTime()) || when <= new Date()) {
      setError('Enter a valid future date and time such as 2027-01-05T14:30.')
      return
    }
    changeState(note, () => setReminder(note.id, when.toISOString()), 'Reminder scheduled.')
  }

  function submitSearch(event) {
    event.preventDefault()
    setNotice('')
    load(query)
  }

  return (
    <div className="notes-dashboard">
      <div className="notes-heading">
        <div>
          <span className="eyebrow">YOUR WORKSPACE</span>
          <h1>Hello, {user?.firstName || 'there'} <span className="wave">✳</span></h1>
          <p>A home for the thoughts worth keeping.</p>
        </div>
        <button className="primary-button notes-new" onClick={startNew}>
          <Plus size={18}/> New note
        </button>
      </div>

      <div className="notes-toolbar">
        <form className="notes-search" onSubmit={submitSearch} role="search">
          <Search size={19} aria-hidden="true"/>
          <input aria-label="Search notes" placeholder="Find a thought..." value={query}
            onChange={event => setQuery(event.target.value)} />
          <button type="submit">Search</button>
        </form>
        <span className="notes-counter">{notes.length} {notes.length === 1 ? 'note' : 'notes'}</span>
      </div>

      {error && <p className="notes-error" role="alert">{error}</p>}
      {notice && <p className="notes-notice" role="status">{notice}</p>}

      {editing !== null && (
        <div className="note-editor-overlay" role="presentation">
          <section role="dialog" aria-modal="true" aria-labelledby="note-editor-title" className="note-editor">
            <div className="note-editor-top">
              <h2 id="note-editor-title">{editing === 'new' ? 'A fresh thought' : 'Edit your note'}</h2>
              <button className="icon-action" aria-label="Close editor" onClick={() => setEditing(null)}><X size={20}/></button>
            </div>
            <form onSubmit={save}>
              <label htmlFor="note-title">Title</label>
              <input id="note-title" required maxLength={255} autoFocus placeholder="What’s on your mind?"
                value={draft.title} onChange={event => setDraft(d => ({ ...d, title: event.target.value }))}/>
              <label htmlFor="note-body">Description</label>
              <textarea id="note-body" maxLength={10000} rows={8}
                placeholder="Start writing..." value={draft.description}
                onChange={event => setDraft(d => ({ ...d, description: event.target.value }))}/>
              <div className="note-editor-actions">
                <button type="button" className="secondary-button" onClick={() => setEditing(null)}>Cancel</button>
                <button type="submit" className="primary-button" disabled={saving}>
                  {saving ? <Loader2 size={17}/> : <Check size={17}/>}
                  {saving ? 'Saving...' : 'Save note'}
                </button>
              </div>
            </form>
          </section>
        </div>
      )}

      {loading ? (
        <div className="notes-state"><Loader2 size={28}/><p>Loading your notes…</p></div>
      ) : notes.length === 0 ? (
        <div className="notes-state empty-notes">
          <div className="empty-icon"><StickyNote size={31}/></div>
          <h2>{query.trim() ? 'No notes found.' : 'Every great idea starts somewhere.'}</h2>
          <p>{query.trim() ? 'Try a different search or clear your search.' :
            'Create your first note and make this space your own.'}</p>
          {query.trim() ? <button className="secondary-button" onClick={() => { setQuery(''); load() }}>Clear search</button>
            : <button className="primary-button" onClick={startNew}><Plus size={17}/> Create a note</button>}
        </div>
      ) : (
        <section className="notes-grid" aria-label="My notes">
          {notes.map((note, i) => (
            <article className={`note-tile note-tone-${i % 4}`} key={note.id}>
              <div className="note-tile-top">
                <span className="note-tile-icon"><FileText size={18}/></span>
                <div className="note-tile-actions">
                  <button className="icon-action" aria-label={`${note.pinned ? 'Unpin' : 'Pin'} ${note.title}`}
                    title={note.pinned ? 'Unpin note' : 'Pin note'}
                    onClick={() => changeState(note, () => pinNote(note.id, !note.pinned),
                      note.pinned ? 'Note unpinned.' : 'Note pinned.')}><Pin size={17}/></button>
                  <button className="icon-action" aria-label={`Archive ${note.title}`}
                    title="Archive note"
                    onClick={() => changeState(note, () => archiveNote(note.id), 'Note archived.')}><Archive size={17}/></button>
                  <button className="icon-action" aria-label={`Remind me about ${note.title}`}
                    title="Set reminder" onClick={() => scheduleReminder(note)}><Bell size={17}/></button>
                  <button className="icon-action" aria-label={`Edit ${note.title}`} onClick={() => startEdit(note)}><Pencil size={17}/></button>
                  <button className="icon-action danger-action" aria-label={`Move ${note.title} to trash`} onClick={() => trash(note)}><Trash2 size={17}/></button>
                </div>
              </div>
              <h2>{note.pinned ? '📌 ' : ''}{note.title}</h2>
              <p className="note-content">{note.description || 'No description'}</p>
              <div className="note-tile-foot">
                {note.updatedAt ? new Date(note.updatedAt + (note.updatedAt.endsWith('Z') ? '' : 'Z'))
                  .toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' }) : 'Your note'}
              </div>
            </article>
          ))}
        </section>
      )}
    </div>
  )
}
