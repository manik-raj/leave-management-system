import { useState } from 'react'
import { Link } from 'react-router-dom'
import { CalendarPlus, CalendarX2, ListChecks } from 'lucide-react'
import { toast } from 'sonner'
import { useCancelLeave, useMyLeaves } from '@/api/hooks'
import { errorMessage } from '@/lib/api'
import type { Leave, LeaveStatus } from '@/lib/types'
import { formatRange, pluralDays, timeAgo } from '@/lib/utils'
import { LeaveTypeBadge, StatusBadge } from '@/components/leave-ui'
import { ConfirmDialog } from '@/components/ConfirmDialog'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { EmptyState, ErrorState, PageHeader, Pagination, Segmented, Skeleton } from '@/components/ui/misc'

type Filter = LeaveStatus | 'ALL'
const FILTERS: { value: Filter; label: string }[] = [
  { value: 'ALL', label: 'All' },
  { value: 'PENDING', label: 'Pending' },
  { value: 'APPROVED', label: 'Approved' },
  { value: 'CANCELLATION_PENDING', label: 'Cancelling' },
  { value: 'REJECTED', label: 'Rejected' },
  { value: 'CANCELLED', label: 'Cancelled' },
]

export default function MyLeavesPage() {
  const [filter, setFilter] = useState<Filter>('ALL')
  const [page, setPage] = useState(0)
  const [toCancel, setToCancel] = useState<Leave | null>(null)
  const { data, isLoading, error, refetch } = useMyLeaves(filter, page)
  const cancel = useCancelLeave()

  const confirmCancel = async () => {
    if (!toCancel) return
    try {
      const result = await cancel.mutateAsync(toCancel.id)
      toast.success(
        result.status === 'CANCELLATION_PENDING'
          ? 'Cancellation requested - waiting for your manager'
          : 'Leave cancelled and days returned to your balance',
      )
      setToCancel(null)
    } catch (e) {
      toast.error(errorMessage(e))
    }
  }

  return (
    <div className="animate-in">
      <PageHeader
        title="My leaves"
        description="Every request you've made, newest first."
        actions={
          <Link to="/apply">
            <Button>
              <CalendarPlus className="size-4" /> Apply leave
            </Button>
          </Link>
        }
      />

      <Segmented
        className="mb-4"
        value={filter}
        onChange={(f) => {
          setFilter(f)
          setPage(0)
        }}
        options={FILTERS}
      />

      <Card className="overflow-hidden">
        {isLoading ? (
          <div className="space-y-3 p-5">
            {Array.from({ length: 4 }).map((_, i) => (
              <Skeleton key={i} className="h-12" />
            ))}
          </div>
        ) : error ? (
          <ErrorState message={errorMessage(error)} onRetry={refetch} />
        ) : !data?.content.length ? (
          <EmptyState
            icon={ListChecks}
            title={filter === 'ALL' ? 'No leave requests yet' : 'Nothing here'}
            description={filter === 'ALL' ? 'When you apply for leave it will show up here.' : 'No requests with this status.'}
          />
        ) : (
          <>
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead className="border-b bg-muted/40 text-left text-xs text-muted-foreground">
                  <tr>
                    <th className="px-5 py-3 font-medium">Type</th>
                    <th className="px-5 py-3 font-medium">Dates</th>
                    <th className="px-5 py-3 font-medium">Days</th>
                    <th className="px-5 py-3 font-medium">Reason</th>
                    <th className="px-5 py-3 font-medium">Status</th>
                    <th className="px-5 py-3 font-medium">Decision</th>
                    <th className="px-5 py-3" />
                  </tr>
                </thead>
                <tbody className="divide-y">
                  {data.content.map((l) => (
                    <tr key={l.id} className="hover:bg-muted/30">
                      <td className="px-5 py-3.5"><LeaveTypeBadge type={l.leaveType} /></td>
                      <td className="px-5 py-3.5 whitespace-nowrap">
                        {formatRange(l.startDate, l.endDate)}
                        <span className="block text-xs text-muted-foreground">applied {timeAgo(l.createdAt)}</span>
                      </td>
                      <td className="px-5 py-3.5 whitespace-nowrap tabular-nums">{l.halfDay ? 'Half day' : pluralDays(l.days)}</td>
                      <td className="max-w-56 truncate px-5 py-3.5 text-muted-foreground" title={l.reason}>{l.reason}</td>
                      <td className="px-5 py-3.5"><StatusBadge status={l.status} /></td>
                      <td className="max-w-56 px-5 py-3.5 text-xs text-muted-foreground">
                        {l.approverName && <span className="block font-medium text-foreground">{l.approverName}</span>}
                        {l.remarks && <span className="line-clamp-2" title={l.remarks}>"{l.remarks}"</span>}
                        {!l.approverName && !l.remarks && '—'}
                      </td>
                      <td className="px-5 py-3.5 text-right">
                        {l.cancellable && (
                          <Button variant="ghost" size="sm" onClick={() => setToCancel(l)}>
                            <CalendarX2 className="size-3.5" />
                            {l.status === 'APPROVED' ? 'Request cancel' : 'Withdraw'}
                          </Button>
                        )}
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

      <ConfirmDialog
        open={!!toCancel}
        onClose={() => setToCancel(null)}
        onConfirm={confirmCancel}
        loading={cancel.isPending}
        destructive
        title={toCancel?.status === 'APPROVED' ? 'Request cancellation?' : 'Withdraw this request?'}
        confirmLabel={toCancel?.status === 'APPROVED' ? 'Send request' : 'Withdraw'}
        description={
          toCancel?.status === 'APPROVED'
            ? 'This leave is already approved, so your manager must agree. The days return to your balance once they do.'
            : `The ${toCancel ? pluralDays(toCancel.days) : ''} go straight back to your balance.`
        }
      />
    </div>
  )
}
