import { Link } from 'react-router-dom'
import { Compass } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { EmptyState } from '@/components/ui/misc'

export default function NotFoundPage() {
  return (
    <EmptyState
      icon={Compass}
      title="Page not found"
      description="The page you're looking for doesn't exist or you don't have access to it."
      action={
        <Link to="/">
          <Button>Go home</Button>
        </Link>
      }
      className="py-24"
    />
  )
}
