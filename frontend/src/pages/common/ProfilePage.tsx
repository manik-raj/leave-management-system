import { useAuth } from '@/context/AuthContext'
import { formatDate } from '@/lib/utils'
import { ChangePasswordForm } from '@/components/ChangePasswordForm'
import { Card, CardHeader } from '@/components/ui/card'
import { Avatar, PageHeader } from '@/components/ui/misc'

export default function ProfilePage() {
  const { user } = useAuth()
  if (!user) return null

  const rows: [string, string][] = [
    ['Username', `@${user.username}`],
    ['Email', user.email],
    ['Role', user.role.charAt(0) + user.role.slice(1).toLowerCase()],
    ['Designation', user.designation ?? '—'],
    ['Reports to', user.managerName ?? '— (top of the organisation)'],
    ['Joined', formatDate(user.joinedOn)],
  ]

  return (
    <div className="animate-in mx-auto max-w-3xl">
      <PageHeader title="Profile" />
      <div className="grid gap-6 md:grid-cols-[1fr_1.2fr]">
        <Card className="p-6">
          <div className="flex flex-col items-center text-center">
            <Avatar name={user.fullName} size="lg" />
            <p className="mt-3 text-lg font-semibold">{user.fullName}</p>
            <p className="text-sm text-muted-foreground">{user.designation}</p>
          </div>
          <dl className="mt-6 space-y-3 text-sm">
            {rows.map(([k, v]) => (
              <div key={k} className="flex justify-between gap-4">
                <dt className="text-muted-foreground">{k}</dt>
                <dd className="truncate text-right font-medium">{v}</dd>
              </div>
            ))}
          </dl>
        </Card>
        <Card>
          <CardHeader title="Change password" description="You'll need your current password." />
          <div className="p-5">
            <ChangePasswordForm />
          </div>
        </Card>
      </div>
    </div>
  )
}
