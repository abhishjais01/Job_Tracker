import type { ReactNode } from 'react'
import type { ApplicationStatus } from '../types'
import { ApiError } from '../api/client'

/** Colour per pipeline stage, defined once so every badge and button agrees. */
const STATUS_STYLE: Record<ApplicationStatus, string> = {
  APPLIED: 'bg-slate-100 text-slate-700 ring-slate-300',
  INTERVIEW: 'bg-amber-50 text-amber-800 ring-amber-300',
  OFFER: 'bg-emerald-50 text-emerald-800 ring-emerald-300',
  REJECTED: 'bg-rose-50 text-rose-800 ring-rose-300',
}

export function StatusBadge({ status }: { status: ApplicationStatus }) {
  return (
    <span
      className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium ring-1 ring-inset ${STATUS_STYLE[status]}`}
    >
      {status}
    </span>
  )
}

export function Button({
  children,
  variant = 'secondary',
  ...props
}: React.ButtonHTMLAttributes<HTMLButtonElement> & {
  variant?: 'primary' | 'secondary' | 'danger'
}) {
  const styles = {
    primary: 'bg-slate-900 text-white hover:bg-slate-700',
    secondary: 'bg-white text-slate-700 ring-1 ring-inset ring-slate-300 hover:bg-slate-50',
    danger: 'bg-white text-rose-700 ring-1 ring-inset ring-rose-300 hover:bg-rose-50',
  }[variant]

  return (
    <button
      {...props}
      className={`inline-flex items-center justify-center gap-1.5 rounded-lg px-3 py-1.5 text-sm font-medium transition-colors disabled:cursor-not-allowed disabled:opacity-50 ${styles} ${props.className ?? ''}`}
    >
      {children}
    </button>
  )
}

/**
 * Surfaces a failed request. The backend's error code is shown alongside the
 * message, because the code is what the API contract actually guarantees.
 */
export function ErrorBanner({ error, onDismiss }: { error: ApiError; onDismiss?: () => void }) {
  return (
    <div className="flex items-start justify-between gap-3 rounded-lg bg-rose-50 p-3 text-sm ring-1 ring-inset ring-rose-200">
      <div className="text-rose-800">
        <span className="font-mono text-xs font-semibold">
          {error.status} {error.code}
        </span>
        <p className="mt-0.5">{error.message}</p>
      </div>
      {onDismiss && (
        <button onClick={onDismiss} className="text-rose-400 hover:text-rose-700" aria-label="Dismiss">
          ✕
        </button>
      )}
    </div>
  )
}

export function Field({
  label,
  error,
  children,
}: {
  label: string
  error?: string
  children: ReactNode
}) {
  return (
    <label className="block">
      <span className="text-sm font-medium text-slate-700">{label}</span>
      {children}
      {error && <span className="mt-1 block text-xs text-rose-600">{error}</span>}
    </label>
  )
}

export const inputClass =
  'mt-1 w-full rounded-lg border-0 px-3 py-2 text-sm text-slate-900 ring-1 ring-inset ring-slate-300 placeholder:text-slate-400 focus:ring-2 focus:ring-inset focus:ring-slate-900'

export function Modal({
  title,
  onClose,
  children,
}: {
  title: string
  onClose: () => void
  children: ReactNode
}) {
  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center bg-slate-900/40 p-4 sm:items-center">
      <div className="w-full max-w-md rounded-xl bg-white shadow-xl">
        <div className="flex items-center justify-between border-b border-slate-200 px-5 py-3">
          <h2 className="font-semibold text-slate-900">{title}</h2>
          <button onClick={onClose} className="text-slate-400 hover:text-slate-700" aria-label="Close">
            ✕
          </button>
        </div>
        <div className="p-5">{children}</div>
      </div>
    </div>
  )
}

export function EmptyState({ title, hint }: { title: string; hint: string }) {
  return (
    <div className="rounded-lg border border-dashed border-slate-300 px-6 py-12 text-center">
      <p className="font-medium text-slate-700">{title}</p>
      <p className="mt-1 text-sm text-slate-500">{hint}</p>
    </div>
  )
}

export function Spinner() {
  return (
    <div className="flex justify-center py-12">
      <div className="h-6 w-6 animate-spin rounded-full border-2 border-slate-200 border-t-slate-900" />
    </div>
  )
}

/** Page controls driven by the backend's page envelope. */
export function Pagination({
  page,
  totalPages,
  totalElements,
  onChange,
}: {
  page: number
  totalPages: number
  totalElements: number
  onChange: (page: number) => void
}) {
  if (totalElements === 0) return null

  return (
    <div className="flex items-center justify-between border-t border-slate-200 pt-3 text-sm">
      <span className="text-slate-500">
        Page {page + 1} of {Math.max(totalPages, 1)} · {totalElements}{' '}
        {totalElements === 1 ? 'record' : 'records'}
      </span>
      <div className="flex gap-2">
        <Button onClick={() => onChange(page - 1)} disabled={page === 0}>
          Previous
        </Button>
        <Button onClick={() => onChange(page + 1)} disabled={page >= totalPages - 1}>
          Next
        </Button>
      </div>
    </div>
  )
}
