import { useState } from 'react'
import { Check, History, PartyPopper, Undo2, X } from 'lucide-react'
import { toast } from 'sonner'
import { useApprovals, useDecideLeave, useTeamLeaves } from '@/api/hooks'
import { errorMessage } from '@/lib/api'
import type { Leave, LeaveStatus } from '@/lib/types'
import { formatRange, pluralDays, timeAgo } from '@/lib/utils'
import { LeaveTypeBadge, StatusBadge } from '@/components/leave-ui'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Dialog } from '@/components/ui/dialog'
import { Field, Textarea } from '@/components/ui/form'
import { Avatar, EmptyState, ErrorState, PageHeader, Pagination, Segmented, Skeleton } from '@/components/ui/misc'

type Decision = { leave: Leave; action: 'approve' | 'reject' }

export default function ApprovalsPage() {
  const [tab, setTab] = useState<'pending' | 'history'>('pending')
  const approvals = useApprovals()
  const [decision, setDecision] = useState<Decision | null>(null)

  return (
    <div className="animate-in">
      <PageHeader title="Approvals" description="Only requests from people who report directly to you appear here." />
      <Segmented
        className="mb-4"
        value={tab}
        onChange={setTab}
        options={[
          { value: 'pending', label: 'Waiting for you', count: approvals.data?.totalElements },
          { value: 'history', label: 'Team history' },
        ]}
      />

      {tab === 'pending' ? (
        approvals.isLoading ? (
          <div className="grid gap-4 md:grid-cols-2">
            <Skeleton className="h-48 rounded-2xl" />
            <Skeleton className="h-48 rounded-2xl" />
          </div>
        ) : approvals.error ? (
          <ErrorState message={errorMessage(approvals.error)} onRetry={approvals.refetch} />
        ) : !approvals.data?.content.length ? (
          <Card>
            <EmptyState icon={PartyPopper} title="All caught up!" description="There are no requests waiting for your decision." />
          </Card>
        ) : (
          <div className="grid gap-4 md:grid-cols-2">
            {approvals.data.content.map((l) => (
              <RequestCard key={l.id} leave={l} onDecide={(action) => setDecision({ leave: l, action })} />
            ))}
          </div>
        )
      ) : (
        <TeamHistory />
      )}

      <DecisionDialog decision={decision} onClose={() => setDecision(null)} />
    </div>
  )
}

function RequestCard({ leave, onDecide }: { leave: Leave; onDecide: (action: 'approve' | 'reject') => void }) {
  const isCancellation = leave.status === 'CANCELLATION_PENDING'
  return (
    <Card className="flex flex-col p-5">
      <div className="flex items-start gap-3">
        <Avatar name={leave.employeeName} />
        <div className="min-w-0 flex-1">
          <p className="truncate font-medium">{leave.employeeName}</p>
          <p className="truncate text-xs text-muted-foreground">
            {leave.employeeDesignation ?? 'Employee'} · applied {timeAgo(leave.createdAt)}
          </p>
        </div>
        <StatusBadge status={leave.status} />
      </div>

      {isCancellation && (
        <p className="mt-4 flex items-center gap-2 rounded-lg bg-orange-50 px-3 py-2 text-xs text-orange-900 dark:bg-orange-400/10 dark:text-orange-200">
          <Undo2 className="size-3.5 shrink-0" /> Wants to cancel this already-approved leave. Approving returns the days.
        </p>
      )}

      <dl className="mt-4 grid grid-cols-3 gap-3 rounded-xl bg-muted/50 p-3 text-sm">
        <div>
          <dt className="text-xs text-muted-foreground">Type</dt>
          <dd className="mt-0.5"><LeaveTypeBadge type={leave.leaveType} /></dd>
        </div>
        <div className="col-span-2">
          <dt className="text-xs text-muted-foreground">When</dt>
          <dd className="mt-0.5 font-medium">
            {formatRange(leave.startDate, leave.endDate)}{' '}
            <span className="font-normal text-muted-foreground">({leave.halfDay ? 'half day' : pluralDays(leave.days)})</span>
          </dd>
        </div>
      </dl>
      <p className="mt-3 flex-1 text-sm text-muted-foreground">
        <span className="font-medium text-foreground">Reason: </span>
        {leave.reason}
      </p>

      <div className="mt-4 flex gap-2">
        <Button variant="success" className="flex-1" onClick={() => onDecide('approve')}>
          <Check className="size-4" /> {isCancellation ? 'Approve cancellation' : 'Approve'}
        </Button>
        <Button variant="outline" className="flex-1" onClick={() => onDecide('reject')}>
          <X className="size-4" /> {isCancellation ? 'Keep leave' : 'Reject'}
        </Button>
      </div>
    </Card>
  )
}

