import { Link } from 'react-router-dom'
import { ArrowRight, CalendarDays, Inbox, Palmtree, UserPlus, Users } from 'lucide-react'
import { useManagerDashboard } from '@/api/hooks'
import { useAuth } from '@/context/AuthContext'
import { errorMessage } from '@/lib/api'
import { LEAVE_TYPE_META } from '@/lib/leave-meta'
import { formatDays, formatRange, greeting } from '@/lib/utils'
import { StatCard } from '@/components/leave-ui'
import { LeaveRow } from '@/components/LeaveRow'
import { TypeBreakdown } from '@/components/charts/TypeBreakdown'
import { Button } from '@/components/ui/button'
import { Card, CardHeader } from '@/components/ui/card'
import { Avatar, EmptyState, ErrorState, PageHeader } from '@/components/ui/misc'
import { PageSkeleton } from '@/components/layout/AppLayout'

export default function ManagerDashboard() {
  const { user } = useAuth()
  const { data, isLoading, error, refetch } = useManagerDashboard()

  if (isLoading) return <PageSkeleton />
  if (error || !data) return <ErrorState message={errorMessage(error)} onRetry={refetch} />

  return (
    <div className="animate-in">
      <PageHeader
        title={`${greeting()}, ${user?.fullName.split(' ')[0]}`}
        description="Here's what's happening with your team."
        actions={
          <>
            <Link to="/manager/team/new">
              <Button variant="outline">
                <UserPlus className="size-4" /> Add employee
              </Button>
            </Link>
            <Link to="/manager/approvals">
              <Button>
                <Inbox className="size-4" /> Review requests
              </Button>
            </Link>
          </>
        }
      />

      {data.pendingApprovals > 0 && (
        <Link
          to="/manager/approvals"
          className="mb-4 flex items-center gap-3 rounded-2xl border border-amber-300/60 bg-amber-50 px-5 py-3.5 text-sm text-amber-900 transition-colors hover:bg-amber-100/70 dark:border-amber-400/20 dark:bg-amber-400/10 dark:text-amber-200"
        >
          <Inbox className="size-4 shrink-0" />
          <span className="flex-1">
            <strong>{data.pendingApprovals}</strong> {data.pendingApprovals === 1 ? 'request is' : 'requests are'} waiting for your decision.
          </span>
          <ArrowRight className="size-4" />
        </Link>
      )}

      <section className="grid grid-cols-2 gap-3 sm:gap-4 xl:grid-cols-4">
        <StatCard label="Direct reports" value={data.teamSize} hint="people in your team" icon={Users} />
        <StatCard
          label="Pending approvals"
          value={data.pendingApprovals}
          hint="incl. cancellation requests"
          icon={Inbox}
          tone={data.pendingApprovals ? 'warning' : 'default'}
        />
        <StatCard label="Out today" value={data.onLeaveToday.length} hint="on approved leave" icon={Palmtree} />
        <StatCard label="Team leave this year" value={formatDays(data.teamDaysThisYear)} hint="approved days" icon={CalendarDays} tone="success" />
      </section>

      <section className="mt-4 grid gap-4 lg:grid-cols-3">
        <Card>
          <CardHeader title="Who's out today" description={new Date().toLocaleDateString(undefined, { weekday: 'long', day: 'numeric', month: 'long' })} />
          {data.onLeaveToday.length === 0 ? (
            <EmptyState icon={Users} title="Everyone's in" description="No one on your team is on leave today." />
          ) : (
            <ul className="space-y-3 p-5">
              {data.onLeaveToday.map((l) => (
                <li key={l.id} className="flex items-center gap-3">
                  <Avatar name={l.employeeName} />
                  <div className="min-w-0 flex-1">
                    <p className="truncate text-sm font-medium">{l.employeeName}</p>
                    <p className="truncate text-xs text-muted-foreground">
                      {LEAVE_TYPE_META[l.leaveType].short} · until {formatRange(l.endDate, l.endDate)}
                    </p>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </Card>

        <Card>
          <CardHeader
            title="Coming up"
            description="Next 30 days"
            action={
              <Link to="/manager/calendar" className="text-xs font-medium text-primary hover:underline">
                Calendar
              </Link>
            }
          />
          {data.upcoming.length === 0 ? (
            <EmptyState icon={CalendarDays} title="No upcoming leave" />
          ) : (
            <ul className="divide-y px-5 pb-2">
              {data.upcoming.map((l) => (
                <LeaveRow key={l.id} leave={l} showEmployee />
              ))}
            </ul>
          )}
        </Card>

        <Card>
          <CardHeader title="Leave by type" description={`Team's approved days in ${new Date().getFullYear()}`} />
          <div className="p-5">
            {data.teamDaysThisYear === 0 ? (
              <p className="py-8 text-center text-sm text-muted-foreground">No approved leave yet this year.</p>
            ) : (
              <TypeBreakdown data={data.typeDistribution} />
            )}
          </div>
        </Card>
      </section>
    </div>
  )
}
