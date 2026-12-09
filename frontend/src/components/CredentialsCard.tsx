import { useState } from 'react'
import { Check, Copy, TriangleAlert } from 'lucide-react'
import type { Credentials } from '@/lib/types'
import { Button } from './ui/button'

/** Shows generated credentials once, with copy buttons. They can't be fetched again later. */
export function CredentialsCard({ credentials }: { credentials: Credentials }) {
  return (
    <div className="space-y-3">
      <CopyRow label="Username" value={credentials.username} />
      <CopyRow label="Temporary password" value={credentials.temporaryPassword} mono />
      <p className="flex gap-2 rounded-lg bg-amber-50 px-3 py-2.5 text-xs text-amber-900 dark:bg-amber-400/10 dark:text-amber-200">
        <TriangleAlert className="mt-px size-3.5 shrink-0" />
        Share these securely now - the password is shown only once. {credentials.employee.fullName.split(' ')[0]} must
        set a new password at first login.
      </p>
    </div>
  )
}

function CopyRow({ label, value, mono }: { label: string; value: string; mono?: boolean }) {
  const [copied, setCopied] = useState(false)
  return (
    <div className="flex items-center gap-3 rounded-xl border bg-muted/40 px-3 py-2.5">
      <div className="min-w-0 flex-1">
        <p className="text-xs text-muted-foreground">{label}</p>
        <p className={mono ? 'truncate font-mono text-sm font-semibold' : 'truncate text-sm font-semibold'}>{value}</p>
      </div>
      <Button
        variant="ghost"
        size="sm"
        onClick={async () => {
          await navigator.clipboard?.writeText(value)
          setCopied(true)
          setTimeout(() => setCopied(false), 1500)
        }}
        aria-label={`Copy ${label}`}
      >
        {copied ? <Check className="size-3.5 text-success" /> : <Copy className="size-3.5" />}
        {copied ? 'Copied' : 'Copy'}
      </Button>
    </div>
  )
}
