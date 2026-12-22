import { afterEach, describe, expect, it, vi } from 'vitest'
import { createNote, getNote, listNotes, moveNoteToTrash, searchNotes, updateNote } from './notes.js'
import { clearAccessToken } from './client.js'

const success = (body = {}) => ({
  ok: true,
  status: 200,
  headers: new Headers({ 'content-type': 'application/json' }),
  json: async () => body
})

afterEach(() => { clearAccessToken(); vi.unstubAllGlobals() })

describe('notes API', () => {
  it('loads only the current users notes using the server API', async () => {
    const fetchMock = vi.fn().mockResolvedValue(success([{ id: 1, title: 'Hello' }]))
    vi.stubGlobal('fetch', fetchMock)
    expect(await listNotes()).toHaveLength(1)
    expect(fetchMock.mock.calls[0][0]).toMatch(/\/api\/notes$/)
  })

  it('encodes search terms and uses list endpoint for blanks', async () => {
    const mock = vi.fn().mockResolvedValue(success([]))
    vi.stubGlobal('fetch', mock)
    await searchNotes('spring & java')
    expect(mock.mock.calls[0][0]).toContain('q=spring%20%26%20java')
    await searchNotes('  ')
    expect(mock.mock.calls[1][0]).toMatch(/\/api\/notes$/)
  })

  it('creates notes with a JSON request', async () => {
    const mock = vi.fn().mockResolvedValue(success({ id: 2 }))
    vi.stubGlobal('fetch', mock)
    await createNote({ title: 'Idea', description: 'More' })
    expect(mock.mock.calls[0][1].method).toBe('POST')
    expect(JSON.parse(mock.mock.calls[0][1].body)).toEqual({ title: 'Idea', description: 'More' })
  })

  it('updates existing notes with PUT', async () => {
    const mock = vi.fn().mockResolvedValue(success({ title: 'Updated' }))
    vi.stubGlobal('fetch', mock)
    await updateNote(3, { title: 'Updated', description: '' })
    expect(mock.mock.calls[0][0]).toContain('/notes/3')
    expect(mock.mock.calls[0][1].method).toBe('PUT')
  })

  it('reads a single note from its own endpoint', async () => {
    const mock = vi.fn().mockResolvedValue(success({ id: 7 }))
    vi.stubGlobal('fetch', mock)
    expect((await getNote(7)).id).toBe(7)
  })

  it('deleting a note moves it to trash', async () => {
    const mock = vi.fn().mockResolvedValue({ ok: true, status: 204, headers: new Headers() })
    vi.stubGlobal('fetch', mock)
    expect(await moveNoteToTrash(6)).toBeNull()
    expect(mock.mock.calls[0][1].method).toBe('DELETE')
    expect(mock.mock.calls[0][0]).toContain('/notes/6')
  })

  it('rejects non-string searches', async () => {
    await expect(searchNotes(null)).rejects.toThrow('must be text')
  })
})
