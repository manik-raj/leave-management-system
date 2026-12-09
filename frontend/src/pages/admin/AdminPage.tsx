import { useEffect, useState } from 'react'
import { CalendarSync, Search, UsersRound } from 'lucide-react'
import { toast } from 'sonner'
import { useChangeManager, useEmployees, useLastAccrual, useManagers, useRunAccrual } from '@/api/hooks'
import { errorMessage } from '@/lib/api'
import type { Employee } from '@/lib/types'
import { formatDate, timeAgo } from '@/lib/utils'
import { Button } from '@/components/ui/button'
import { Card, CardHeader } from '@/components/ui/card'
import { Dialog } from '@/components/ui/dialog'
import { Field, Input, Select } from '@/components/ui/form'
import { Avatar, EmptyState, PageHeader, Pagination, Skeleton } from '@/components/ui/misc'

export default function AdminPage() {
  const [query, setQuery] = useState('')
  const [debounced, setDebounced] = useState('')
  const [page, setPage] = useState(0)
  const [moving, setMoving] = useState<Employee | null>(null)

  useEffect(() => {
    const id = setTimeout(() => {
      setDebounced(query.trim())
      setPage(0)
    }, 300)
    return () => clearTimeout(id)
  }, [query])

  const employees = useEmployees(debounced, page)
  const lastRun = useLastAccrual()
  const runAccrual = useRunAccrual()

  return (
    <div className="animate-in">
      <PageHeader title="Administration" description="Organisation-wide settings. Visible to admins only." />

      <Card className="mb-6">
        <CardHeader
          title="Monthly accrual job"
          description="Runs automatically at 00:05 on the 1st of each month: +1 Earned, Casual and Sick leave for every active employee."
          action={
            <Button
              variant="outline"
              size="sm"
              loading={runAccrual.isPending}
              onClick={() =>
                runAccrual.mutate(undefined, {
                  onSuccess: (r) => (r.executed ? toast.success(r.message) : toast.info(r.message)),
                  onError: (e) => toast.error(errorMessage(e)),
                })
              }
            >
              <CalendarSync className="size-3.5" /> Run now
            </Button>
          }
        />
        <div className="px-5 pt-3 pb-5 text-sm text-muted-foreground">
          {lastRun.data && lastRun.data.period !== 'never' ? (
            <>
              Last run for <strong className="text-foreground">{lastRun.data.period}</strong> · {timeAgo(lastRun.data.ranAt)}
              {lastRun.data.details && <> · {lastRun.data.details}</>}
              <span className="mt-1 block text-xs">
                Safe to click again - the job is idempotent and never credits the same month twice.
              </span>
            </>
          ) : (
            'Never run yet.'
          )}
        </div>
      </Card>

      <Card className="overflow-hidden">
        <div className="flex flex-col gap-3 border-b px-5 py-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h3 className="text-sm font-semibold">All employees</h3>
            <p className="text-xs text-muted-foreground">{employees.data?.totalElements ?? '…'} people</p>
          </div>
          <div className="relative sm:w-72">
            <Search className="absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground" />
            <Input value={query} onChange={(e) => setQuery(e.target.value)} placeholder="Search name, username, email" className="pl-9" aria-label="Search employees" />
          </div>
        </div>
        {employees.isLoading ? (
          <div className="space-y-3 p-5">
            <Skeleton className="h-10" />
            <Skeleton className="h-10" />
          </div>
        ) : !employees.data?.content.length ? (
          <EmptyState icon={UsersRound} title="No matching employees" />
        ) : (
          <>
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead className="border-b bg-muted/40 text-left text-xs text-muted-foreground">
                  <tr>
                    <th className="px-5 py-3 font-medium">Name</th>
                    <th className="px-5 py-3 font-medium">Role</th>
                    <th className="px-5 py-3 font-medium">Reports to</th>
                    <th className="px-5 py-3 font-medium">Joined</th>
                    <th className="px-5 py-3" />
                  </tr>
                </thead>
                <tbody className="divide-y">
                  {employees.data.content.map((e) => (
                    <tr key={e.id} className="hover:bg-muted/30">
                      <td className="px-5 py-3">
                        <span className="flex items-center gap-3">
                          <Avatar name={e.fullName} size="sm" />
                          <span>
                            <span className="block font-medium">{e.fullName}</span>
                            <span className="block text-xs text-muted-foreground">@{e.username} · {e.email}</span>
                          </span>
                        </span>
                      </td>
                      <td className="px-5 py-3 capitalize">{e.role.toLowerCase()}</td>
                      <td className="px-5 py-3 text-muted-foreground">{e.managerName ?? '—'}</td>
                      <td className="px-5 py-3 whitespace-nowrap text-muted-foreground">{formatDate(e.joinedOn)}</td>
                      <td className="px-5 py-3 text-right">
                        {e.managerId && (
                          <Button variant="ghost" size="sm" onClick={() => setMoving(e)}>
                            Change manager
                          </Button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <Pagination
              page={employees.data.page}
              totalPages={employees.data.totalPages}
              totalElements={employees.data.totalElements}
              onChange={setPage}
            />
          </>
        )}
      </Card>

      <ChangeManagerDialog employee={moving} onClose={() => setMoving(null)} />
    </div>
  )
}

function ChangeManagerDialog({ employee, onClose }: { employee: Employee | null; onClose: () => void }) {
  const managers = useManagers(!!employee)
  const change = useChangeManager()
  const [managerId, setManagerId] = useState('')

  useEffect(() => {
    setManagerId(employee?.managerId ? String(employee.managerId) : '')
  }, [employee])

  const submit = async () => {
    if (!employee || !managerId) return
    try {
      await change.mutateAsync({ id: employee.id, managerId: Number(managerId) })
      toast.success(`${employee.fullName} moved`)
      onClose()
    } catch (e) {
      toast.error(errorMessage(e))
    }
  }

  return (
    <Dialog
      open={!!employee}
      onClose={onClose}
      title="Change reporting manager"
      description={employee ? `Who should ${employee.fullName} report to?` : undefined}
      footer={
        <>
          <Button variant="outline" onClick={onClose}>Cancel</Button>
          <Button onClick={submit} loading={change.isPending} disabled={String(employee?.managerId) === managerId}>
            Save
          </Button>
        </>
      }
    >
      <Field label="New manager" hint="Moving someone under a person in their own team is blocked (it would create a loop).">
        {(p) => (
          <Select {...p} value={managerId} onChange={(e) => setManagerId(e.target.value)}>
            {managers.data
              ?.filter((m) => m.id !== employee?.id)
              .map((m) => (
                <option key={m.id} value={m.id}>
                  {m.fullName} · {m.designation ?? m.role.toLowerCase()}
                </option>
              ))}
          </Select>
        )}
      </Field>
    </Dialog>
  )
}
