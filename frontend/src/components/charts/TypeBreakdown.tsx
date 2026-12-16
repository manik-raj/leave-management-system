import { LEAVE_TYPE_META } from '@/lib/leave-meta'
import type { LeaveType } from '@/lib/types'
import { formatDays } from '@/lib/utils'

/**
 * Team days by leave type as ranked horizontal bars (not a donut: close values are compared
 * more accurately by length). Each row is named and labelled with its value, so identity never
 * depends on colour; the bar keeps the type's colour for consistency with the rest of the app.
 */
export function TypeBreakdown({ data }: { data: { leaveType: LeaveType; days: number }[] }) {
  const max = Math.max(1, ...data.map((d) => d.days))
  const rows = [...data].sort((a, b) => b.days - a.days)
  return (
    <ul className="space-y-3.5">
      {rows.map((d) => {
        const meta = LEAVE_TYPE_META[d.leaveType]
        return (
          <li key={d.leaveType} title={`${meta.label}: ${formatDays(d.days)} days`}>
            <div className="mb-1.5 flex items-center justify-between text-sm">
              <span className="text-muted-foreground">{meta.label}</span>
              <span className="font-medium tabular-nums">{formatDays(d.days)}d</span>
            </div>
            <div className="h-2 rounded-full bg-muted">
              <div
                className="h-2 rounded-full transition-[width] duration-500"
                style={{ width: `${(d.days / max) * 100}%`, background: meta.color, minWidth: d.days > 0 ? 8 : 0 }}
              />
            </div>
          </li>
        )
      })}
    </ul>
  )
}
