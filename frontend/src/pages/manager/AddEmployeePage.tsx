import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { ArrowLeft, CheckCircle2, UserPlus } from 'lucide-react'
import { toast } from 'sonner'
import { useCreateEmployee, useManagers } from '@/api/hooks'
import { useAuth } from '@/context/AuthContext'
import { errorMessage, fieldErrors } from '@/lib/api'
import type { Credentials } from '@/lib/types'
import { toIsoDate } from '@/lib/utils'
import { CredentialsCard } from '@/components/CredentialsCard'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Field, Input, Select } from '@/components/ui/form'
import { PageHeader } from '@/components/ui/misc'

const schema = z.object({
  fullName: z.string().trim().min(2, 'Enter the full name').max(100),
  email: z.email('Enter a valid email').max(150),
  designation: z.string().trim().max(100).optional(),
  role: z.enum(['EMPLOYEE', 'MANAGER', 'ADMIN']),
  managerId: z.string().optional(),
  joinedOn: z.string().optional(),
})
type Values = z.infer<typeof schema>

export default function AddEmployeePage() {
  const { user } = useAuth()
  const isAdmin = user?.role === 'ADMIN'
  const managers = useManagers(isAdmin)
  const create = useCreateEmployee()
  const [created, setCreated] = useState<Credentials | null>(null)

  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors },
  } = useForm<Values>({
    resolver: zodResolver(schema),
    defaultValues: { role: 'EMPLOYEE', managerId: String(user?.id ?? ''), joinedOn: toIsoDate(new Date()) },
  })

  const onSubmit = async (v: Values) => {
    try {
      const result = await create.mutateAsync({
        fullName: v.fullName,
        email: v.email,
        designation: v.designation || undefined,
        role: v.role,
        managerId: v.managerId ? Number(v.managerId) : null,
        joinedOn: v.joinedOn || undefined,
      })
      setCreated(result)
      toast.success(`${result.employee.fullName} added to the team`)
    } catch (e) {
      const fields = fieldErrors(e)
      Object.entries(fields).forEach(([k, msg]) => setError(k as keyof Values, { message: msg }))
      if (!Object.keys(fields).length) toast.error(errorMessage(e))
    }
  }

  if (created) {
    return (
      <div className="animate-in mx-auto max-w-lg">
        <Card className="p-7">
          <div className="mb-5 flex items-center gap-3">
            <span className="grid size-10 place-items-center rounded-xl bg-emerald-100 text-emerald-700 dark:bg-emerald-400/15 dark:text-emerald-300">
              <CheckCircle2 className="size-5" />
            </span>
            <div>
              <h1 className="text-lg font-semibold tracking-tight">{created.employee.fullName} is on board</h1>
              <p className="text-sm text-muted-foreground">
                Reports to {created.employee.managerName} · starts with a 0 balance (accrues monthly)
              </p>
            </div>
          </div>
          <CredentialsCard credentials={created} />
          <div className="mt-6 flex gap-2">
            <Button
              variant="outline"
              onClick={() => {
                setCreated(null)
                reset()
              }}
            >
              Add another
            </Button>
            <Link to="/manager/team">
              <Button>Go to team</Button>
            </Link>
          </div>
        </Card>
      </div>
    )
  }

  return (
    <div className="animate-in mx-auto max-w-2xl">
      <Link to="/manager/team" className="mb-4 inline-flex items-center gap-1.5 text-sm text-muted-foreground hover:text-foreground">
        <ArrowLeft className="size-4" /> Back to team
      </Link>
      <PageHeader
        title="Add employee"
        description="A username and a temporary password are generated automatically."
      />
      <Card className="p-6">
        <form onSubmit={handleSubmit(onSubmit)} className="space-y-5" noValidate>
          <div className="grid gap-4 sm:grid-cols-2">
            <Field label="Full name" error={errors.fullName?.message}>
              {(p) => <Input {...p} placeholder="e.g. Rohan Kapoor" {...register('fullName')} autoFocus />}
            </Field>
            <Field label="Work email" error={errors.email?.message}>
              {(p) => <Input {...p} type="email" placeholder="rohan@company.com" {...register('email')} />}
            </Field>
            <Field label="Designation" error={errors.designation?.message}>
              {(p) => <Input {...p} placeholder="e.g. QA Engineer" {...register('designation')} />}
            </Field>
            <Field label="Joining date" error={errors.joinedOn?.message}>
              {(p) => <Input {...p} type="date" {...register('joinedOn')} />}
            </Field>
            <Field label="Role" error={errors.role?.message} hint="Managers can approve leave and add people">
              {(p) => (
                <Select {...p} {...register('role')}>
                  <option value="EMPLOYEE">Employee</option>
                  <option value="MANAGER">Manager</option>
                  {isAdmin && <option value="ADMIN">Admin</option>}
                </Select>
              )}
            </Field>
            <Field label="Reports to" error={errors.managerId?.message}>
              {(p) =>
                isAdmin ? (
                  <Select {...p} {...register('managerId')}>
                    {managers.data?.map((m) => (
                      <option key={m.id} value={m.id}>
                        {m.fullName}
                        {m.id === user?.id ? ' (you)' : ''}
                      </option>
                    ))}
                  </Select>
                ) : (
                  <Input {...p} value={`${user?.fullName} (you)`} disabled readOnly />
                )
              }
            </Field>
          </div>
          <div className="flex justify-end border-t pt-5">
            <Button type="submit" size="lg" loading={create.isPending}>
              <UserPlus className="size-4" /> Create employee
            </Button>
          </div>
        </form>
      </Card>
    </div>
  )
}
