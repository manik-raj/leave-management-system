import { Check } from 'lucide-react'
import { cn } from '@/lib/utils'

export function Logo({ className, light }: { className?: string; light?: boolean }) {
  return (
    <div className={cn('flex items-center gap-2.5', className)}>
      <span className="grid size-8 place-items-center rounded-lg bg-gradient-to-br from-indigo-500 to-violet-500 text-white shadow-md shadow-indigo-500/30">
        <Check className="size-4.5" strokeWidth={3} />
      </span>
      <span className={cn('text-[15px] font-semibold tracking-tight', light && 'text-white')}>LeaveFlow</span>
    </div>
  )
}
