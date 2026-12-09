import { useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Controller, useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { addDays, isBefore, parseISO } from 'date-fns'
import { AlertCircle, CalendarRange, CheckCircle2, Info, PartyPopper } from 'lucide-react'
import { toast } from 'sonner'
import { useApplyLeave, useBalances, useHolidays, useLeavePreview } from '@/api/hooks'
import { errorMessage } from '@/lib/api'
import { applyLeaveSchema, type ApplyLeaveValues } from '@/lib/schemas'
import { LEAVE_TYPES, LEAVE_TYPE_META } from '@/lib/leave-meta'
import type { LeaveType } from '@/lib/types'
import { cn, formatDate, formatDays, pluralDays, toIsoDate } from '@/lib/utils'
import { Button } from '@/components/ui/button'
import { Card, CardHeader } from '@/components/ui/card'
import { Field, Input, Textarea } from '@/components/ui/form'
import { PageHeader, Skeleton } from '@/components/ui/misc'

type Values = ApplyLeaveValues

/** Debounce a value so the preview isn't requested on every keystroke. */
function useDebounced<T>(value: T, ms = 300) {
  const [v, setV] = useState(value)
  useEffect(() => {
    const id = setTimeout(() => setV(value), ms)
    return () => clearTimeout(id)
  }, [value, ms])
  return v
}

export default function ApplyLeavePage() {
  const navigate = useNavigate()
  const balances = useBalances()
  const apply = useApplyLeave()
  const holidays = useHolidays(new Date().getFullYear())
  const nextYearHolidays = useHolidays(new Date().getFullYear() + 1)
  const today = toIsoDate(new Date())
  const schema = useMemo(() => applyLeaveSchema(today), [today])

  const {
    register,
    handleSubmit,
    control,
    watch,
    setValue,
    formState: { errors },
  } = useForm<Values>({
    resolver: zodResolver(schema),
    defaultValues: { startDate: today, endDate: today, halfDay: false, reason: '' },
  })

  const [leaveType, startDate, endDate, halfDay, reason] = watch(['leaveType', 'startDate', 'endDate', 'halfDay', 'reason'])
  const singleDay = !!startDate && startDate === endDate
  useEffect(() => {
    if (!singleDay && halfDay) setValue('halfDay', false)
  }, [singleDay, halfDay, setValue])

  const validRange = !!startDate && !!endDate && endDate >= startDate && startDate >= today
  const dStart = useDebounced(startDate)
  const dEnd = useDebounced(endDate)
  const preview = useLeavePreview(dStart, dEnd, halfDay, validRange && dEnd >= dStart)
  const days = preview.data?.days

  const available = balances.data?.find((b) => b.leaveType === leaveType)?.balance
  const insufficient = days !== undefined && available !== undefined && days > available

  const upcomingHolidays = [...(holidays.data ?? []), ...(nextYearHolidays.data ?? [])]
    .filter((h) => !isBefore(parseISO(h.date), new Date()) && isBefore(parseISO(h.date), addDays(new Date(), 120)))
    .slice(0, 6)

  const onSubmit = async (values: Values) => {
    try {
      await apply.mutateAsync({ ...values, reason: values.reason.trim() })
      toast.success('Leave request submitted', { description: 'Your manager has been notified.' })
      navigate('/leaves')
    } catch (e) {
      toast.error(errorMessage(e, 'Could not submit the request'))
    }
  }

  return (
    <div className="animate-in">
      <PageHeader title="Apply for leave" description="Days are reserved from your balance as soon as you apply." />

      <div className="grid gap-6 lg:grid-cols-[1fr_20rem]">
        <form onSubmit={handleSubmit(onSubmit)} noValidate>
          <Card className="p-6">
            <fieldset>
              <legend className="text-sm font-medium">Leave type</legend>
              <Controller
                control={control}
                name="leaveType"
                render={({ field }) => (
                  <div role="radiogroup" className="mt-2 grid gap-3 sm:grid-cols-2">
                    {LEAVE_TYPES.map((t) => {
                      const meta = LEAVE_TYPE_META[t]
                      const bal = balances.data?.find((b) => b.leaveType === t)?.balance
                      const selected = field.value === t
                      return (
                        <TypeOption
                          key={t}
                          type={t}
                          selected={selected}
                          balance={bal}
                          onSelect={() => field.onChange(t)}
                          label={meta.label}
                          description={meta.description}
                        />
                      )
                    })}
                  </div>
                )}
              />
              {errors.leaveType && <p className="mt-2 text-xs font-medium text-destructive">{errors.leaveType.message}</p>}
            </fieldset>

            <div className="mt-6 grid gap-4 sm:grid-cols-2">
              <Field label="From" error={errors.startDate?.message}>
                {(p) => <Input {...p} type="date" min={today} {...register('startDate')} />}
              </Field>
              <Field label="To" error={errors.endDate?.message}>
                {(p) => <Input {...p} type="date" min={startDate || today} {...register('endDate')} />}
              </Field>
            </div>

            <label
              className={cn(
                'mt-4 flex items-center gap-3 rounded-xl border p-3 text-sm',
                singleDay ? 'cursor-pointer' : 'cursor-not-allowed opacity-50',
              )}
            >
              <input type="checkbox" className="size-4 accent-[var(--primary)]" disabled={!singleDay} {...register('halfDay')} />
              <span>
                <span className="font-medium">Half day</span>
                <span className="block text-xs text-muted-foreground">Only for single-day leave · counts as 0.5 day</span>
              </span>
            </label>

            <Field
              className="mt-6"
              label="Reason"
              error={errors.reason?.message}
              hint={`${reason?.length ?? 0}/500`}
            >
              {(p) => <Textarea {...p} maxLength={500} placeholder="e.g. Family function in Hyderabad" {...register('reason')} />}
            </Field>

            <div className="mt-6 flex flex-col-reverse gap-3 border-t pt-5 sm:flex-row sm:items-center sm:justify-between">
              <Summary
                loading={preview.isFetching}
                days={validRange ? days : undefined}
                available={leaveType ? available : undefined}
                insufficient={insufficient}
              />
              <Button type="submit" size="lg" loading={apply.isPending} disabled={insufficient || days === 0}>
                Submit request
              </Button>
            </div>
          </Card>
        </form>

        <aside className="space-y-4">
          <Card>
            <CardHeader title="How it works" />
            <ul className="space-y-3 p-5 text-sm text-muted-foreground">
              <li className="flex gap-2.5"><CalendarRange className="mt-0.5 size-4 shrink-0 text-primary" /> Weekends and public holidays are never deducted.</li>
              <li className="flex gap-2.5"><Info className="mt-0.5 size-4 shrink-0 text-primary" /> Days are held when you apply and returned if the request is rejected or cancelled.</li>
              <li className="flex gap-2.5"><CheckCircle2 className="mt-0.5 size-4 shrink-0 text-primary" /> Pending requests can be withdrawn anytime; approved ones need your manager's OK.</li>
            </ul>
          </Card>
          <Card>
            <CardHeader title="Upcoming holidays" description="Next 4 months" />
            <div className="p-5 pt-3">
              {holidays.isLoading ? (
                <Skeleton className="h-24" />
              ) : upcomingHolidays.length === 0 ? (
                <p className="text-sm text-muted-foreground">No public holidays coming up.</p>
              ) : (
                <ul className="space-y-2.5">
                  {upcomingHolidays.map((h) => (
                    <li key={h.id} className="flex items-center gap-2.5 text-sm">
                      <PartyPopper className="size-4 text-muted-foreground" />
                      <span className="flex-1">{h.name}</span>
                      <span className="text-xs text-muted-foreground tabular-nums">{formatDate(h.date, 'EEE, d MMM')}</span>
                    </li>
                  ))}
                </ul>
              )}
            </div>
          </Card>
        </aside>
      </div>
    </div>
  )
}

function TypeOption({
  type,
  label,
  description,
  balance,
  selected,
  onSelect,
}: {
  type: LeaveType
  label: string
  description: string
  balance?: number
  selected: boolean
  onSelect: () => void
}) {
  const meta = LEAVE_TYPE_META[type]
  const Icon = meta.icon
  const empty = balance !== undefined && balance <= 0
  return (
    <button
      type="button"
      role="radio"
      aria-checked={selected}
      onClick={onSelect}
      className={cn(
        'flex cursor-pointer items-start gap-3 rounded-xl border p-3.5 text-left transition-all',
        selected ? 'border-primary bg-accent/50 ring-3 ring-primary/15' : 'hover:bg-muted/50',
      )}
    >
      <span
        className="grid size-9 shrink-0 place-items-center rounded-lg"
        style={{ background: `color-mix(in oklab, ${meta.color} 14%, transparent)`, color: meta.color }}
      >
        <Icon className="size-4" />
      </span>
      <span className="min-w-0 flex-1">
        <span className="flex items-center justify-between gap-2">
          <span className="text-sm font-medium">{label}</span>
          {balance !== undefined && (
            <span className={cn('text-xs font-medium tabular-nums', empty ? 'text-destructive' : 'text-muted-foreground')}>
              {formatDays(balance)} left
            </span>
          )}
        </span>
        <span className="mt-0.5 block text-xs text-muted-foreground">{description}</span>
      </span>
    </button>
  )
}

function Summary({
  loading,
  days,
  available,
  insufficient,
}: {
  loading: boolean
  days?: number
  available?: number
  insufficient: boolean
}) {
  if (days === undefined) return <p className="text-sm text-muted-foreground">Pick your dates to see how many days this uses.</p>
  if (days === 0)
    return (
      <p className="flex items-center gap-2 text-sm text-warning">
        <AlertCircle className="size-4" /> These dates are weekends/holidays only - no leave needed.
      </p>
    )
  return (
    <div className={cn('text-sm transition-opacity', loading && 'opacity-60')} aria-live="polite">
      <p>
        Uses <span className="font-semibold tabular-nums">{pluralDays(days)}</span>
        {available !== undefined && (
          <>
            {' '}· balance after{' '}
            <span className={cn('font-semibold tabular-nums', insufficient && 'text-destructive')}>
              {formatDays(available - days)}
            </span>
          </>
        )}
      </p>
      {insufficient && <p className="mt-0.5 text-xs text-destructive">Not enough balance for this leave type.</p>}
      {available === undefined && <p className="mt-0.5 text-xs text-muted-foreground">Select a leave type to check your balance.</p>}
    </div>
  )
}

