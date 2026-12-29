import { createContext, useContext, useState } from 'react'
import { api, tokenStore } from '../api/client.js'

// Shares "who is logged in" with every page
const AuthContext = createContext(null)
const USER_KEY = 'shopeasy.user'

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    const saved = sessionStorage.getItem(USER_KEY)
    return saved && tokenStore.get() ? JSON.parse(saved) : null
  })

  const login = async (email, password) => {
    const res = await api.login(email, password)
    tokenStore.set(res.accessToken, res.refreshToken)
    sessionStorage.setItem(USER_KEY, JSON.stringify(res.user))
    setUser(res.user)
    return res.user
  }

  const logout = async () => {
    try { await api.logout() } catch { /* token may already be expired */ }
    tokenStore.clear()
    setUser(null)
  }

  const updateUser = (u) => {
    sessionStorage.setItem(USER_KEY, JSON.stringify(u))
    setUser(u)
  }

  // Reload from the API after something changed it (email verified, photo added)
  const refreshUser = async () => updateUser(await api.me())

  const isAdmin = !!user?.roles?.includes('ROLE_ADMIN')

  return (
    <AuthContext.Provider value={{ user, isAdmin, login, logout, updateUser, refreshUser }}>
      {children}
    </AuthContext.Provider>
  )
}

export const useAuth = () => useContext(AuthContext)
