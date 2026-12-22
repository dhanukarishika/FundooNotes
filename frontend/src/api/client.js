const API_BASE = (import.meta.env?.VITE_API_BASE_URL ?? '/api').replace(/\/$/, '')
let accessToken = null

// Tokens stay in memory. Persistence and refresh behavior belong to UC23.
export function setAccessToken(token) {
  accessToken = typeof token === 'string' && token.trim() ? token : null
}

export function clearAccessToken() {
  accessToken = null
}

export function buildApiUrl(path) {
  if (typeof path !== 'string' || !path.startsWith('/') || path.startsWith('//')) {
    throw new Error('API path must start with a single slash')
  }
  return `${API_BASE}${path}`
}

export async function apiRequest(path, options = {}) {
  const headers = new Headers(options.headers || {})
  if (options.body != null && !(options.body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }
  if (accessToken) headers.set('Authorization', `Bearer ${accessToken}`)
  const response = await fetch(buildApiUrl(path), { ...options, headers })
  if (response.status === 204) return null
  const isJson = (response.headers.get('content-type') || '').includes('application/json')
  const data = isJson ? await response.json() : await response.text()
  if (!response.ok) {
    const error = new Error(data?.message || `Request failed (${response.status})`)
    error.status = response.status
    error.details = data
    throw error
  }
  return data
}
