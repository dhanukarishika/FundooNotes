import { afterEach, describe, expect, it, vi } from 'vitest'
import {
  listArchived, listTrash, listReminders, createLabel, listLabels, renameLabel, deleteLabel,
  listNotesForLabel, attachLabel, detachLabel, pinNote, archiveNote,
  restoreNote, permanentlyDeleteNote, setReminder, clearReminder
} from './organization.js'
import { clearAccessToken } from './client.js'

const result = (data = {}) => ({
  status: 200, ok: true,
  headers: new Headers({ 'content-type': 'application/json' }),
  json: async () => data
})
afterEach(() => { clearAccessToken(); vi.unstubAllGlobals() })
const setup = () => {
  const mock = vi.fn().mockImplementation(async () => result([]))
  vi.stubGlobal('fetch', mock)
  return mock
}

describe('note organization API', () => {
  it('loads archived, trashed, and upcoming reminder notes', async () => {
    const mock = setup()
    await listArchived(); await listTrash(); await listReminders()
    expect(mock.mock.calls.map(call => call[0])).toEqual([
      '/api/notes/archived', '/api/notes/trash', '/api/notes/reminders'
    ])
  })

  it('creates, renames, and deletes a label', async () => {
    const mock = setup()
    await createLabel('Work')
    await renameLabel(7, 'Projects')
    await deleteLabel(7)
    expect(mock.mock.calls.map(call => call[1].method)).toEqual(['POST', 'PUT', 'DELETE'])
    expect(JSON.parse(mock.mock.calls[0][1].body).name).toBe('Work')
  })

  it('lists labels and their notes', async () => {
    const mock = setup()
    await listLabels(); await listNotesForLabel(2)
    expect(mock.mock.calls.map(call => call[0])).toEqual(['/api/labels', '/api/labels/2/notes'])
  })

  it('attaches and removes labels from notes', async () => {
    const mock = setup()
    await attachLabel(2, 4); await detachLabel(2, 4)
    expect(mock.mock.calls.map(call => call[0])).toEqual([
      '/api/labels/2/notes/4', '/api/labels/2/notes/4'
    ])
    expect(mock.mock.calls.map(call => call[1].method)).toEqual(['POST', 'DELETE'])
  })

  it('pins and unpins notes', async () => {
    const mock = setup()
    await pinNote(8); await pinNote(8, false)
    expect(mock.mock.calls.map(call => call[0])).toEqual(['/api/notes/8/pin', '/api/notes/8/unpin'])
  })

  it('archives and unarchives notes', async () => {
    const mock = setup()
    await archiveNote(8); await archiveNote(8, false)
    expect(mock.mock.calls.map(call => call[0])).toEqual(['/api/notes/8/archive', '/api/notes/8/unarchive'])
  })

  it('restores and permanently deletes trash', async () => {
    const mock = setup()
    await restoreNote(4); await permanentlyDeleteNote(4)
    expect(mock.mock.calls.map(call => call[1].method)).toEqual(['PATCH', 'DELETE'])
  })

  it('sets and clears reminders with ISO UTC time', async () => {
    const mock = setup()
    await setReminder(3, '2027-01-02T12:00:00.000Z'); await clearReminder(3)
    expect(JSON.parse(mock.mock.calls[0][1].body).reminderAt)
      .toBe('2027-01-02T12:00:00.000Z')
    expect(mock.mock.calls[1][1].method).toBe('DELETE')
  })
})
