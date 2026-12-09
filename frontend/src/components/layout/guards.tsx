import type { ReactNode } from 'react'
import { Navigate, useLocation } from 'react-router-dom'
import { Loader2 } from 'lucide-react'
import { homePath, useAuth } from '@/context/AuthContext'

/**
 * Route guards = UX only. They decide what to SHOW; the backend still checks every request,
 * so a user editing the URL or the JS can never do more than their role allows.
 */
export function RequireAuth({ children }: { children: ReactNode }) {
  const { user, loading } = useAuth()
  const location = useLocation()
  if (loading) return <FullScreenLoader />
  if (!user) return <Navigate to="/login" replace state={{ from: location.pathname }} />
  if (user.mustChangePassword && location.pathname !== '/change-password') {
    return <Navigate to="/change-password" replace />
  }
  return <>{children}</>
}

export function RequireManager({ children }: { children: ReactNode }) {
  const { user, portal } = useAuth()
  if (!user?.canManage) return <Navigate to="/dashboard" replace />
  if (portal !== 'MANAGER') return <Navigate to="/dashboard" replace />
  return <>{children}</>
}

export function RequireAdmin({ children }: { children: ReactNode }) {
  const { user } = useAuth()
  if (user?.role !== 'ADMIN') return <Navigate to="/dashboard" replace />
  return <>{children}</>
}

export function RedirectHome() {
  const { user, loading, portal } = useAuth()
  if (loading) return <FullScreenLoader />
  return <Navigate to={user ? homePath(user, portal) : '/login'} replace />
}

export function FullScreenLoader() {
  return (
    <div className="grid min-h-dvh place-items-center">
      <Loader2 className="size-6 animate-spin text-primary" aria-label="Loading" />
    </div>
  )
}
