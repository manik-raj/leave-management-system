import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Check, Circle } from 'lucide-react'
import { toast } from 'sonner'
import { api, errorMessage, fieldErrors } from '@/lib/api'
import type { Me } from '@/lib/types'
import { useAuth } from '@/context/AuthContext'
import { cn } from '@/lib/utils'
import { Button } from './ui/button'
import { Field, Input } from './ui/form'

// Same rules as the backend's @Pattern - validated on both sides (client for UX, server for security).
const RULES = [
  { test: (v: string) => v.length >= 8, label: 'At least 8 characters' },
  { test: (v: string) => /[a-z]/.test(v) && /[A-Z]/.test(v), label: 'Upper and lower case letters' },
  { test: (v: string) => /\d/.test(v), label: 'A number' },
  { test: (v: string) => /[^A-Za-z0-9]/.test(v), label: 'A special character' },
]

const schema = z
  .object({
    currentPassword: z.string().min(1, 'Enter your current password'),
    newPassword: z.string().refine((v) => RULES.every((r) => r.test(v)), 'Password does not meet the requirements'),
    confirmPassword: z.string(),
  })
  .refine((v) => v.newPassword === v.confirmPassword, {
    path: ['confirmPassword'],
    message: 'Passwords do not match',
  })
  .refine((v) => v.newPassword !== v.currentPassword, {
    path: ['newPassword'],
    message: 'Choose a password different from the current one',
  })
type Values = z.infer<typeof schema>

export function ChangePasswordForm({ onDone, submitLabel = 'Update password' }: { onDone?: (me: Me) => void; submitLabel?: string }) {
  const { setUser } = useAuth()
  const {
    register,
    handleSubmit,
    watch,
    reset,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<Values>({ resolver: zodResolver(schema), defaultValues: { newPassword: '' } })
  const newPassword = watch('newPassword') ?? ''

  const onSubmit = async (values: Values) => {
    try {
      const { data } = await api.post<Me>('/auth/change-password', {
        currentPassword: values.currentPassword,
        newPassword: values.newPassword,
      })
      setUser(data)
      reset({ currentPassword: '', newPassword: '', confirmPassword: '' })
      toast.success('Password updated')
      onDone?.(data)
    } catch (e) {
      const fields = fieldErrors(e)
      if (fields.newPassword) setError('newPassword', { message: fields.newPassword })
      else setError('currentPassword', { message: errorMessage(e) })
    }
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
      <Field label="Current password" error={errors.currentPassword?.message}>
        {(p) => <Input {...p} type="password" autoComplete="current-password" {...register('currentPassword')} />}
      </Field>
      <Field label="New password" error={errors.newPassword?.message}>
        {(p) => <Input {...p} type="password" autoComplete="new-password" {...register('newPassword')} />}
      </Field>
      <ul className="grid gap-1.5 sm:grid-cols-2" aria-label="Password requirements">
        {RULES.map((r) => {
          const ok = r.test(newPassword)
          return (
            <li key={r.label} className={cn('flex items-center gap-2 text-xs', ok ? 'text-success' : 'text-muted-foreground')}>
              {ok ? <Check className="size-3.5" /> : <Circle className="size-3.5" />} {r.label}
            </li>
          )
        })}
      </ul>
      <Field label="Confirm new password" error={errors.confirmPassword?.message}>
        {(p) => <Input {...p} type="password" autoComplete="new-password" {...register('confirmPassword')} />}
      </Field>
      <Button type="submit" loading={isSubmitting} className="w-full sm:w-auto">
        {submitLabel}
      </Button>
    </form>
  )
}
