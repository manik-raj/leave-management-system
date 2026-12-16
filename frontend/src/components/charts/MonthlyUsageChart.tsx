import { useState } from 'react'
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis, type TooltipContentProps, type TooltipValueType } from 'recharts'
import { BarChart3, Table2 } from 'lucide-react'
import { LEAVE_TYPES, LEAVE_TYPE_META } from '@/lib/leave-meta'
import type { LeaveType, MonthlyUsage } from '@/lib/types'
import { cn, formatDays } from '@/lib/utils'
import { Card, CardHeader } from '../ui/card'
import { Segmented } from '../ui/misc'

const KEY: Record<LeaveType, keyof MonthlyUsage> = { EARNED: 'earned', CASUAL: 'casual', FLEXI: 'flexi', SICK: 'sick' }

/**
 * Days taken per month, stacked by leave type.
 * Colour follows the leave type (same everywhere in the app), a legend names every series,
 * a 2px surface-coloured stroke separates stacked segments, and a table view is one click away.
 */
export function MonthlyUsageChart({ data }: { data: MonthlyUsage[] }) {
  const [view, setView] = useState<'chart' | 'table'>('chart')
  const total = data.reduce((s, m) => s + m.earned + m.casual + m.flexi + m.sick, 0)

  return (
    <Card>
      <CardHeader
        title="Leave taken this year"
        description={`${formatDays(total)} approved days, by month and type`}
        action={
          <Segmented
            size="sm"
            value={view}
            onChange={setView}
            options={[
              { value: 'chart', label: <><BarChart3 className="size-3.5" /> Chart</> },
              { value: 'table', label: <><Table2 className="size-3.5" /> Table</> },
            ]}
          />
        }
      />
      <div className="px-5 pt-3">
        <ul className="flex flex-wrap gap-x-4 gap-y-1" aria-label="Legend">
          {LEAVE_TYPES.map((t) => (
            <li key={t} className="flex items-center gap-1.5 text-xs text-muted-foreground">
              <span className={cn('size-2.5 rounded-[3px]', LEAVE_TYPE_META[t].dot)} aria-hidden />
              {LEAVE_TYPE_META[t].short}
            </li>
          ))}
        </ul>
      </div>

      {view === 'chart' ? (
        <div className="h-64 px-2 pt-2 pb-4" role="img" aria-label={`Bar chart of leave days per month. ${formatDays(total)} days in total.`}>
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={data} margin={{ top: 8, right: 12, left: -18, bottom: 0 }} barCategoryGap="28%">
              <CartesianGrid vertical={false} stroke="var(--border)" strokeDasharray="0" />
              <XAxis dataKey="month" tickLine={false} axisLine={false} tick={{ fill: 'var(--muted-foreground)', fontSize: 12 }} />
              <YAxis allowDecimals={false} tickLine={false} axisLine={false} tick={{ fill: 'var(--muted-foreground)', fontSize: 12 }} />
              <Tooltip cursor={{ fill: 'var(--muted)', opacity: 0.6 }} content={(props) => <UsageTooltip {...props} />} />
              {LEAVE_TYPES.map((t, i) => (
                <Bar
                  key={t}
                  dataKey={KEY[t]}
                  name={LEAVE_TYPE_META[t].short}
                  stackId="days"
                  fill={LEAVE_TYPE_META[t].color}
                  stroke="var(--card)"
                  strokeWidth={2}
                  radius={i === LEAVE_TYPES.length - 1 ? [4, 4, 0, 0] : 0}
                  maxBarSize={28}
                />
              ))}
            </BarChart>
          </ResponsiveContainer>
        </div>
      ) : (
        <div className="overflow-x-auto px-5 pt-3 pb-5">
          <table className="w-full text-sm tabular-nums">
            <thead>
              <tr className="text-left text-xs text-muted-foreground">
                <th className="py-2 font-medium">Month</th>
                {LEAVE_TYPES.map((t) => (
                  <th key={t} className="py-2 text-right font-medium">{LEAVE_TYPE_META[t].short}</th>
                ))}
                <th className="py-2 text-right font-medium">Total</th>
              </tr>
            </thead>
            <tbody>
              {data.map((m) => {
                const rowTotal = m.earned + m.casual + m.flexi + m.sick
                return (
                  <tr key={m.month} className="border-t">
                    <td className="py-1.5">{m.month}</td>
                    {LEAVE_TYPES.map((t) => (
                      <td key={t} className="py-1.5 text-right">{formatDays(m[KEY[t]] as number)}</td>
                    ))}
                    <td className="py-1.5 text-right font-medium">{formatDays(rowTotal)}</td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
      )}
    </Card>
  )
}

function UsageTooltip({ active, payload, label }: TooltipContentProps<TooltipValueType, string | number>) {
  if (!active || !payload?.length) return null
  const rows = payload.filter((p) => Number(p.value) > 0)
  const total = payload.reduce((s, p) => s + Number(p.value ?? 0), 0)
  return (
    <div className="min-w-36 rounded-xl border bg-card px-3 py-2.5 text-xs shadow-lg">
      <p className="mb-1.5 font-semibold">{label}</p>
      {rows.length === 0 ? (
        <p className="text-muted-foreground">No leave taken</p>
      ) : (
        rows
          .slice()
          .reverse()
          .map((p) => (
            <p key={String(p.dataKey)} className="flex items-center justify-between gap-4 py-0.5">
              <span className="flex items-center gap-1.5 text-muted-foreground">
                <span className="size-2 rounded-full" style={{ background: p.color }} aria-hidden />
                {p.name}
              </span>
              <span className="font-medium tabular-nums">{formatDays(Number(p.value))}d</span>
            </p>
          ))
      )}
      {rows.length > 1 && (
        <p className="mt-1 flex justify-between border-t pt-1 font-semibold">
          <span>Total</span>
          <span className="tabular-nums">{formatDays(total)}d</span>
        </p>
      )}
    </div>
  )
}
