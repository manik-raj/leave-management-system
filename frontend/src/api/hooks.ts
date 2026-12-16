import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from '@/lib/api'
import type {
  Balance,
  Credentials,
  Employee,
  EmployeeDashboard,
  Holiday,
  Leave,
  LeaveStatus,
  LeaveType,
  ManagerDashboard,
  Notification,
  OrgNode,
  Page,
  Role,
  TeamMember,
  Transaction,
} from '@/lib/types'

/**
 * Server state lives in React Query (cache, dedupe, background refetch, loading/error states).
 * Query keys are centralised so mutations can invalidate exactly what they change.
 */
export const keys = {
  balances: ['balances'] as const,
  transactions: (page: number) => ['transactions', page] as const,
  myLeaves: (status: LeaveStatus | 'ALL', page: number) => ['leaves', 'my', status, page] as const,
  approvals: ['leaves', 'approvals'] as const,
  teamLeaves: (status: LeaveStatus | 'ALL', page: number) => ['leaves', 'team', status, page] as const,
  teamCalendar: (from: string, to: string) => ['leaves', 'calendar', from, to] as const,
  preview: (start: string, end: string, halfDay: boolean) => ['preview', start, end, halfDay] as const,
  employeeDashboard: ['dashboard', 'employee'] as const,
  managerDashboard: ['dashboard', 'manager'] as const,
  team: ['team'] as const,
  managers: ['managers'] as const,
  employees: (q: string, page: number) => ['employees', q, page] as const,
  orgChart: ['org-chart'] as const,
  holidays: (year: number) => ['holidays', year] as const,
  notifications: ['notifications'] as const,
  unread: ['notifications', 'unread'] as const,
  lastAccrual: ['accrual', 'last'] as const,
}

const get = <T,>(url: string, params?: object) => api.get<T>(url, { params }).then((r) => r.data)

// ------------------------------------------------------------------ queries

export const useBalances = () => useQuery({ queryKey: keys.balances, queryFn: () => get<Balance[]>('/balances/me') })

export const useTransactions = (page: number) =>
  useQuery({
    queryKey: keys.transactions(page),
    queryFn: () => get<Page<Transaction>>('/balances/me/transactions', { page, size: 12 }),
    placeholderData: keepPreviousData,
  })

export const useMyLeaves = (status: LeaveStatus | 'ALL', page: number) =>
  useQuery({
    queryKey: keys.myLeaves(status, page),
    queryFn: () => get<Page<Leave>>('/leaves/my', { status: status === 'ALL' ? undefined : status, page, size: 10 }),
    placeholderData: keepPreviousData,
  })

export const useApprovals = (enabled = true) =>
  useQuery({
    queryKey: keys.approvals,
    queryFn: () => get<Page<Leave>>('/leaves/approvals', { size: 50 }),
    enabled,
  })

export const useTeamLeaves = (status: LeaveStatus | 'ALL', page: number) =>
  useQuery({
    queryKey: keys.teamLeaves(status, page),
    queryFn: () => get<Page<Leave>>('/leaves/team', { status: status === 'ALL' ? undefined : status, page, size: 10 }),
    placeholderData: keepPreviousData,
  })

export const useTeamCalendar = (from: string, to: string) =>
  useQuery({
    queryKey: keys.teamCalendar(from, to),
    queryFn: () => get<Leave[]>('/leaves/team/calendar', { from, to }),
    placeholderData: keepPreviousData,
  })

export const useLeavePreview = (start: string, end: string, halfDay: boolean, enabled: boolean) =>
  useQuery({
    queryKey: keys.preview(start, end, halfDay),
    queryFn: () => get<{ days: number }>('/leaves/preview', { start, end, halfDay }),
    enabled,
    staleTime: 60_000,
  })

export const useEmployeeDashboard = () =>
  useQuery({ queryKey: keys.employeeDashboard, queryFn: () => get<EmployeeDashboard>('/dashboard/employee') })

export const useManagerDashboard = () =>
  useQuery({ queryKey: keys.managerDashboard, queryFn: () => get<ManagerDashboard>('/dashboard/manager') })

export const useTeam = () => useQuery({ queryKey: keys.team, queryFn: () => get<TeamMember[]>('/employees/team') })

export const useManagers = (enabled = true) =>
  useQuery({ queryKey: keys.managers, queryFn: () => get<Employee[]>('/employees/managers'), enabled })

export const useEmployees = (q: string, page: number) =>
  useQuery({
    queryKey: keys.employees(q, page),
    queryFn: () => get<Page<Employee>>('/employees', { q: q || undefined, page, size: 10 }),
    placeholderData: keepPreviousData,
  })

export const useOrgChart = () => useQuery({ queryKey: keys.orgChart, queryFn: () => get<OrgNode[]>('/employees/org-chart') })

export const useHolidays = (year: number) =>
  useQuery({ queryKey: keys.holidays(year), queryFn: () => get<Holiday[]>('/holidays', { year }), staleTime: 300_000 })

