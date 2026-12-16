import { describe, expect, it, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { StatusBadge, LeaveTypeBadge } from './leave-ui'
import { Segmented } from './ui/misc'
import { Field, Input } from './ui/form'

describe('StatusBadge', () => {
  it('shows a human label', () => {
    render(<StatusBadge status="CANCELLATION_PENDING" />)
    expect(screen.getByText('Cancellation pending')).toBeInTheDocument()
  })
})

describe('LeaveTypeBadge', () => {
  it('names the type in text, not only by colour', () => {
    render(<LeaveTypeBadge type="SICK" />)
    expect(screen.getByText('Sick')).toBeInTheDocument()
  })
})

describe('Segmented', () => {
  it('marks the selected tab and reports changes', async () => {
    const onChange = vi.fn()
    render(
      <Segmented
        value="EMPLOYEE"
        onChange={onChange}
        options={[
          { value: 'EMPLOYEE', label: 'Employee login' },
          { value: 'MANAGER', label: 'Manager login' },
        ]}
      />,
    )
    expect(screen.getByRole('tab', { name: 'Employee login' })).toHaveAttribute('aria-selected', 'true')
    await userEvent.click(screen.getByRole('tab', { name: 'Manager login' }))
    expect(onChange).toHaveBeenCalledWith('MANAGER')
  })
})

describe('Field', () => {
  it('links label, input and error message for screen readers', () => {
    render(<Field label="Email" error="Enter a valid email">{(p) => <Input {...p} />}</Field>)
    const input = screen.getByLabelText('Email')
    expect(input).toHaveAttribute('aria-invalid', 'true')
    expect(input).toHaveAccessibleDescription('Enter a valid email')
  })
})
