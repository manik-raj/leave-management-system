import { Navigate, useNavigate } from 'react-router-dom'
import { KeyRound } from 'lucide-react'
import { homePath, useAuth } from '@/context/AuthContext'
import { ChangePasswordForm } from '@/components/ChangePasswordForm'
import { Card } from '@/components/ui/card'
import { Logo } from '@/components/layout/Logo'

/** Shown right after a first login with a temporary password. */
export default function ChangePasswordPage() {
  const { user, portal, logout } = useAuth()
  const navigate = useNavigate()
  if (!user) return null
  if (!user.mustChangePassword) return <Navigate to={homePath(user, portal)} replace />

  return (
    <div className="flex min-h-dvh flex-col items-center justify-center bg-gradient-to-b from-accent/60 to-background px-4 py-12">
      <Logo className="mb-8" />
      <Card className="animate-in w-full max-w-md p-7">
        <div className="mb-6 flex items-start gap-3">
          <span className="grid size-10 shrink-0 place-items-center rounded-xl bg-accent text-accent-foreground">
            <KeyRound className="size-5" />
          </span>
          <div>
            <h1 className="text-lg font-semibold tracking-tight">Set your own password</h1>
            <p className="mt-0.5 text-sm text-muted-foreground">
              Hi {user.fullName.split(' ')[0]}, you signed in with a temporary password. Choose a new one to continue.
            </p>
          </div>
        </div>
        <ChangePasswordForm
          submitLabel="Save and continue"
          onDone={(me) => navigate(homePath(me, portal), { replace: true })}
        />
      </Card>
      <button onClick={logout} className="mt-6 cursor-pointer text-sm text-muted-foreground hover:text-foreground">
        Log out
      </button>
    </div>
  )
}
