import { afterEach, describe, expect, it, vi } from 'vitest'
import { clearAccessToken } from './client.js'
import { establishSession, loginAccount, registerAccount, logoutAccount } from './auth.js'

const jsonResponse = (data, status = 200) => ({
  status, ok: status >= 200 && status < 300,
  headers: new Headers({ 'content-type': 'application/json' }),
  json: async () => data
})

afterEach(() => { clearAccessToken(); vi.unstubAllGlobals() })

describe('account API', () => {
  it('registers against the existing user endpoint', async () => {
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({ id: 1 }, 201))
    vi.stubGlobal('fetch', fetchMock)
    await registerAccount({ firstName: 'Rishika', lastName: '', email: 'a@example.com', password: 'password123' })
    expect(fetchMock.mock.calls[0][0]).toContain('/users/register')
    expect(fetchMock.mock.calls[0][1].method).toBe('POST')
  })

  it('submits login credentials', async () => {
    const fetchMock = vi.fn().mockResolvedValue(jsonResponse({ token: 'jwt', tokenType: 'Bearer' }))
    vi.stubGlobal('fetch', fetchMock)
    await loginAccount({ email: 'a@example.com', password: 'password123' })
    expect(fetchMock.mock.calls[0][0]).toContain('/auth/login')
  })

  it('establishes a session then loads the account profile', async () => {
    const fetchMock = vi.fn()
      .mockResolvedValueOnce(jsonResponse({ token: 'jwt-test', tokenType: 'Bearer' }))
      .mockResolvedValueOnce(jsonResponse({ id: 12, email: 'a@example.com' }))
    vi.stubGlobal('fetch', fetchMock)
    const result = await establishSession({ email: 'a@example.com', password: 'password123' })
    expect(result.id).toBe(12)
    expect(fetchMock.mock.calls[1][1].headers.get('Authorization')).toBe('Bearer jwt-test')
  })

  it('rejects missing bearer token', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(jsonResponse({ message: 'ok' })))
    await expect(establishSession({ email: 'a@example.com', password: 'x' })).rejects.toThrow('valid bearer token')
  })

  it('clears token after a profile fetch fails', async () => {
    const fetchMock = vi.fn()
      .mockResolvedValueOnce(jsonResponse({ token: 'jwt-test', tokenType: 'Bearer' }))
      .mockResolvedValueOnce(jsonResponse({ message: 'Unauthorized' }, 401))
      .mockResolvedValueOnce(jsonResponse({ status: 'UP' }))
    vi.stubGlobal('fetch', fetchMock)
    await expect(establishSession({ email: 'a@example.com', password: 'x' })).rejects.toThrow()
    const { apiRequest } = await import('./client.js')
    await apiRequest('/system/health')
    expect(fetchMock.mock.calls[2][1].headers.get('Authorization')).toBeNull()
  })

  it('logout removes bearer header', async () => {
    const fetchMock = vi.fn()
      .mockResolvedValueOnce(jsonResponse({ token: 'jwt-test', tokenType: 'Bearer' }))
      .mockResolvedValueOnce(jsonResponse({ id: 1 }))
      .mockResolvedValueOnce(jsonResponse({ status: 'UP' }))
    vi.stubGlobal('fetch', fetchMock)
    await establishSession({ email: 'a@example.com', password: 'x' })
    logoutAccount()
    const { apiRequest } = await import('./client.js')
    await apiRequest('/system/health')
    expect(fetchMock.mock.calls[2][1].headers.get('Authorization')).toBeNull()
  })
})
