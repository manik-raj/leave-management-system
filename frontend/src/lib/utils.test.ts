import { describe, expect, it } from 'vitest'
import { AxiosError, AxiosHeaders } from 'axios'
import { errorMessage } from './api'
import { formatDays, formatRange, initials, pluralDays } from './utils'

describe('formatting helpers', () => {
  it('formats day counts without useless decimals', () => {
    expect(formatDays(2)).toBe('2')
    expect(formatDays(2.5)).toBe('2.5')
    expect(pluralDays(1)).toBe('1 day')
    expect(pluralDays(0.5)).toBe('0.5 days')
  })

  it('formats date ranges compactly', () => {
    expect(formatRange('2026-12-10', '2026-12-10')).toBe('Thu, 10 Dec 2026')
    expect(formatRange('2026-12-10', '2026-12-14')).toBe('10 – 14 Dec 2026')
    expect(formatRange('2026-12-30', '2027-01-02')).toBe('30 Dec 2026 – 2 Jan 2027')
  })

  it('builds initials', () => {
    expect(initials('Neha Gupta')).toBe('NG')
    expect(initials('Madonna')).toBe('M')
  })
})

describe('errorMessage', () => {
  const apiError = (data: object, status = 422) =>
    new AxiosError('fail', 'ERR', undefined, undefined, {
      status,
      statusText: '',
      headers: {},
      config: { headers: new AxiosHeaders() },
      data,
    })

  it('uses the ProblemDetail detail', () => {
    expect(errorMessage(apiError({ detail: 'Insufficient Casual Leave balance' }))).toBe('Insufficient Casual Leave balance')
  })

  it('prefers the first field error', () => {
    expect(errorMessage(apiError({ detail: 'invalid', errors: { newPassword: 'too short' } }, 400))).toBe(
      'New Password: too short',
    )
  })

  it('explains network failures', () => {
    expect(errorMessage(new AxiosError('Network Error'))).toMatch(/Cannot reach the server/)
  })
})
