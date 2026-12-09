import { describe, expect, it } from 'vitest'
import { applyLeaveSchema } from './schemas'

const TODAY = '2026-12-09'
const schema = applyLeaveSchema(TODAY)
const valid = { leaveType: 'CASUAL', startDate: '2026-12-10', endDate: '2026-12-11', halfDay: false, reason: 'Family trip' }

const errorsOf = (input: object) => {
  const result = schema.safeParse(input)
  return result.success ? [] : result.error.issues.map((i) => i.path.join('.'))
}

describe('applyLeaveSchema', () => {
  it('accepts a valid request', () => {
    expect(errorsOf(valid)).toEqual([])
  })

  it('rejects a start date in the past', () => {
    expect(errorsOf({ ...valid, startDate: '2026-12-08' })).toContain('startDate')
  })

  it('rejects an end date before the start date', () => {
    expect(errorsOf({ ...valid, startDate: '2026-12-12', endDate: '2026-12-11' })).toContain('endDate')
  })

  it('allows half day only for a single date', () => {
    expect(errorsOf({ ...valid, halfDay: true })).toContain('halfDay')
    expect(errorsOf({ ...valid, endDate: valid.startDate, halfDay: true })).toEqual([])
  })

  it('requires a meaningful reason', () => {
    expect(errorsOf({ ...valid, reason: '  a ' })).toContain('reason')
  })

  it('requires a leave type', () => {
    expect(errorsOf({ ...valid, leaveType: undefined })).toContain('leaveType')
  })
})
