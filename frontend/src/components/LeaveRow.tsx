import { parseISO, format } from 'date-fns'
import { LEAVE_TYPE_META } from '@/lib/leave-meta'
import type { Leave } from '@/lib/types'
import { formatRange, pluralDays } from '@/lib/utils'
import { StatusBadge } from './leave-ui'
import { Avatar } from './ui/misc'

/** Compact list row: calendar chip + dates + status. Optionally shows the employee. */
export function LeaveRow({ leave, showEmployee }: { leave: Leave; showEmployee?: boolean }) {
  const meta = LEAVE_TYPE_META[leave.leaveType]
  const start = parseISO(leave.startDate)
  return (
    <li className="flex items-center gap-3 py-3">
      {showEmployee ? (
        <Avatar name={leave.employeeName} />
      ) : (
        <div className="flex w-11 shrink-0 flex-col items-center overflow-hidden rounded-lg border text-center">
          <span className="w-full py-0.5 text-[10px] font-semibold text-white uppercase" style={{ background: meta.color }}>
            {format(start, 'MMM')}
          </span>
          <span className="py-0.5 text-base leading-tight font-semibold">{format(start, 'd')}</span>
        </div>
      )}
      <div className="min-w-0 flex-1">
        <p className="truncate text-sm font-medium">
          {showEmployee ? leave.employeeName : meta.label}
          {showEmployee && <span className="font-normal text-muted-foreground"> · {meta.short}</span>}
        </p>
        <p className="truncate text-xs text-muted-foreground">
          {formatRange(leave.startDate, leave.endDate)} · {leave.halfDay ? 'Half day' : pluralDays(leave.days)}
        </p>
      </div>
      <StatusBadge status={leave.status} />
    </li>
  )
}