export const useNotifications = (enabled: boolean) =>
  useQuery({ queryKey: keys.notifications, queryFn: () => get<Notification[]>('/notifications'), enabled })

export const useUnreadCount = () =>
  useQuery({
    queryKey: keys.unread,
    queryFn: () => get<{ count: number }>('/notifications/unread-count'),
    refetchInterval: 30_000, // simple polling; WebSocket/SSE would be the next step
  })

export const useLastAccrual = () =>
  useQuery({
    queryKey: keys.lastAccrual,
    queryFn: () => get<{ period: string; ranAt: string; details: string }>('/admin/jobs/monthly-accrual/last'),
  })

// ------------------------------------------------------------------ mutations

/** Everything a leave/balance change can affect. */
function useInvalidateLeaveData() {
  const qc = useQueryClient()
  return () =>
    Promise.all([
      qc.invalidateQueries({ queryKey: ['leaves'] }),
      qc.invalidateQueries({ queryKey: ['dashboard'] }),
      qc.invalidateQueries({ queryKey: keys.balances }),
      qc.invalidateQueries({ queryKey: ['transactions'] }),
      qc.invalidateQueries({ queryKey: keys.team }),
      qc.invalidateQueries({ queryKey: ['notifications'] }),
    ])
}

export interface ApplyLeaveInput {
  leaveType: LeaveType
  startDate: string
  endDate: string
  halfDay: boolean
  reason: string
}

export function useApplyLeave() {
  const invalidate = useInvalidateLeaveData()
  return useMutation({
    mutationFn: (input: ApplyLeaveInput) => api.post<Leave>('/leaves', input).then((r) => r.data),
    onSuccess: invalidate,
  })
}

export function useCancelLeave() {
  const invalidate = useInvalidateLeaveData()
  return useMutation({
    mutationFn: (id: number) => api.post<Leave>(`/leaves/${id}/cancel`).then((r) => r.data),
    onSuccess: invalidate,
  })
}

export function useDecideLeave() {
  const invalidate = useInvalidateLeaveData()
  return useMutation({
    mutationFn: ({ id, action, remarks }: { id: number; action: 'approve' | 'reject'; remarks?: string }) =>
      api.post<Leave>(`/leaves/${id}/${action}`, { remarks: remarks || null }).then((r) => r.data),
    onSuccess: invalidate,
  })
}

export function useGrantBalance() {
  const invalidate = useInvalidateLeaveData()
  return useMutation({
    mutationFn: (input: { employeeId: number; leaveType: LeaveType; days: number; reason: string }) =>
      api.post<Balance>('/balances/grant', input).then((r) => r.data),
    onSuccess: invalidate,
  })
}

export interface CreateEmployeeInput {
  fullName: string
  email: string
  designation?: string
  role: Role
  managerId?: number | null
  joinedOn?: string
}

export function useCreateEmployee() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (input: CreateEmployeeInput) => api.post<Credentials>('/employees', input).then((r) => r.data),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: keys.team })
      qc.invalidateQueries({ queryKey: keys.orgChart })
      qc.invalidateQueries({ queryKey: ['employees'] })
      qc.invalidateQueries({ queryKey: keys.managerDashboard })
    },
  })
}

export function useResetPassword() {
  return useMutation({
    mutationFn: (id: number) => api.post<Credentials>(`/employees/${id}/reset-password`).then((r) => r.data),
  })
}

export function useUpdateRole() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: ({ id, role }: { id: number; role: Role }) =>
      api.patch<Employee>(`/employees/${id}/role`, { role }).then((r) => r.data),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: keys.team })
      qc.invalidateQueries({ queryKey: keys.orgChart })
      qc.invalidateQueries({ queryKey: ['employees'] })
      qc.invalidateQueries({ queryKey: keys.managers })
    },
  })
}

export function useChangeManager() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: ({ id, managerId }: { id: number; managerId: number }) =>
      api.patch<Employee>(`/employees/${id}/manager`, { managerId }).then((r) => r.data),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['employees'] })
      qc.invalidateQueries({ queryKey: keys.orgChart })
      qc.invalidateQueries({ queryKey: keys.team })
    },
  })
}

export function useCreateHoliday() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (input: { date: string; name: string }) => api.post<Holiday>('/holidays', input).then((r) => r.data),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['holidays'] }),
  })
}

export function useDeleteHoliday() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (id: number) => api.delete(`/holidays/${id}`),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['holidays'] }),
  })
}

export function useMarkNotificationsRead() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: () => api.post('/notifications/read-all'),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['notifications'] }),
  })
}

export function useRunAccrual() {
  const invalidate = useInvalidateLeaveData()
  const qc = useQueryClient()
  return useMutation({
    mutationFn: () =>
      api
        .post<{ period: string; executed: boolean; employeesCredited: number; message: string }>(
          '/admin/jobs/monthly-accrual',
        )
        .then((r) => r.data),
    onSuccess: () => {
      invalidate()
      qc.invalidateQueries({ queryKey: keys.lastAccrual })
    },
  })
}
