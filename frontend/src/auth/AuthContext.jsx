import { createContext, useContext, useMemo, useState } from 'react'
import { establishSession, logoutAccount, registerAccount } from '../api/auth.js'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [busy, setBusy] = useState(false)

  async function login(credentials) {
    setBusy(true)
    try {
      const profile = await establishSession(credentials)
      setUser(profile)
      return profile
    } finally {
      setBusy(false)
    }
  }

  async function register(details) {
    setBusy(true)
    try {
      await registerAccount(details)
      const profile = await establishSession({
        email: details.email, password: details.password
      })
      setUser(profile)
      return profile
    } finally {
      setBusy(false)
    }
  }

  function logout() {
    logoutAccount()
    setUser(null)
  }

  const value = useMemo(() => ({ user, busy, login, register, logout }),
    [user, busy])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const auth = useContext(AuthContext)
  if (!auth) throw new Error('useAuth must be used inside AuthProvider')
  return auth
}
