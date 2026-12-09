import { Suspense, useCallback, useRef, useState } from 'react'
import { Link, Outlet } from 'react-router-dom'
import { LogOut, Menu, Moon, Sun, UserRound, X } from 'lucide-react'
import { useAuth } from '@/context/AuthContext'
import { useTheme } from '@/context/ThemeContext'
import { Button } from '../ui/button'
import { Avatar, Skeleton } from '../ui/misc'
import { NotificationBell } from './NotificationBell'
import { Sidebar } from './Sidebar'
import { useClickOutside } from './use-click-outside'

export function AppLayout() {
  const [mobileOpen, setMobileOpen] = useState(false)

  return (
    <div className="min-h-dvh lg:pl-64">
      {/* Desktop sidebar */}
      <aside className="fixed inset-y-0 left-0 hidden w-64 border-r bg-card/60 backdrop-blur lg:block">
        <Sidebar />
      </aside>

      {/* Mobile drawer */}
      {mobileOpen && (
        <div className="fixed inset-0 z-50 lg:hidden">
          <div className="absolute inset-0 bg-zinc-950/50" onClick={() => setMobileOpen(false)} aria-hidden />
          <aside className="animate-in absolute inset-y-0 left-0 w-72 border-r bg-card shadow-xl">
            <button
              className="absolute top-5 right-3 rounded-lg p-1.5 text-muted-foreground hover:bg-muted"
              onClick={() => setMobileOpen(false)}
              aria-label="Close menu"
            >
              <X className="size-4" />
            </button>
            <Sidebar onNavigate={() => setMobileOpen(false)} />
          </aside>
        </div>
      )}

      <Topbar onMenu={() => setMobileOpen(true)} />

      <main className="mx-auto max-w-7xl px-4 py-6 sm:px-6 lg:px-8 lg:py-8">
        {/* lazy-loaded pages suspend here, keeping the shell visible */}
        <Suspense fallback={<PageSkeleton />}>
          <Outlet />
        </Suspense>
      </main>
    </div>
  )
}

function Topbar({ onMenu }: { onMenu: () => void }) {
  const { theme, toggle } = useTheme()
  return (
    <header className="sticky top-0 z-30 flex h-16 items-center gap-2 border-b bg-background/80 px-4 backdrop-blur-md sm:px-6 lg:px-8">
      <Button variant="ghost" size="icon" className="lg:hidden" onClick={onMenu} aria-label="Open menu">
        <Menu className="size-5" />
      </Button>
      <div className="flex-1" />
      <Button variant="ghost" size="icon" onClick={toggle} aria-label={`Switch to ${theme === 'dark' ? 'light' : 'dark'} mode`}>
        {theme === 'dark' ? <Sun className="size-[18px]" /> : <Moon className="size-[18px]" />}
      </Button>
      <NotificationBell />
      <UserMenu />
    </header>
  )
}

function UserMenu() {
  const { user, logout } = useAuth()
  const [open, setOpen] = useState(false)
  const ref = useRef<HTMLDivElement>(null)
  const close = useCallback(() => setOpen(false), [])
  useClickOutside(ref, open, close)
  if (!user) return null

  return (
    <div className="relative ml-1" ref={ref}>
      <button
        onClick={() => setOpen((o) => !o)}
        aria-expanded={open}
        aria-haspopup="menu"
        className="flex cursor-pointer items-center gap-2.5 rounded-xl py-1 pr-2 pl-1 hover:bg-muted"
      >
        <Avatar name={user.fullName} size="sm" />
        <span className="hidden text-left sm:block">
          <span className="block text-sm leading-tight font-medium">{user.fullName}</span>
          <span className="block text-xs leading-tight text-muted-foreground capitalize">{user.role.toLowerCase()}</span>
        </span>
      </button>
      {open && (
        <div role="menu" className="animate-in absolute right-0 z-40 mt-2 w-56 overflow-hidden rounded-xl border bg-card p-1 shadow-xl">
          <div className="border-b px-3 py-2.5">
            <p className="truncate text-sm font-medium">{user.fullName}</p>
            <p className="truncate text-xs text-muted-foreground">@{user.username}</p>
          </div>
          <Link
            role="menuitem"
            to="/profile"
            onClick={close}
            className="mt-1 flex items-center gap-2 rounded-lg px-3 py-2 text-sm hover:bg-muted"
          >
            <UserRound className="size-4" /> Profile & password
          </Link>
          <button
            role="menuitem"
            onClick={logout}
            className="flex w-full cursor-pointer items-center gap-2 rounded-lg px-3 py-2 text-sm text-destructive hover:bg-muted"
          >
            <LogOut className="size-4" /> Log out
          </button>
        </div>
      )}
    </div>
  )
}

export function PageSkeleton() {
  return (
    <div className="space-y-6">
      <Skeleton className="h-8 w-64" />
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {Array.from({ length: 4 }).map((_, i) => (
          <Skeleton key={i} className="h-32 rounded-2xl" />
        ))}
      </div>
      <Skeleton className="h-72 rounded-2xl" />
    </div>
  )
}
