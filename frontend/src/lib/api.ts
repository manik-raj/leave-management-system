import axios, { AxiosError, type InternalAxiosRequestConfig } from 'axios'
import type { Problem } from './types'

/**
 * One axios instance for the whole app.
 *
 * Session auth: the browser stores the HttpOnly LMS_SESSION cookie and sends it automatically,
 * so there is no token handling here at all.
 *
 * CSRF: Spring writes a readable XSRF-TOKEN cookie; axios copies it into the X-XSRF-TOKEN header
 * on every same-origin request (its built-in xsrfCookieName / xsrfHeaderName defaults).
 */
export const api = axios.create({
  baseURL: '/api',
  withCredentials: true,
  xsrfCookieName: 'XSRF-TOKEN',
  xsrfHeaderName: 'X-XSRF-TOKEN',
  headers: { 'Content-Type': 'application/json' },
})

export const SESSION_EXPIRED_EVENT = 'lms:session-expired'
export const PASSWORD_CHANGE_EVENT = 'lms:password-change-required'

type RetriableConfig = InternalAxiosRequestConfig & { _csrfRetried?: boolean }

api.interceptors.response.use(
  (response) => response,
  async (error: AxiosError<Problem>) => {
    const status = error.response?.status
    const code = error.response?.data?.code
    const config = error.config as RetriableConfig | undefined
    const url = config?.url ?? ''

    // Missing/stale CSRF cookie (e.g. right after logout): fetch a fresh one and retry once.
    if (status === 403 && code === 'CSRF_INVALID' && config && !config._csrfRetried) {
      config._csrfRetried = true
      await api.get('/auth/csrf')
      return api.request(config)
    }
    // Session timed out: tell the AuthProvider (it redirects to /login).
    if (status === 401 && !url.startsWith('/auth/login') && !url.startsWith('/auth/me')) {
      window.dispatchEvent(new Event(SESSION_EXPIRED_EVENT))
    }
    if (status === 403 && code === 'PASSWORD_CHANGE_REQUIRED') {
      window.dispatchEvent(new Event(PASSWORD_CHANGE_EVENT))
    }
    return Promise.reject(error)
  },
)

/** Human-readable message from any API error. */
export function errorMessage(error: unknown, fallback = 'Something went wrong. Please try again.'): string {
  if (axios.isAxiosError(error)) {
    const data = error.response?.data as Problem | undefined
    if (data?.errors) {
      const first = Object.entries(data.errors)[0]
      if (first) return `${humanize(first[0])}: ${first[1]}`
    }
    if (data?.detail) return data.detail
    if (!error.response) return 'Cannot reach the server. Is the backend running?'
  }
  return fallback
}

/** Field errors from a 400 VALIDATION_FAILED response, for react-hook-form. */
export function fieldErrors(error: unknown): Record<string, string> {
  if (axios.isAxiosError(error)) {
    return (error.response?.data as Problem | undefined)?.errors ?? {}
  }
  return {}
}

function humanize(field: string) {
  return field.replace(/([A-Z])/g, ' $1').replace(/^./, (c) => c.toUpperCase())
}
