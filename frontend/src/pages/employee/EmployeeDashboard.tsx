import { Link } from 'react-router-dom'
import { CalendarClock, CalendarPlus, Hourglass, Plane } from 'lucide-react'
import { useEmployeeDashboard } from '@/api/hooks'
import { useAuth } from '@/context/AuthContext'
import { errorMessage } from '@/lib/api'
import { greeting, formatDays } from '@/lib/utils'
import { BalanceCard, StatCard } from '@/components/leave-ui'
import { LeaveRow } from '@/components/LeaveRow'
import { MonthlyUsageChart } from '@/components/charts/MonthlyUsageChart'
import { Button } from '@/components/ui/button'
import { Card, CardHeader } from '@/components/ui/card'
import { EmptyState, ErrorState, PageHeader } from '@/components/ui/misc'
import { PageSkeleton } from '@/components/layout/AppLayout'

export default function EmployeeDashboard() {
  const { user } = useAuth()
  const { data, isLoading, error, refetch } = useEmployeeDashboard()

  if (isLoading) return <PageSkeleton />
  if (error || !data) return <ErrorState message={errorMessage(error)} onRetry={refetch} />

  const totalAvailable = data.balances.reduce((s, b) => s + b.balance, 0)

  return (
    <div className="animate-in">
      <PageHeader
        title={`${greeting()}, ${user?.fullName.split(' ')[0]}`}
        description={
          user?.managerName ? `You report to ${user.managerName}.` : 'You are at the top of the organisation.'
        }
        actions={
          <Link to="/apply">
            <Button>
              <CalendarPlus className="size-4" /> Apply leave
            </Button>
          </Link>
        }
      />

      <section aria-label="Leave balances" className="grid grid-cols-2 gap-3 sm:gap-4 xl:grid-cols-4">
        {data.balances.map((b) => (
          <BalanceCard key={b.leaveType} type={b.leaveType} balance={b.balance} />
        ))}
      </section>

      <section className="mt-4 grid gap-4 sm:grid-cols-3">
        <StatCard label="Total available" value={formatDays(totalAvailable)} hint="days across all types" icon={CalendarClock} />
        <StatCard
          label="Awaiting decision"
          value={data.pendingRequests}
          hint={data.pendingRequests === 1 ? 'request with your manager' : 'requests with your manager'}
          icon={Hourglass}
          tone={data.pendingRequests ? 'warning' : 'default'}
        />
        <StatCard label="Taken this year" value={formatDays(data.daysTakenThisYear)} hint="approved days" icon={Plane} tone="success" />
      </section>

      <section className="mt-4 grid gap-4 lg:grid-cols-[1.6fr_1fr]">
        <MonthlyUsageChart data={data.monthlyUsage} />
        <Card>
          <CardHeader
            title="Upcoming leave"
            description="Pending and approved"
            action={
              <Link to="/leaves" className="text-xs font-medium text-primary hover:underline">
                View all
              </Link>
            }
          />
          {data.upcoming.length === 0 ? (
            <EmptyState
              icon={Plane}
              title="Nothing planned"
              description="Everyone needs a break. Plan your next one!"
              action={
                <Link to="/apply">
                  <Button size="sm" variant="outline">Plan a leave</Button>
                </Link>
              }
            />
          ) : (
            <ul className="divide-y px-5 pb-2">
              {data.upcoming.map((l) => (
                <LeaveRow key={l.id} leave={l} />
              ))}
            </ul>
          )}
        </Card>
      </section>
    </div>
  )
}
