import { useState } from 'react'
import { ChevronDown, Network } from 'lucide-react'
import { useOrgChart } from '@/api/hooks'
import { useAuth } from '@/context/AuthContext'
import { errorMessage } from '@/lib/api'
import type { OrgNode } from '@/lib/types'
import { cn } from '@/lib/utils'
import { Card } from '@/components/ui/card'
import { Avatar, EmptyState, ErrorState, PageHeader, Skeleton } from '@/components/ui/misc'

/** Recursive tree: every manager is also an employee, so the same component renders every level. */
export default function OrgChartPage() {
  const { data, isLoading, error, refetch } = useOrgChart()
  const { user } = useAuth()

  return (
    <div className="animate-in">
      <PageHeader title="Organisation chart" description="Who reports to whom. Your position is highlighted." />
      <Card className="overflow-x-auto p-6">
        {isLoading ? (
          <Skeleton className="h-64" />
        ) : error ? (
          <ErrorState message={errorMessage(error)} onRetry={refetch} />
        ) : !data?.length ? (
          <EmptyState icon={Network} title="No employees yet" />
        ) : (
          <ul className="min-w-max space-y-2">
            {data.map((root) => (
              <TreeNode key={root.id} node={root} currentUserId={user?.id} depth={0} />
            ))}
          </ul>
        )}
      </Card>
    </div>
  )
}

function TreeNode({ node, currentUserId, depth }: { node: OrgNode; currentUserId?: number; depth: number }) {
  const [open, setOpen] = useState(depth < 2)
  const hasReports = node.reports.length > 0
  const me = node.id === currentUserId

  return (
    <li>
      <div className="flex items-center gap-2">
        <button
          onClick={() => setOpen((o) => !o)}
          disabled={!hasReports}
          aria-expanded={hasReports ? open : undefined}
          aria-label={hasReports ? `${open ? 'Collapse' : 'Expand'} ${node.fullName}'s team` : undefined}
          className={cn(
            'grid size-6 place-items-center rounded-md text-muted-foreground',
            hasReports ? 'cursor-pointer hover:bg-muted' : 'invisible',
          )}
        >
          <ChevronDown className={cn('size-4 transition-transform', !open && '-rotate-90')} />
        </button>
        <div
          className={cn(
            'flex items-center gap-3 rounded-xl border bg-card px-3 py-2 shadow-xs',
            me && 'border-primary ring-3 ring-primary/15',
          )}
        >
          <Avatar name={node.fullName} size="sm" />
          <div>
            <p className="text-sm font-medium">
              {node.fullName} {me && <span className="text-xs font-normal text-primary">(you)</span>}
            </p>
            <p className="text-xs text-muted-foreground">
              {node.designation ?? node.role.toLowerCase()}
              {hasReports && ` · ${node.reports.length} direct report${node.reports.length > 1 ? 's' : ''}`}
            </p>
          </div>
        </div>
      </div>
      {hasReports && open && (
        <ul className="mt-2 ml-3 space-y-2 border-l border-dashed pl-6">
          {node.reports.map((child) => (
            <TreeNode key={child.id} node={child} currentUserId={currentUserId} depth={depth + 1} />
          ))}
        </ul>
      )}
    </li>
  )
}
