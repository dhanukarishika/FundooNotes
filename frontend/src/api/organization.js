import { apiRequest } from './client.js'

const noteId = id => encodeURIComponent(id)
const labelId = id => encodeURIComponent(id)

export const listArchived = () => apiRequest('/notes/archived')
export const listTrash = () => apiRequest('/notes/trash')
export const listReminders = () => apiRequest('/notes/reminders')
export const listLabels = () => apiRequest('/labels')
export const createLabel = name => apiRequest('/labels', {
  method: 'POST', body: JSON.stringify({ name })
})
export const renameLabel = (id, name) => apiRequest(`/labels/${labelId(id)}`, {
  method: 'PUT', body: JSON.stringify({ name })
})
export const deleteLabel = id => apiRequest(`/labels/${labelId(id)}`, { method: 'DELETE' })
export const listNotesForLabel = id => apiRequest(`/labels/${labelId(id)}/notes`)
export const attachLabel = (label, note) => apiRequest(
  `/labels/${labelId(label)}/notes/${noteId(note)}`, { method: 'POST' })
export const detachLabel = (label, note) => apiRequest(
  `/labels/${labelId(label)}/notes/${noteId(note)}`, { method: 'DELETE' })
export const pinNote = (id, pinned = true) => apiRequest(
  `/notes/${noteId(id)}/${pinned ? 'pin' : 'unpin'}`, { method: 'PATCH' })
export const archiveNote = (id, archived = true) => apiRequest(
  `/notes/${noteId(id)}/${archived ? 'archive' : 'unarchive'}`, { method: 'PATCH' })
export const restoreNote = id => apiRequest(`/notes/${noteId(id)}/restore`, { method: 'PATCH' })
export const permanentlyDeleteNote = id => apiRequest(
  `/notes/${noteId(id)}/permanent`, { method: 'DELETE' })
export const setReminder = (id, reminderAt) => apiRequest(`/notes/${noteId(id)}/reminder`, {
  method: 'PUT', body: JSON.stringify({ reminderAt })
})
export const clearReminder = id => apiRequest(`/notes/${noteId(id)}/reminder`, { method: 'DELETE' })