function DecisionDialog({ decision, onClose }: { decision: Decision | null; onClose: () => void }) {
  const [remarks, setRemarks] = useState('')
  const [error, setError] = useState<string>()
  const decide = useDecideLeave()
  const reject = decision?.action === 'reject'

  const close = () => {
    setRemarks('')
    setError(undefined)
    onClose()
  }

  const submit = async () => {
    if (!decision) return
    if (reject && !remarks.trim()) {
      setError('Please tell the employee why')
      return
    }
    try {
      await decide.mutateAsync({ id: decision.leave.id, action: decision.action, remarks: remarks.trim() })
      toast.success(reject ? 'Request declined' : 'Request approved', {
        description: `${decision.leave.employeeName} has been notified.`,
      })
      close()
    } catch (e) {
      toast.error(errorMessage(e))
    }
  }

  return (
    <Dialog
      open={!!decision}
      onClose={close}
      title={reject ? 'Decline request' : 'Approve request'}
      description={
        decision && `${decision.leave.employeeName} · ${formatRange(decision.leave.startDate, decision.leave.endDate)}`
      }
      footer={
        <>
          <Button variant="outline" onClick={close}>Cancel</Button>
          <Button variant={reject ? 'destructive' : 'success'} onClick={submit} loading={decide.isPending}>
            {reject ? 'Decline' : 'Approve'}
          </Button>
        </>
      }
    >
      <Field label={reject ? 'Reason (required)' : 'Note (optional)'} error={error}>
        {(p) => (
          <Textarea
            {...p}
            value={remarks}
            maxLength={500}
            onChange={(e) => {
              setRemarks(e.target.value)
              setError(undefined)
            }}
            placeholder={reject ? 'e.g. Release week - can we move this by a few days?' : 'e.g. Enjoy your time off!'}
          />
        )}
      </Field>
    </Dialog>
  )
}

function TeamHistory() {
  const [status, setStatus] = useState<LeaveStatus | 'ALL'>('ALL')
  const [page, setPage] = useState(0)
  const { data, isLoading, error, refetch } = useTeamLeaves(status, page)

  return (
    <>
      <Segmented
        size="sm"
        className="mb-3"
        value={status}
        onChange={(s) => {
          setStatus(s)
          setPage(0)
        }}
        options={[
          { value: 'ALL', label: 'All' },
          { value: 'APPROVED', label: 'Approved' },
          { value: 'REJECTED', label: 'Rejected' },
          { value: 'CANCELLED', label: 'Cancelled' },
        ]}
      />
      <Card className="overflow-hidden">
        {isLoading ? (
          <div className="space-y-3 p-5">
            <Skeleton className="h-10" />
            <Skeleton className="h-10" />
          </div>
        ) : error ? (
          <ErrorState message={errorMessage(error)} onRetry={refetch} />
        ) : !data?.content.length ? (
          <EmptyState icon={History} title="No requests yet" />
        ) : (
          <>
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead className="border-b bg-muted/40 text-left text-xs text-muted-foreground">
                  <tr>
                    <th className="px-5 py-3 font-medium">Employee</th>
                    <th className="px-5 py-3 font-medium">Type</th>
                    <th className="px-5 py-3 font-medium">Dates</th>
                    <th className="px-5 py-3 font-medium">Days</th>
                    <th className="px-5 py-3 font-medium">Status</th>
                    <th className="px-5 py-3 font-medium">Remarks</th>
                  </tr>
                </thead>
                <tbody className="divide-y">
                  {data.content.map((l) => (
                    <tr key={l.id} className="hover:bg-muted/30">
                      <td className="px-5 py-3">
                        <span className="flex items-center gap-2.5">
                          <Avatar name={l.employeeName} size="sm" />
                          <span className="font-medium whitespace-nowrap">{l.employeeName}</span>
                        </span>
                      </td>
                      <td className="px-5 py-3"><LeaveTypeBadge type={l.leaveType} /></td>
                      <td className="px-5 py-3 whitespace-nowrap">{formatRange(l.startDate, l.endDate)}</td>
                      <td className="px-5 py-3 tabular-nums">{l.halfDay ? '0.5' : l.days}</td>
                      <td className="px-5 py-3"><StatusBadge status={l.status} /></td>
                      <td className="max-w-64 truncate px-5 py-3 text-muted-foreground" title={l.remarks ?? ''}>
                        {l.remarks ?? '—'}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <Pagination page={data.page} totalPages={data.totalPages} totalElements={data.totalElements} onChange={setPage} />
          </>
        )}
      </Card>
    </>
  )
}
