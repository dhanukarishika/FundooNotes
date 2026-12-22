import { afterEach, describe, expect, it, vi } from 'vitest'
import { apiRequest, buildApiUrl, clearAccessToken, setAccessToken } from './client.js'

afterEach(() => {
  clearAccessToken()
  vi.unstubAllGlobals()
})

describe('API client', () => {
  it('builds relative URLs for the backend proxy', () => {
    expect(buildApiUrl('/system/health')).toContain('/system/health')
  })

  it('rejects invalid or protocol-relative paths', () => {
    expect(() => buildApiUrl('notes')).toThrow()
    expect(() => buildApiUrl('//external.example')).toThrow()
  })

  it('adds a bearer token only when one is available', async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      status: 200,
      ok: true,
      headers: new Headers({ 'content-type': 'application/json' }),
      json: async () => ({ status: 'UP' })
    })
    vi.stubGlobal('fetch', fetchMock)
    setAccessToken('test-token')
    expect(await apiRequest('/system/health')).toEqual({ status: 'UP' })
    const headers = fetchMock.mock.calls[0][1].headers
    expect(headers.get('Authorization')).toBe('Bearer test-token')
  })

  it('handles empty successful responses', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ status: 204, ok: true, headers: new Headers() }))
    expect(await apiRequest('/notes/10', { method: 'DELETE' })).toBeNull()
  })

  it('surfaces structured API errors', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({
      status: 401,
      ok: false,
      headers: new Headers({ 'content-type': 'application/json' }),
      json: async () => ({ message: 'Authentication required' })
    }))
    await expect(apiRequest('/notes')).rejects.toMatchObject({
      message: 'Authentication required',
      status: 401
    })
  })
})
