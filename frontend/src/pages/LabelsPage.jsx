import { useCallback, useEffect, useState } from 'react'
import { Check, Pencil, Plus, Tags, Trash2, X } from 'lucide-react'
import {
  attachLabel, createLabel, deleteLabel, detachLabel, listLabels, listNotesForLabel, renameLabel
} from '../api/organization.js'
import { listNotes } from '../api/notes.js'

export default function LabelsPage() {
  const [labels, setLabels] = useState([])
  const [selected, setSelected] = useState(null)
  const [labelNotes, setLabelNotes] = useState([])
  const [availableNotes, setAvailableNotes] = useState([])
  const [name, setName] = useState('')
  const [renaming, setRenaming] = useState(null)
  const [renameValue, setRenameValue] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  const reload = useCallback(async () => {
    const [nextLabels, nextNotes] = await Promise.all([listLabels(), listNotes()])
    setLabels(nextLabels)
    setAvailableNotes(nextNotes)
  }, [])

  const reloadSelected = useCallback(async id => {
    if (id == null) return
    setLabelNotes(await listNotesForLabel(id))
  }, [])

  useEffect(() => {
    let active = true
    Promise.all([listLabels(), listNotes()]).then(([nextLabels, nextNotes]) => {
      if (active) { setLabels(nextLabels); setAvailableNotes(nextNotes) }
    }).catch(err => { if (active) setError(err.message) })
    return () => { active = false }
  }, [])

  async function run(task, message) {
    setBusy(true)
    setError('')
    setNotice('')
    try {
      await task()
      await reload()
      if (selected != null) await reloadSelected(selected)
      setNotice(message)
    } catch (err) {
      setError(err.message || 'Could not update labels.')
    } finally {
      setBusy(false)
    }
  }

  async function addLabel(event) {
    event.preventDefault()
    const trimmed = name.trim()
    if (!trimmed || trimmed.length > 100) { setError('Enter a label name (max 100 characters).'); return }
    await run(() => createLabel(trimmed), 'Label created.')
    setName('')
  }

  async function selectLabel(id) {
    setSelected(id)
    setLabelNotes([])
    setError('')
    try { await reloadSelected(id) }
    catch (failure) { setError(failure.message) }
  }

  const linkedIds = new Set(labelNotes.map(note => note.id))
  const attachable = availableNotes.filter(note => !linkedIds.has(note.id))

  return <section className="organization-view">
    <div className="organization-header"><span className="eyebrow">ORGANIZE YOUR IDEAS</span>
      <div className="organization-icon"><Tags size={23}/></div>
      <h1>Labels</h1><p>Group related thoughts without losing them.</p></div>
    {error && <p className="notes-error" role="alert">{error}</p>}
    {notice && <p className="notes-notice" role="status">{notice}</p>}
    <form className="label-create" onSubmit={addLabel}>
      <input aria-label="New label name" placeholder="New label name" maxLength={100}
        value={name} onChange={event => setName(event.target.value)}/>
      <button className="primary-button" disabled={busy} type="submit"><Plus size={16}/> Add label</button>
    </form>
    <div className="labels-layout">
      <div className="label-list">{labels.map(label => <article
        key={label.id} className={`label-row ${selected === label.id ? 'selected' : ''}`}>
        {renaming === label.id ? <form className="label-rename" onSubmit={event => {
          event.preventDefault()
          run(() => renameLabel(label.id, renameValue.trim()), 'Label renamed.')
            .then(() => setRenaming(null))
        }}>
          <input aria-label="Rename label" maxLength={100} required value={renameValue}
            onChange={e => setRenameValue(e.target.value)}/>
          <button type="submit" disabled={busy} aria-label="Save label"><Check size={17}/></button>
          <button type="button" onClick={() => setRenaming(null)} aria-label="Cancel rename"><X size={17}/></button>
        </form> : <>
          <button className="label-select" onClick={() => selectLabel(label.id)}>
            <Tags size={17}/>{label.name}</button>
          <button aria-label={`Rename ${label.name}`} onClick={() => {
            setRenaming(label.id); setRenameValue(label.name)
          }}><Pencil size={16}/></button>
          <button aria-label={`Delete ${label.name}`} disabled={busy}
            onClick={() => { if (window.confirm(`Delete the label "${label.name}"?`)) {
              run(() => deleteLabel(label.id), 'Label deleted.').then(() => {
                if (selected === label.id) { setSelected(null); setLabelNotes([]) }
              })
            } }}><Trash2 size={16}/></button>
        </>}
      </article>)}
      {labels.length === 0 && <p className="labels-empty">No labels yet. Create one above.</p>}</div>
      <div className="label-detail">
        {selected == null ? <p>Select a label to see its notes.</p> : <>
          <h2>Notes in this label</h2>
          {labelNotes.length === 0 && <p>There are no notes in this label yet.</p>}
          {labelNotes.map(note => <div className="label-note" key={note.id}>
            <span>{note.title}</span>
            <button disabled={busy} onClick={() => run(
              () => detachLabel(selected, note.id), 'Label removed from note.')}>Remove</button>
          </div>)}
          <h3>Attach a note</h3>
          <div className="label-attach-list">{attachable.map(note =>
            <button key={note.id} disabled={busy} onClick={() => run(
              () => attachLabel(selected, note.id), 'Label attached.')}>
              <Plus size={15}/>{note.title}</button>)}
          {attachable.length === 0 && <p>No more active notes to attach.</p>}</div>
        </>}
      </div>
    </div>
  </section>
}
