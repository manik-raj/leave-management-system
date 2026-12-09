import { useState } from 'react'
import {
  addMonths,
  eachDayOfInterval,
  endOfMonth,
  endOfWeek,
  format,
  isSameMonth,
  isToday,
  isWeekend,
  startOfMonth,
  startOfWeek,
  subMonths,
} from 'date-fns'
import { ChevronLeft, ChevronRight } from 'lucide-react'
import { useHolidays, useTeamCalendar } from '@/api/hooks'
import { LEAVE_TYPES, LEAVE_TYPE_META } from '@/lib/leave-meta'
import type { Leave } from '@/lib/types'
import { cn, formatRange, pluralDays, toIsoDate } from '@/lib/utils'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { PageHeader } from '@/components/ui/misc'

const WEEKDAYS = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun']

export default function TeamCalendarPage() {
  const [month, setMonth] = useState(() => startOfMonth(new Date()))
  const gridStart = startOfWeek(month, { weekStartsOn: 1 })
  const gridEnd = endOfWeek(endOfMonth(month), { weekStartsOn: 1 })
  const days = eachDayOfInterval({ start: gridStart, end: gridEnd }) // max 42 cells, cheap

  const { data: leaves = [], isFetching } = useTeamCalendar(toIsoDate(gridStart), toIsoDate(gridEnd))
  const holidays = useHolidays(month.getFullYear()).data ?? []
  const holidayByDate = new Map(holidays.map((h) => [h.date, h.name]))

  const leavesOn = (day: Date) => {
    const iso = toIsoDate(day)
    return leaves.filter((l) => l.startDate <= iso && l.endDate >= iso)
  }

  return (
    <div className="animate-in">
      <PageHeader
        title="Team calendar"
        description="Approved and pending leave of your direct reports."
        actions={
          <div className="flex items-center gap-1">
            <Button variant="outline" size="icon" onClick={() => setMonth((m) => subMonths(m, 1))} aria-label="Previous month">
              <ChevronLeft className="size-4" />
            </Button>
            <Button variant="outline" onClick={() => setMonth(startOfMonth(new Date()))}>Today</Button>
            <Button variant="outline" size="icon" onClick={() => setMonth((m) => addMonths(m, 1))} aria-label="Next month">
              <ChevronRight className="size-4" />
            </Button>
          </div>
        }
      />

      <Card className="overflow-hidden">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b px-5 py-4">
          <h2 className={cn('text-lg font-semibold tracking-tight transition-opacity', isFetching && 'opacity-60')}>
            {format(month, 'MMMM yyyy')}
          </h2>
          <ul className="flex flex-wrap gap-x-4 gap-y-1 text-xs text-muted-foreground" aria-label="Legend">
            {LEAVE_TYPES.map((t) => (
              <li key={t} className="flex items-center gap-1.5">
                <span className={cn('size-2.5 rounded-[3px]', LEAVE_TYPE_META[t].dot)} /> {LEAVE_TYPE_META[t].short}
              </li>
            ))}
            <li className="flex items-center gap-1.5">
              <span className="size-2.5 rounded-[3px] border border-dashed border-muted-foreground" /> Pending
            </li>
          </ul>
        </div>

        <div className="grid grid-cols-7 border-b bg-muted/40 text-center text-xs font-medium text-muted-foreground">
          {WEEKDAYS.map((d) => (
            <div key={d} className="py-2">{d}</div>
          ))}
        </div>
        <div className="grid grid-cols-7">
          {days.map((day) => {
            const iso = toIsoDate(day)
            const holiday = holidayByDate.get(iso)
            const dayLeaves = leavesOn(day)
            const offDay = isWeekend(day) || !!holiday
            return (
              <div
                key={iso}
                className={cn(
                  'min-h-28 border-r border-b p-1.5 [&:nth-child(7n)]:border-r-0',
                  !isSameMonth(day, month) && 'bg-muted/30 text-muted-foreground/60',
                  offDay && isSameMonth(day, month) && 'bg-muted/40',
                )}
              >
                <div className="mb-1 flex items-center justify-between px-1">
                  <span
                    className={cn(
                      'grid size-6 place-items-center rounded-full text-xs font-medium',
                      isToday(day) && 'bg-primary text-primary-foreground',
                    )}
                  >
                    {format(day, 'd')}
                  </span>
                  {holiday && <span className="truncate pl-1 text-[10px] font-medium text-primary" title={holiday}>{holiday}</span>}
                </div>
                {!offDay && (
                  <ul className="space-y-1">
                    {dayLeaves.slice(0, 3).map((l) => (
                      <CalendarChip key={l.id} leave={l} />
                    ))}
                    {dayLeaves.length > 3 && (
                      <li className="px-1 text-[11px] text-muted-foreground">+{dayLeaves.length - 3} more</li>
                    )}
                  </ul>
                )}
              </div>
            )
          })}
        </div>
      </Card>
    </div>
  )
}

function CalendarChip({ leave }: { leave: Leave }) {
  const meta = LEAVE_TYPE_META[leave.leaveType]
  const pending = leave.status === 'PENDING' || leave.status === 'CANCELLATION_PENDING'
  const first = leave.employeeName.split(' ')[0]
  return (
    <li
      title={`${leave.employeeName} · ${meta.label} · ${formatRange(leave.startDate, leave.endDate)} · ${pluralDays(leave.days)}${pending ? ' · pending' : ''}`}
      className={cn(
        'flex items-center gap-1.5 truncate rounded-md px-1.5 py-0.5 text-[11px] font-medium',
        pending ? 'border border-dashed' : '',
      )}
      style={{
        background: pending ? 'transparent' : `color-mix(in oklab, ${meta.color} 16%, transparent)`,
        borderColor: pending ? meta.color : undefined,
      }}
    >
      <span className={cn('size-1.5 shrink-0 rounded-full', meta.dot)} aria-hidden />
      <span className="truncate">{first}</span>
    </li>
  )
}

