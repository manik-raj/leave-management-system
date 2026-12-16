import { useState } from 'react'
import { Navigate, useLocation, useNavigate } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { CalendarCheck2, Eye, EyeOff, ShieldCheck, Users, Zap } from 'lucide-react'
import { homePath, useAuth } from '@/context/AuthContext'
import { errorMessage } from '@/lib/api'
import type { Portal } from '@/lib/types'
import { Button } from '@/components/ui/button'
import { Field, Input } from '@/components/ui/form'
import { Segmented } from '@/components/ui/misc'
import { Logo } from '@/components/layout/Logo'
import { FullScreenLoader } from '@/components/layout/guards'

const schema = z.object({
  username: z.string().trim().min(1, 'Enter your username'),
  password: z.string().min(1, 'Enter your password'),
})
type FormValues = z.infer<typeof schema>

const DEMO_ACCOUNTS: { label: string; username: string; password: string; portal: Portal }[] = [
  { label: 'Employee · Neha', username: 'neha', password: 'Password@123', portal: 'EMPLOYEE' },
  { label: 'Manager · Priya', username: 'priya', password: 'Password@123', portal: 'MANAGER' },
  { label: 'Admin · Aarav', username: 'admin', password: 'Admin@123', portal: 'MANAGER' },
]

export default function LoginPage() {
  const { user, loading, login, portal: savedPortal } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [portal, setPortal] = useState<Portal>('EMPLOYEE')
  const [showPassword, setShowPassword] = useState(false)
  const [serverError, setServerError] = useState<string | null>(null)

  const {
    register,
    handleSubmit,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({ resolver: zodResolver(schema) })

  if (loading) return <FullScreenLoader />
  if (user) return <Navigate to={homePath(user, savedPortal)} replace />

  const onSubmit = async (values: FormValues) => {
    setServerError(null)
    try {
      const me = await login(values.username, values.password, portal)
      const from = (location.state as { from?: string } | null)?.from
      navigate(me.mustChangePassword ? '/change-password' : from && from !== '/' ? from : homePath(me, portal), {
        replace: true,
      })
    } catch (e) {
      setServerError(errorMessage(e, 'Login failed'))
    }
  }

  return (
    <div className="grid min-h-dvh lg:grid-cols-[1.1fr_1fr]">
      {/* Brand panel */}
      <div className="relative hidden overflow-hidden bg-gradient-to-br from-indigo-600 via-indigo-700 to-violet-800 p-12 text-white lg:flex lg:flex-col">
        <div
          className="pointer-events-none absolute inset-0 opacity-[0.12]"
          style={{
            backgroundImage: 'radial-gradient(circle at 1px 1px, white 1px, transparent 0)',
            backgroundSize: '24px 24px',
          }}
          aria-hidden
        />
        <div className="pointer-events-none absolute -top-32 -right-32 size-96 rounded-full bg-fuchsia-400/30 blur-3xl" aria-hidden />
        <Logo light className="relative" />
        <div className="relative mt-auto max-w-lg">
          <h1 className="text-4xl leading-tight font-semibold tracking-tight">Time off, without the back-and-forth.</h1>
          <p className="mt-4 text-lg text-indigo-100/90">
            Apply in seconds, approve in one click, and always know exactly how many days you have left.
          </p>
          <ul className="mt-10 space-y-4">
            {[
              { icon: Zap, text: 'Live balance check while you apply - weekends & holidays never count' },
              { icon: Users, text: 'Managers see who is out, approve requests and grow their team' },
              { icon: CalendarCheck2, text: 'Monthly accrual and a complete ledger of every balance change' },
              { icon: ShieldCheck, text: 'Secure session-based login with CSRF protection' },
            ].map(({ icon: Icon, text }) => (
              <li key={text} className="flex items-start gap-3">
                <span className="grid size-8 shrink-0 place-items-center rounded-lg bg-white/15 ring-1 ring-white/20">
                  <Icon className="size-4" />
                </span>
                <span className="pt-1 text-sm text-indigo-50">{text}</span>
              </li>
            ))}
          </ul>
        </div>
        <p className="relative mt-12 text-xs text-indigo-200/70">© {new Date().getFullYear()} LeaveFlow · Built with Spring Boot & React</p>
      </div>

      {/* Form */}
      <div className="flex items-center justify-center px-6 py-12">
        <div className="animate-in w-full max-w-sm">
          <Logo className="mb-10 lg:hidden" />
          <h2 className="text-2xl font-semibold tracking-tight">Welcome back</h2>
          <p className="mt-1 text-sm text-muted-foreground">Sign in to your account to continue.</p>

          <Segmented
            className="mt-8 grid w-full grid-cols-2"
            value={portal}
            onChange={setPortal}
            options={[
              { value: 'EMPLOYEE', label: 'Employee login' },
              { value: 'MANAGER', label: 'Manager login' },
            ]}
          />

          <form onSubmit={handleSubmit(onSubmit)} className="mt-6 space-y-4" noValidate>
            <Field label="Username" error={errors.username?.message}>
              {(p) => <Input {...p} {...register('username')} autoComplete="username" autoFocus placeholder="e.g. neha" />}
            </Field>
            <Field label="Password" error={errors.password?.message}>
              {(p) => (
                <div className="relative">
                  <Input
                    {...p}
                    {...register('password')}
                    type={showPassword ? 'text' : 'password'}
                    autoComplete="current-password"
                    className="pr-10"
                  />
                  <button
                    type="button"
                    onClick={() => setShowPassword((s) => !s)}
                    className="absolute top-1/2 right-2 -translate-y-1/2 rounded-md p-1.5 text-muted-foreground hover:text-foreground"
                    aria-label={showPassword ? 'Hide password' : 'Show password'}
                  >
                    {showPassword ? <EyeOff className="size-4" /> : <Eye className="size-4" />}
                  </button>
                </div>
              )}
            </Field>

            {serverError && (
              <div role="alert" className="rounded-lg border border-destructive/30 bg-destructive/10 px-3 py-2.5 text-sm text-destructive">
                {serverError}
              </div>
            )}

            <Button type="submit" size="lg" className="w-full" loading={isSubmitting}>
              Sign in to {portal === 'MANAGER' ? 'manager' : 'employee'} portal
            </Button>
          </form>

          <div className="mt-10">
            <div className="flex items-center gap-3 text-xs text-muted-foreground">
              <span className="h-px flex-1 bg-border" /> Demo accounts <span className="h-px flex-1 bg-border" />
            </div>
            <div className="mt-3 flex flex-wrap justify-center gap-2">
              {DEMO_ACCOUNTS.map((a) => (
                <button
                  key={a.username}
                  type="button"
                  onClick={() => {
                    setValue('username', a.username, { shouldValidate: true })
                    setValue('password', a.password, { shouldValidate: true })
                    setPortal(a.portal)
                  }}
                  className="cursor-pointer rounded-full border bg-card px-3 py-1 text-xs font-medium text-muted-foreground shadow-xs hover:bg-muted hover:text-foreground"
                >
                  {a.label}
                </button>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  )
}
