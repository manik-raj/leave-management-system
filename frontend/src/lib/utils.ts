import { clsx, type ClassValue } from 'clsx'
import { twMerge } from 'tailwind-merge'
import { format, formatDistanceToNow, isSameDay, parseISO } from 'date-fns'

/** Merge Tailwind classes, letting later ones win (e.g. cn('px-2', cond && 'px-4')). */
export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs))
}

export const toIsoDate = (d: Date) => format(d, 'yyyy-MM-dd')

export function formatDate(iso: string, pattern = 'd MMM yyyy') {
  return format(parseISO(iso), pattern)
}

export function formatRange(start: string, end: string) {
  const s = parseISO(start)
  const e = parseISO(end)
  if (isSameDay(s, e)) return format(s, 'EEE, d MMM yyyy')
  if (s.getFullYear() === e.getFullYear()) {
    return s.getMonth() === e.getMonth()
      ? `${format(s, 'd')} – ${format(e, 'd MMM yyyy')}`
      : `${format(s, 'd MMM')} – ${format(e, 'd MMM yyyy')}`
  }
  return `${format(s, 'd MMM yyyy')} – ${format(e, 'd MMM yyyy')}`
}

export function timeAgo(iso: string) {
  return formatDistanceToNow(parseISO(iso), { addSuffix: true })
}

/** 2 -> "2", 2.5 -> "2.5" */
export function formatDays(n: number) {
  return Number.isInteger(n) ? String(n) : n.toFixed(1)
}

export function pluralDays(n: number) {
  return `${formatDays(n)} ${n === 1 ? 'day' : 'days'}`
}

export function initials(name: string) {
  return name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((p) => p[0]?.toUpperCase())
    .join('')
}

export function greeting(date = new Date()) {
  const h = date.getHours()
  if (h < 12) return 'Good morning'
  if (h < 17) return 'Good afternoon'
  return 'Good evening'
}
