import { useState } from 'react'
import { format, isPast, parseISO } from 'date-fns'
import { ChevronLeft, ChevronRight, PartyPopper, Plus, Trash2 } from 'lucide-react'
import { toast } from 'sonner'
import { useCreateHoliday, useDeleteHoliday, useHolidays } from '@/api/hooks'
import { useAuth } from '@/context/AuthContext'
import { errorMessage } from '@/lib/api'
import { cn } from '@/lib/utils'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Input } from '@/components/ui/form'
import { EmptyState, PageHeader, Skeleton } from '@/components/ui/misc'

export default function HolidaysPage() {
  const { user } = useAuth()
  const isAdmin = user?.role === 'ADMIN'
  const [year, setYear] = useState(new Date().getFullYear())
  const { data, isLoading } = useHolidays(year)
  const create = useCreateHoliday()
  const remove = useDeleteHoliday()
  const [date, setDate] = useState('')
  const [name, setName] = useState('')

  const add = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!date || !name.trim()) return
    try {
      await create.mutateAsync({ date, name: name.trim() })
      toast.success('Holiday added')
      setDate('')
      setName('')
    } catch (err) {
      toast.error(errorMessage(err))
    }
  }

  return (
    <div className="animate-in mx-auto max-w-3xl">
      <PageHeader
        title="Public holidays"
        description="These days are never deducted from your leave balance."
        actions={
          <div className="flex items-center gap-1">
            <Button variant="outline" size="icon" onClick={() => setYear((y) => y - 1)} aria-label="Previous year">
              <ChevronLeft className="size-4" />
            </Button>
            <span className="w-16 text-center text-sm font-semibold tabular-nums">{year}</span>
            <Button variant="outline" size="icon" onClick={() => setYear((y) => y + 1)} aria-label="Next year">
              <ChevronRight className="size-4" />
            </Button>
          </div>
        }
      />

      {isAdmin && (
        <Card className="mb-4 p-4">
          <form onSubmit={add} className="flex flex-col gap-2 sm:flex-row">
            <Input type="date" value={date} onChange={(e) => setDate(e.target.value)} className="sm:w-44" aria-label="Holiday date" required />
            <Input value={name} onChange={(e) => setName(e.target.value)} placeholder="Holiday name" aria-label="Holiday name" required maxLength={100} />
            <Button type="submit" loading={create.isPending}>
              <Plus className="size-4" /> Add
            </Button>
          </form>
        </Card>
      )}

      <Card className="overflow-hidden">
        {isLoading ? (
          <div className="space-y-2 p-5">
            {Array.from({ length: 5 }).map((_, i) => (
              <Skeleton key={i} className="h-12" />
            ))}
          </div>
        ) : !data?.length ? (
          <EmptyState icon={PartyPopper} title={`No holidays configured for ${year}`} />
        ) : (
          <ul className="divide-y">
            {data.map((h) => {
              const d = parseISO(h.date)
              const past = isPast(d)
              return (
                <li key={h.id} className={cn('flex items-center gap-4 px-5 py-3', past && 'opacity-55')}>
                  <div className="w-12 text-center">
                    <p className="text-[11px] font-semibold text-primary uppercase">{format(d, 'MMM')}</p>
                    <p className="text-xl leading-tight font-semibold">{format(d, 'd')}</p>
                  </div>
                  <div className="flex-1">
                    <p className="font-medium">{h.name}</p>
                    <p className="text-xs text-muted-foreground">{format(d, 'EEEE')}</p>
                  </div>
                  {isAdmin && (
                    <Button
                      variant="ghost"
                      size="icon"
                      aria-label={`Delete ${h.name}`}
                      onClick={() =>
                        remove.mutate(h.id, {
                          onSuccess: () => toast.success('Holiday removed'),
                          onError: (e) => toast.error(errorMessage(e)),
                        })
                      }
                    >
                      <Trash2 className="size-4" />
                    </Button>
                  )}
                </li>
              )
            })}
          </ul>
        )}
      </Card>
    </div>
  )
}
