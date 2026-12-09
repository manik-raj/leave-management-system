import { z } from 'zod'

/** Client-side mirror of the backend rules for applying leave (server re-validates everything). */
export function applyLeaveSchema(today: string) {
  return z
    .object({
      leaveType: z.enum(['EARNED', 'CASUAL', 'FLEXI', 'SICK'], { message: 'Choose a leave type' }),
      startDate: z.string().min(1, 'Pick a start date'),
      endDate: z.string().min(1, 'Pick an end date'),
      halfDay: z.boolean(),
      reason: z.string().trim().min(3, 'Tell your manager a little more (min 3 characters)').max(500),
    })
    .refine((v) => !v.startDate || v.startDate >= today, {
      path: ['startDate'],
      message: 'Start date cannot be in the past',
    })
    .refine((v) => !v.startDate || !v.endDate || v.endDate >= v.startDate, {
      path: ['endDate'],
      message: 'End date must be on or after the start date',
    })
    .refine((v) => !v.halfDay || v.startDate === v.endDate, {
      path: ['halfDay'],
      message: 'Half day is only possible for a single date',
    })
}

export type ApplyLeaveValues = z.infer<ReturnType<typeof applyLeaveSchema>>
