import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import { toast } from 'sonner'
import { api, PASSWORD_CHANGE_EVENT, SESSION_EXPIRED_EVENT } from '@/lib/api'
import type { Me, Portal } from '@/lib/types'

interface AuthState {
  user: Me | null
  /** true until the initial "who am I?" request has finished */
  loading: boolean
  /** Which view the user chose at login. UI preference only - the server enforces roles. */
  portal: Portal
  login: (username: string, password: string, portal: Portal) => Promise<Me>
  logout: () => Promise<void>
  setUser: (user: Me) => void
  switchPortal: (portal: Portal) => void
}

const AuthContext = createContext<AuthState | null>(null)
const PORTAL_KEY = 'lms-portal'

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<Me | null>(null)
  const [loading, setLoading] = useState(true)
  const [portal, setPortal] = useState<Portal>(() => (localStorage.getItem(PORTAL_KEY) as Portal) || 'EMPLOYEE')
  const queryClient = useQueryClient()
  const navigate = useNavigate()

  // On first load: make sure we have a CSRF cookie, then ask the server whether the session is alive.
  useEffect(() => {
    let cancelled = false
    ;(async () => {
      try {
        await api.get('/auth/csrf')
        const { data } = await api.get<Me>('/auth/me')
        if (!cancelled) setUser(data)
      } catch {
        if (!cancelled) setUser(null)
      } finally {
        if (!cancelled) setLoading(false)
      }
    })()
    return () => {
      cancelled = true
    }
  }, [])

  // Global reactions to API errors raised by the axios interceptor.
  useEffect(() => {
    const onExpired = () => {
      setUser((current) => {
        if (current) {
          toast.error('Your session has expired. Please log in again.')
          queryClient.clear()
          navigate('/login', { replace: true })
        }
        return null
      })
    }
    const onPasswordChange = () => navigate('/change-password', { replace: true })
    window.addEventListener(SESSION_EXPIRED_EVENT, onExpired)
    window.addEventListener(PASSWORD_CHANGE_EVENT, onPasswordChange)
    return () => {
      window.removeEventListener(SESSION_EXPIRED_EVENT, onExpired)
      window.removeEventListener(PASSWORD_CHANGE_EVENT, onPasswordChange)
    }
  }, [navigate, queryClient])

  const login = useCallback(
    async (username: string, password: string, chosen: Portal) => {
      const { data } = await api.post<Me>('/auth/login', { username, password, portal: chosen })
      queryClient.clear() // never show cached data of a previous user
      localStorage.setItem(PORTAL_KEY, chosen)
      setPortal(chosen)
      setUser(data)
      return data
    },
    [queryClient],
  )

  const logout = useCallback(async () => {
    try {
      await api.post('/auth/logout')
    } finally {
      queryClient.clear()
      setUser(null)
      navigate('/login', { replace: true })
    }
  }, [navigate, queryClient])

  const switchPortal = useCallback(
    (next: Portal) => {
      localStorage.setItem(PORTAL_KEY, next)
      setPortal(next)
      navigate(next === 'MANAGER' ? '/manager' : '/dashboard')
    },
    [navigate],
  )

  const value = useMemo<AuthState>(
    () => ({
      user,
      loading,
      // A plain employee can never be in the manager portal, whatever localStorage says.
      portal: user?.canManage ? portal : 'EMPLOYEE',
      login,
      logout,
      setUser,
      switchPortal,
    }),
    [user, loading, portal, login, logout, switchPortal],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>')
  return ctx
}

export function homePath(user: Me, portal: Portal) {
  if (user.mustChangePassword) return '/change-password'
  return portal === 'MANAGER' && user.canManage ? '/manager' : '/dashboard'
}
