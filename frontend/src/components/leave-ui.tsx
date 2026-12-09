import type { ReactNode } from 'react'
import type { LucideIcon } from 'lucide-react'
import { LEAVE_TYPE_META, STATUS_META } from '@/lib/leave-meta'
import type { LeaveStatus, LeaveType } from '@/lib/types'
import { cn, formatDays } from '@/lib/utils'
import { Card } from './ui/card'

export function StatusBadge({ status }: { status: LeaveStatus }) {
  const meta = STATUS_META[status]
  return (
    <span
      className={cn(
        'inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-xs font-medium whitespace-nowrap ring-1 ring-inset',
        meta.className,
      )}
    >
      {meta.label}
    </span>
  )
}

/** Leave type = coloured dot + text in normal text colour (identity never relies on colour alone). */
export function LeaveTypeBadge({ type, className }: { type: LeaveType; className?: string }) {
  const meta = LEAVE_TYPE_META[type]
  return (
    <span className={cn('inline-flex items-center gap-1.5 text-sm whitespace-nowrap', className)}>
      <span className={cn('size-2 rounded-full', meta.dot)} aria-hidden />
      {meta.short}
    </span>
  )
}

export function BalanceCard({ type, balance }: { type: LeaveType; balance: number }) {
  const meta = LEAVE_TYPE_META[type]
  const Icon = meta.icon
  return (
    <Card className="relative overflow-hidden p-4 sm:p-5">
      <div className="absolute inset-x-0 top-0 h-1" style={{ background: meta.color }} aria-hidden />
      <div className="flex items-center justify-between">
        <span className="truncate text-sm font-medium text-muted-foreground">{meta.label}</span>
        <span
          className="grid size-8 shrink-0 place-items-center rounded-lg"
          style={{ background: `color-mix(in oklab, ${meta.color} 14%, transparent)`, color: meta.color }}
        >
          <Icon className="size-4" />
        </span>
      </div>
      <p className="mt-3 text-3xl font-semibold tracking-tight tabular-nums">{formatDays(balance)}</p>
      <p className="mt-0.5 text-xs text-muted-foreground">{balance === 1 ? 'day' : 'days'} available</p>
    </Card>
  )
}

export function StatCard({
  label,
  value,
  hint,
  icon: Icon,
  tone = 'default',
}: {
  label: string
  value: ReactNode
  hint?: ReactNode
  icon: LucideIcon
  tone?: 'default' | 'warning' | 'success'
}) {
  return (
    <Card className="p-4 sm:p-5">
      <div className="flex items-center justify-between">
        <span className="truncate text-sm font-medium text-muted-foreground">{label}</span>
        <span
          className={cn(
            'grid size-8 shrink-0 place-items-center rounded-lg',
            tone === 'default' && 'bg-accent text-accent-foreground',
            tone === 'warning' && 'bg-amber-100 text-amber-700 dark:bg-amber-400/15 dark:text-amber-300',
            tone === 'success' && 'bg-emerald-100 text-emerald-700 dark:bg-emerald-400/15 dark:text-emerald-300',
          )}
        >
          <Icon className="size-4" />
        </span>
      </div>
      <p className="mt-3 text-3xl font-semibold tracking-tight tabular-nums">{value}</p>
      {hint && <p className="mt-0.5 text-xs text-muted-foreground">{hint}</p>}
    </Card>
  )
}
