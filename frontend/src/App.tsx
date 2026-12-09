import { lazy } from 'react'
import { Route, Routes } from 'react-router-dom'
import { AppLayout } from './components/layout/AppLayout'
import { RedirectHome, RequireAdmin, RequireAuth, RequireManager } from './components/layout/guards'
import LoginPage from './pages/LoginPage'
import ChangePasswordPage from './pages/ChangePasswordPage'

// Code splitting: each page is its own JS chunk, downloaded on first visit.
const EmployeeDashboard = lazy(() => import('./pages/employee/EmployeeDashboard'))
const ApplyLeavePage = lazy(() => import('./pages/employee/ApplyLeavePage'))
const MyLeavesPage = lazy(() => import('./pages/employee/MyLeavesPage'))
const BalancesPage = lazy(() => import('./pages/employee/BalancesPage'))
const ManagerDashboard = lazy(() => import('./pages/manager/ManagerDashboard'))
const ApprovalsPage = lazy(() => import('./pages/manager/ApprovalsPage'))
const TeamPage = lazy(() => import('./pages/manager/TeamPage'))
const AddEmployeePage = lazy(() => import('./pages/manager/AddEmployeePage'))
const TeamCalendarPage = lazy(() => import('./pages/manager/TeamCalendarPage'))
const HolidaysPage = lazy(() => import('./pages/common/HolidaysPage'))
const OrgChartPage = lazy(() => import('./pages/common/OrgChartPage'))
const ProfilePage = lazy(() => import('./pages/common/ProfilePage'))
const AdminPage = lazy(() => import('./pages/admin/AdminPage'))
const NotFoundPage = lazy(() => import('./pages/common/NotFoundPage'))

export function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route
        path="/change-password"
        element={
          <RequireAuth>
            <ChangePasswordPage />
          </RequireAuth>
        }
      />
      <Route path="/" element={<RedirectHome />} />

      <Route
        element={
          <RequireAuth>
            <AppLayout />
          </RequireAuth>
        }
      >
        <Route path="/dashboard" element={<EmployeeDashboard />} />
        <Route path="/apply" element={<ApplyLeavePage />} />
        <Route path="/leaves" element={<MyLeavesPage />} />
        <Route path="/balances" element={<BalancesPage />} />
        <Route path="/holidays" element={<HolidaysPage />} />
        <Route path="/org-chart" element={<OrgChartPage />} />
        <Route path="/profile" element={<ProfilePage />} />

        <Route path="/manager" element={<RequireManager><ManagerDashboard /></RequireManager>} />
        <Route path="/manager/approvals" element={<RequireManager><ApprovalsPage /></RequireManager>} />
        <Route path="/manager/team" element={<RequireManager><TeamPage /></RequireManager>} />
        <Route path="/manager/team/new" element={<RequireManager><AddEmployeePage /></RequireManager>} />
        <Route path="/manager/calendar" element={<RequireManager><TeamCalendarPage /></RequireManager>} />
        <Route path="/admin" element={<RequireAdmin><AdminPage /></RequireAdmin>} />

        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  )
}
