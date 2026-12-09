import { Briefcase, Coffee, Sparkles, Stethoscope, type LucideIcon } from 'lucide-react'
import type { LeaveStatus, LeaveType, TransactionType } from './types'

/** Fixed order + fixed colour per leave type, used everywhere (cards, badges, charts, calendar). */
export const LEAVE_TYPES: LeaveType[] = ['EARNED', 'CASUAL', 'FLEXI', 'SICK']

export const LEAVE_TYPE_META: Record<
  LeaveType,
  { label: string; short: string; icon: LucideIcon; color: string; dot: string; description: string }
> = {
  EARNED: {
    label: 'Earned Leave',
    short: 'Earned',
    icon: Briefcase,
    color: 'var(--type-earned)',
    dot: 'bg-type-earned',
    description: 'Planned vacations and long breaks',
  },
  CASUAL: {
    label: 'Casual Leave',
    short: 'Casual',
    icon: Coffee,
    color: 'var(--type-casual)',
    dot: 'bg-type-casual',
    description: 'Short personal errands',
  },
  FLEXI: {
    label: 'Flexi Leave',
    short: 'Flexi',
    icon: Sparkles,
    color: 'var(--type-flexi)',
    dot: 'bg-type-flexi',
    description: 'Festivals & optional holidays (granted by manager)',
  },
  SICK: {
    label: 'Sick Leave',
    short: 'Sick',
    icon: Stethoscope,
    color: 'var(--type-sick)',
    dot: 'bg-type-sick',
    description: 'Illness or medical appointments',
  },
}

export const STATUS_META: Record<LeaveStatus, { label: string; className: string }> = {
  PENDING: {
    label: 'Pending',
    className: 'bg-amber-50 text-amber-800 ring-amber-600/20 dark:bg-amber-400/10 dark:text-amber-300 dark:ring-amber-400/25',
  },
  APPROVED: {
    label: 'Approved',
    className: 'bg-emerald-50 text-emerald-800 ring-emerald-600/20 dark:bg-emerald-400/10 dark:text-emerald-300 dark:ring-emerald-400/25',
  },
  REJECTED: {
    label: 'Rejected',
    className: 'bg-red-50 text-red-800 ring-red-600/20 dark:bg-red-400/10 dark:text-red-300 dark:ring-red-400/25',
  },
  CANCELLED: {
    label: 'Cancelled',
    className: 'bg-zinc-100 text-zinc-700 ring-zinc-500/20 dark:bg-zinc-400/10 dark:text-zinc-300 dark:ring-zinc-400/25',
  },
  CANCELLATION_PENDING: {
    label: 'Cancellation pending',
    className: 'bg-orange-50 text-orange-800 ring-orange-600/20 dark:bg-orange-400/10 dark:text-orange-300 dark:ring-orange-400/25',
  },
}

export const TRANSACTION_LABEL: Record<TransactionType, string> = {
  OPENING_BALANCE: 'Opening balance',
  LEAVE_APPLIED: 'Leave applied',
  LEAVE_REJECTED_REFUND: 'Rejected – refunded',
  LEAVE_CANCELLED_REFUND: 'Cancelled – refunded',
  MANAGER_GRANT: 'Granted by manager',
  MONTHLY_ACCRUAL: 'Monthly accrual',
}
