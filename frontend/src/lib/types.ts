// Mirrors the backend DTOs (records). Keep in sync with com.lms.*.dto.

export type Role = 'EMPLOYEE' | 'MANAGER' | 'ADMIN'
export type Portal = 'EMPLOYEE' | 'MANAGER'
export type LeaveType = 'EARNED' | 'CASUAL' | 'FLEXI' | 'SICK'
export type LeaveStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED' | 'CANCELLATION_PENDING'
export type TransactionType =
  | 'OPENING_BALANCE'
  | 'LEAVE_APPLIED'
  | 'LEAVE_REJECTED_REFUND'
  | 'LEAVE_CANCELLED_REFUND'
  | 'MANAGER_GRANT'
  | 'MONTHLY_ACCRUAL'

export interface Me {
  id: number
  username: string
  fullName: string
  email: string
  role: Role
  designation: string | null
  managerId: number | null
  managerName: string | null
  joinedOn: string
  mustChangePassword: boolean
  canManage: boolean
}

export interface Page<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface Balance {
  leaveType: LeaveType
  displayName: string
  balance: number
}

export interface Leave {
  id: number
  employeeId: number
  employeeName: string
  employeeDesignation: string | null
  leaveType: LeaveType
  startDate: string
  endDate: string
  halfDay: boolean
  days: number
  reason: string
  status: LeaveStatus
  approverName: string | null
  remarks: string | null
  decidedAt: string | null
  createdAt: string
  cancellable: boolean
}

export interface Transaction {
  id: number
  leaveType: LeaveType
  amount: number
  balanceAfter: number
  type: TransactionType
  note: string | null
  leaveRequestId: number | null
  performedBy: string
  createdAt: string
}

export interface Employee {
  id: number
  fullName: string
  email: string
  username: string
  role: Role
  designation: string | null
  managerId: number | null
  managerName: string | null
  joinedOn: string
  active: boolean
}

export interface TeamMember {
  employee: Employee
  balances: Partial<Record<LeaveType, number>>
  directReports: number
  onLeaveToday: boolean
}

export interface Credentials {
  employee: Employee
  username: string
  temporaryPassword: string
}

export interface OrgNode {
  id: number
  fullName: string
  designation: string | null
  role: Role
  reports: OrgNode[]
}

export interface Holiday {
  id: number
  date: string
  name: string
}

export interface Notification {
  id: number
  title: string
  message: string
  link: string | null
  read: boolean
  createdAt: string
}

export interface MonthlyUsage {
  month: string
  earned: number
  casual: number
  flexi: number
  sick: number
}

export interface EmployeeDashboard {
  balances: Balance[]
  pendingRequests: number
  daysTakenThisYear: number
  upcoming: Leave[]
  monthlyUsage: MonthlyUsage[]
}

export interface ManagerDashboard {
  teamSize: number
  pendingApprovals: number
  onLeaveToday: Leave[]
  upcoming: Leave[]
  typeDistribution: { leaveType: LeaveType; displayName: string; days: number }[]
  teamDaysThisYear: number
}

/** RFC 7807 error body returned by the API. */
export interface Problem {
  status: number
  title: string
  detail: string
  code?: string
  errors?: Record<string, string>
}
