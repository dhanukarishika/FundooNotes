import { apiRequest } from './client.js'

export function listNotes() {
  return apiRequest('/notes')
}

export function searchNotes(query) {
  if (typeof query !== 'string') throw new Error('Search query must be text')
  const term = query.trim()
  return term ? apiRequest(`/notes/search?q=${encodeURIComponent(term)}`) : listNotes()
}

export function getNote(id) {
  return apiRequest(`/notes/${encodeURIComponent(id)}`)
}

export function createNote({ title, description = '' }) {
  return apiRequest('/notes', {
    method: 'POST',
    body: JSON.stringify({ title, description })
  })
}

export function updateNote(id, { title, description = '' }) {
  return apiRequest(`/notes/${encodeURIComponent(id)}`, {
    method: 'PUT',
    body: JSON.stringify({ title, description })
  })
}

export function moveNoteToTrash(id) {
  return apiRequest(`/notes/${encodeURIComponent(id)}`, { method: 'DELETE' })
}
