import { NavLink } from 'react-router-dom'
import {
  ArrowLeftRight,
  CalendarDays,
  CalendarPlus,
  Inbox,
  LayoutDashboard,
  ListChecks,
  Network,
  PartyPopper,
  Shield,
  UserPlus,
  Users,
  Wallet,
  type LucideIcon,
} from 'lucide-react'
import { useAuth } from '@/context/AuthContext'
import { useApprovals } from '@/api/hooks'
import { cn } from '@/lib/utils'
import { Logo } from './Logo'

interface Item {
  to: string
  label: string
  icon: LucideIcon
  badge?: number
  end?: boolean
}

export function Sidebar({ onNavigate }: { onNavigate?: () => void }) {
  const { user, portal, switchPortal } = useAuth()
  const managerView = portal === 'MANAGER'
  const approvals = useApprovals(managerView)
  const pending = managerView ? approvals.data?.totalElements ?? 0 : 0

  const personal: Item[] = [
    { to: '/dashboard', label: managerView ? 'My dashboard' : 'Dashboard', icon: LayoutDashboard },
    { to: '/apply', label: 'Apply leave', icon: CalendarPlus },
    { to: '/leaves', label: 'My leaves', icon: ListChecks },
    { to: '/balances', label: 'Balance & history', icon: Wallet },
  ]
  const team: Item[] = [
    { to: '/manager', label: 'Team overview', icon: LayoutDashboard, end: true },
    { to: '/manager/approvals', label: 'Approvals', icon: Inbox, badge: pending },
    { to: '/manager/team', label: 'My team', icon: Users, end: true },
    { to: '/manager/calendar', label: 'Team calendar', icon: CalendarDays },
    { to: '/manager/team/new', label: 'Add employee', icon: UserPlus },
  ]
  const company: Item[] = [
    { to: '/holidays', label: 'Holidays', icon: PartyPopper },
    { to: '/org-chart', label: 'Org chart', icon: Network },
    ...(user?.role === 'ADMIN' && managerView ? [{ to: '/admin', label: 'Administration', icon: Shield }] : []),
  ]

  return (
    <nav className="flex h-full flex-col gap-6 px-3 py-5" aria-label="Main">
      <div className="px-2">
        <Logo />
      </div>

      <div className="flex-1 space-y-6 overflow-y-auto">
        {managerView && <Section title="Team" items={team} onNavigate={onNavigate} />}
        <Section title={managerView ? 'My space' : 'Menu'} items={personal} onNavigate={onNavigate} />
        <Section title="Company" items={company} onNavigate={onNavigate} />
      </div>

      {user?.canManage && (
        <button
          onClick={() => {
            switchPortal(managerView ? 'EMPLOYEE' : 'MANAGER')
            onNavigate?.()
          }}
          className="group flex cursor-pointer items-center gap-3 rounded-xl border bg-card p-3 text-left shadow-xs transition-colors hover:bg-muted/60"
        >
          <span className="grid size-8 place-items-center rounded-lg bg-accent text-accent-foreground">
            <ArrowLeftRight className="size-4" />
          </span>
          <span className="min-w-0">
            <span className="block text-xs text-muted-foreground">You're in the {managerView ? 'manager' : 'employee'} portal</span>
            <span className="block text-sm font-medium">Switch to {managerView ? 'employee' : 'manager'} view</span>
          </span>
        </button>
      )}
    </nav>
  )
}

function Section({ title, items, onNavigate }: { title: string; items: Item[]; onNavigate?: () => void }) {
  return (
    <div>
      <p className="mb-1.5 px-3 text-[11px] font-semibold tracking-wider text-muted-foreground/80 uppercase">{title}</p>
      <ul className="space-y-0.5">
        {items.map((item) => (
          <li key={item.to}>
            <NavLink
              to={item.to}
              end={item.end}
              onClick={onNavigate}
              className={({ isActive }) =>
                cn(
                  'flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors',
                  isActive
                    ? 'bg-accent text-accent-foreground'
                    : 'text-muted-foreground hover:bg-muted hover:text-foreground',
                )
              }
            >
              <item.icon className="size-4 shrink-0" />
              <span className="flex-1">{item.label}</span>
              {!!item.badge && (
                <span className="rounded-full bg-primary px-1.5 text-[11px] leading-5 font-semibold text-primary-foreground tabular-nums">
                  {item.badge}
                </span>
              )}
            </NavLink>
          </li>
        ))}
      </ul>
    </div>
  )
}
