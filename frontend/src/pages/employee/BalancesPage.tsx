import { useState } from 'react'
import { History } from 'lucide-react'
import { useBalances, useTransactions } from '@/api/hooks'
import { errorMessage } from '@/lib/api'
import { TRANSACTION_LABEL } from '@/lib/leave-meta'
import { cn, formatDate, formatDays } from '@/lib/utils'
import { BalanceCard, LeaveTypeBadge } from '@/components/leave-ui'
import { Card, CardHeader } from '@/components/ui/card'
import { EmptyState, ErrorState, PageHeader, Pagination, Skeleton } from '@/components/ui/misc'

export default function BalancesPage() {
  const [page, setPage] = useState(0)
  const balances = useBalances()
  const txns = useTransactions(page)

  return (
    <div className="animate-in">
      <PageHeader
        title="Balance & history"
        description="Every change to your balance is recorded here - like a bank statement for your leave."
      />

      <section className="grid grid-cols-2 gap-3 sm:gap-4 xl:grid-cols-4">
        {balances.isLoading
          ? Array.from({ length: 4 }).map((_, i) => <Skeleton key={i} className="h-32 rounded-2xl" />)
          : balances.data?.map((b) => <BalanceCard key={b.leaveType} type={b.leaveType} balance={b.balance} />)}
      </section>

      <Card className="mt-6 overflow-hidden">
        <CardHeader title="Ledger" description="Credits from accruals & grants, debits from leave requests" className="pb-4" />
        {txns.isLoading ? (
          <div className="space-y-3 p-5">
            {Array.from({ length: 5 }).map((_, i) => (
              <Skeleton key={i} className="h-10" />
            ))}
          </div>
        ) : txns.error ? (
          <ErrorState message={errorMessage(txns.error)} onRetry={txns.refetch} />
        ) : !txns.data?.content.length ? (
          <EmptyState icon={History} title="No balance changes yet" />
        ) : (
          <>
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead className="border-y bg-muted/40 text-left text-xs text-muted-foreground">
                  <tr>
                    <th className="px-5 py-3 font-medium">Date</th>
                    <th className="px-5 py-3 font-medium">Type</th>
                    <th className="px-5 py-3 font-medium">Activity</th>
                    <th className="px-5 py-3 text-right font-medium">Change</th>
                    <th className="px-5 py-3 text-right font-medium">Balance</th>
                    <th className="px-5 py-3 font-medium">By</th>
                  </tr>
                </thead>
                <tbody className="divide-y">
                  {txns.data.content.map((t) => (
                    <tr key={t.id} className="hover:bg-muted/30">
                      <td className="px-5 py-3 whitespace-nowrap text-muted-foreground">{formatDate(t.createdAt)}</td>
                      <td className="px-5 py-3"><LeaveTypeBadge type={t.leaveType} /></td>
                      <td className="px-5 py-3">
                        <span className="font-medium">{TRANSACTION_LABEL[t.type]}</span>
                        {t.note && <span className="block text-xs text-muted-foreground">{t.note}</span>}
                      </td>
                      <td
                        className={cn(
                          'px-5 py-3 text-right font-semibold whitespace-nowrap tabular-nums',
                          t.amount > 0 ? 'text-success' : 'text-destructive',
                        )}
                      >
                        {t.amount > 0 ? '+' : '−'}
                        {formatDays(Math.abs(t.amount))}
                      </td>
                      <td className="px-5 py-3 text-right tabular-nums">{formatDays(t.balanceAfter)}</td>
                      <td className="px-5 py-3 whitespace-nowrap text-muted-foreground">{t.performedBy}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <Pagination page={txns.data.page} totalPages={txns.data.totalPages} totalElements={txns.data.totalElements} onChange={setPage} />
          </>
        )}
      </Card>
    </div>
  )
}
