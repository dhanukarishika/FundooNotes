import { apiRequest, clearAccessToken, setAccessToken } from './client.js'

export function registerAccount({ firstName, lastName, email, password }) {
  return apiRequest('/users/register', {
    method: 'POST',
    body: JSON.stringify({ firstName, lastName, email, password })
  })
}

export function loginAccount({ email, password }) {
  return apiRequest('/auth/login', {
    method: 'POST',
    body: JSON.stringify({ email, password })
  })
}

export async function establishSession(credentials) {
  const result = await loginAccount(credentials)
  if (!result?.token || result.tokenType?.toLowerCase() !== 'bearer') {
    throw new Error('Login did not return a valid bearer token')
  }
  setAccessToken(result.token)
  try {
    return await apiRequest('/auth/me')
  } catch (error) {
    clearAccessToken()
    throw error
  }
}

export function logoutAccount() {
  clearAccessToken()
}
