import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import { api, SESSION_EXPIRED } from './api'

const AuthContext = createContext(null)

export const ROLE_HOME = {
  FARMER: '/farmer',
  BUYER: '/buyer',
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(true)
  const [expired, setExpired] = useState(false)

  useEffect(() => {
    const onExpired = () =>
      setUser((current) => {
        if (current) setExpired(true)
        return null
      })
    window.addEventListener(SESSION_EXPIRED, onExpired)
    return () => window.removeEventListener(SESSION_EXPIRED, onExpired)
  }, [])

  useEffect(() => {
    let cancelled = false
    api('/api/auth/me')
      .then((u) => !cancelled && setUser(u))
      .catch(() => !cancelled && setUser(null))
      .finally(() => !cancelled && setLoading(false))
    return () => {
      cancelled = true
    }
  }, [])

  const login = useCallback(async (email, password) => {
    const u = await api('/api/auth/login', { method: 'POST', body: { email, password } })
    setExpired(false)
    setUser(u)
    return u
  }, [])

  const register = useCallback(
    (payload) => api('/api/auth/register', { method: 'POST', body: payload }),
    []
  )

  const logout = useCallback(async () => {
    try {
      await api('/api/auth/logout', { method: 'POST' })
    } finally {
      setUser(null)
    }
  }, [])

  const updateUser = useCallback((u) => setUser(u), [])

  return (
    <AuthContext.Provider value={{ user, loading, expired, login, register, logout, updateUser }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  return useContext(AuthContext)
}
