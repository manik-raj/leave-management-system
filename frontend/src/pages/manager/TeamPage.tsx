import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { ArrowDownToLine, ArrowUpToLine, KeyRound, PlusCircle, UserPlus, Users } from 'lucide-react'
import { toast } from 'sonner'
import { useGrantBalance, useResetPassword, useTeam, useUpdateRole } from '@/api/hooks'
import { errorMessage } from '@/lib/api'
import { LEAVE_TYPES, LEAVE_TYPE_META } from '@/lib/leave-meta'
import type { Credentials, TeamMember } from '@/lib/types'
import { cn, formatDays } from '@/lib/utils'
import { ConfirmDialog } from '@/components/ConfirmDialog'
import { CredentialsCard } from '@/components/CredentialsCard'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Dialog } from '@/components/ui/dialog'
import { Field, Input, Select, Textarea } from '@/components/ui/form'
import { Avatar, EmptyState, ErrorState, PageHeader, Skeleton } from '@/components/ui/misc'

export default function TeamPage() {
  const { data, isLoading, error, refetch } = useTeam()
  const [grantFor, setGrantFor] = useState<TeamMember | null>(null)
  const [resetFor, setResetFor] = useState<TeamMember | null>(null)
  const [roleFor, setRoleFor] = useState<TeamMember | null>(null)
  const [credentials, setCredentials] = useState<Credentials | null>(null)
  const resetPassword = useResetPassword()
  const updateRole = useUpdateRole()

  return (
    <div className="animate-in">
      <PageHeader
        title="My team"
        description="People who report directly to you, with their current balances."
        actions={
          <Link to="/manager/team/new">
            <Button>
              <UserPlus className="size-4" /> Add employee
            </Button>
          </Link>
        }
      />

      <Card className="overflow-hidden">
        {isLoading ? (
          <div className="space-y-3 p-5">
            {Array.from({ length: 3 }).map((_, i) => (
              <Skeleton key={i} className="h-14" />
            ))}
          </div>
        ) : error ? (
          <ErrorState message={errorMessage(error)} onRetry={refetch} />
        ) : !data?.length ? (
          <EmptyState
            icon={Users}
            title="No direct reports yet"
            description="Add your first team member to get started."
            action={
              <Link to="/manager/team/new">
                <Button size="sm">Add employee</Button>
              </Link>
            }
          />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead className="border-b bg-muted/40 text-left text-xs text-muted-foreground">
                <tr>
                  <th className="px-5 py-3 font-medium">Employee</th>
                  {LEAVE_TYPES.map((t) => (
                    <th key={t} className="px-3 py-3 text-right font-medium">
                      <span className="inline-flex items-center gap-1.5">
                        <span className={cn('size-2 rounded-full', LEAVE_TYPE_META[t].dot)} aria-hidden />
                        {LEAVE_TYPE_META[t].short}
                      </span>
                    </th>
                  ))}
                  <th className="px-5 py-3 text-right font-medium">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y">
                {data.map((m) => (
                  <tr key={m.employee.id} className="hover:bg-muted/30">
                    <td className="px-5 py-3.5">
                      <div className="flex items-center gap-3">
                        <Avatar name={m.employee.fullName} />
                        <div className="min-w-0">
                          <p className="flex items-center gap-2 font-medium whitespace-nowrap">
                            {m.employee.fullName}
                            {m.employee.role !== 'EMPLOYEE' && (
                              <span className="rounded-md bg-accent px-1.5 py-0.5 text-[10px] font-semibold text-accent-foreground uppercase">
                                {m.employee.role.toLowerCase()}
                              </span>
                            )}
                            {m.onLeaveToday && (
                              <span className="rounded-md bg-emerald-100 px-1.5 py-0.5 text-[10px] font-semibold text-emerald-800 uppercase dark:bg-emerald-400/15 dark:text-emerald-300">
                                on leave
                              </span>
                            )}
                          </p>
                          <p className="truncate text-xs text-muted-foreground">
                            {m.employee.designation ?? '—'} · @{m.employee.username}
                            {m.directReports > 0 && ` · ${m.directReports} report${m.directReports > 1 ? 's' : ''}`}
                          </p>
                        </div>
                      </div>
                    </td>
                    {LEAVE_TYPES.map((t) => (
                      <td key={t} className="px-3 py-3.5 text-right tabular-nums">
                        {formatDays(m.balances[t] ?? 0)}
                      </td>
                    ))}
                    <td className="px-5 py-3.5">
                      <div className="flex justify-end gap-1">
                        <Button variant="outline" size="sm" onClick={() => setGrantFor(m)}>
                          <PlusCircle className="size-3.5" /> Add leave
                        </Button>
                        <Button variant="ghost" size="sm" onClick={() => setResetFor(m)} title="Reset password">
                          <KeyRound className="size-3.5" />
                          <span className="sr-only">Reset password</span>
                        </Button>
                        <Button
                          variant="ghost"
                          size="sm"
                          onClick={() => setRoleFor(m)}
                          title={m.employee.role === 'EMPLOYEE' ? 'Promote to manager' : 'Change to employee'}
                          disabled={m.employee.role === 'ADMIN'}
                        >
                          {m.employee.role === 'EMPLOYEE' ? <ArrowUpToLine className="size-3.5" /> : <ArrowDownToLine className="size-3.5" />}
                          <span className="sr-only">Change role</span>
                        </Button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </Card>

      <GrantDialog member={grantFor} onClose={() => setGrantFor(null)} />

      <ConfirmDialog
        open={!!resetFor}
        onClose={() => setResetFor(null)}
        title="Reset password?"
        description={`${resetFor?.employee.fullName} gets a new temporary password and must change it at next login. Their account is also unlocked.`}
        confirmLabel="Reset password"
        loading={resetPassword.isPending}
        onConfirm={async () => {
          if (!resetFor) return
          try {
            setCredentials(await resetPassword.mutateAsync(resetFor.employee.id))
            setResetFor(null)
          } catch (e) {
            toast.error(errorMessage(e))
          }
        }}
      />

      <ConfirmDialog
        open={!!roleFor}
        onClose={() => setRoleFor(null)}
        title={roleFor?.employee.role === 'EMPLOYEE' ? 'Promote to manager?' : 'Change role to employee?'}
        description={
          roleFor?.employee.role === 'EMPLOYEE'
            ? `${roleFor?.employee.fullName} will be able to log into the manager portal and build their own team.`
            : `${roleFor?.employee.fullName} will lose manager access. Not possible while they have direct reports.`
        }
        confirmLabel="Change role"
        loading={updateRole.isPending}
        onConfirm={async () => {
          if (!roleFor) return
          try {
            await updateRole.mutateAsync({
              id: roleFor.employee.id,
              role: roleFor.employee.role === 'EMPLOYEE' ? 'MANAGER' : 'EMPLOYEE',
            })
            toast.success('Role updated')
            setRoleFor(null)
          } catch (e) {
            toast.error(errorMessage(e))
          }
        }}
      />

      <Dialog
        open={!!credentials}
        onClose={() => setCredentials(null)}
        title="New temporary password"
        footer={<Button onClick={() => setCredentials(null)}>Done</Button>}
      >
        {credentials && <CredentialsCard credentials={credentials} />}
      </Dialog>
    </div>
  )
}

const grantSchema = z.object({
  leaveType: z.enum(['EARNED', 'CASUAL', 'FLEXI', 'SICK']),
  days: z.coerce
    .number<number>({ message: 'Enter a number' })
    .min(0.5, 'At least 0.5')
    .max(30, 'At most 30')
    .refine((d) => Number.isInteger(d * 2), 'Use steps of 0.5'),
  reason: z.string().trim().min(3, 'Add a short reason').max(200),
})
type GrantValues = z.infer<typeof grantSchema>

function GrantDialog({ member, onClose }: { member: TeamMember | null; onClose: () => void }) {
  const grant = useGrantBalance()
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<GrantValues>({
    resolver: zodResolver(grantSchema),
    defaultValues: { leaveType: 'FLEXI', days: 1, reason: '' },
  })

  const close = () => {
    reset()
    onClose()
  }

  const onSubmit = async (v: GrantValues) => {
    if (!member) return
    try {
      const res = await grant.mutateAsync({ employeeId: member.employee.id, ...v })
      toast.success(`Added ${formatDays(v.days)} day(s) of ${LEAVE_TYPE_META[v.leaveType].short} leave`, {
        description: `${member.employee.fullName} now has ${formatDays(res.balance)} days.`,
      })
      close()
    } catch (e) {
      toast.error(errorMessage(e))
    }
  }

  return (
    <Dialog
      open={!!member}
      onClose={close}
      title="Add leave balance"
      description={member ? `Credit extra days to ${member.employee.fullName}.` : undefined}
      footer={
        <>
          <Button variant="outline" onClick={close}>Cancel</Button>
          <Button onClick={handleSubmit(onSubmit)} loading={grant.isPending}>Add days</Button>
        </>
      }
    >
      <form className="space-y-4" onSubmit={handleSubmit(onSubmit)} noValidate>
        <div className="grid grid-cols-2 gap-3">
          <Field label="Leave type" error={errors.leaveType?.message}>
            {(p) => (
              <Select {...p} {...register('leaveType')}>
                {LEAVE_TYPES.map((t) => (
                  <option key={t} value={t}>{LEAVE_TYPE_META[t].label}</option>
                ))}
              </Select>
            )}
          </Field>
          <Field label="Days" error={errors.days?.message}>
            {(p) => <Input {...p} type="number" step={0.5} min={0.5} max={30} {...register('days')} />}
          </Field>
        </div>
        <Field label="Reason" error={errors.reason?.message} hint="Visible to the employee in their ledger">
          {(p) => <Textarea {...p} className="min-h-20" placeholder="e.g. Worked on the weekend release" {...register('reason')} />}
        </Field>
      </form>
    </Dialog>
  )
}
