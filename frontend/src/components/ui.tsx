import { useEffect, type ReactNode } from 'react'
import type { ApplicationStatus } from '../types'
import { ApiError } from '../api/client'

/**
 * One colour per pipeline stage, defined here so every badge, dot and progress
 * step in the app agrees. `dot` is reused by the pipeline track.
 */
export const STATUS_STYLE: Record<ApplicationStatus, { chip: string; dot: string; bar: string }> = {
  APPLIED: {
    chip: 'bg-slate-100 text-slate-700 ring-slate-300',
    dot: 'bg-slate-400',
    bar: 'bg-slate-400',
  },
  INTERVIEW: {
    chip: 'bg-amber-50 text-amber-800 ring-amber-300',
    dot: 'bg-amber-500',
    bar: 'bg-amber-500',
  },
  OFFER: {
    chip: 'bg-emerald-50 text-emerald-800 ring-emerald-300',
    dot: 'bg-emerald-500',
    bar: 'bg-emerald-500',
  },
  REJECTED: {
    chip: 'bg-rose-50 text-rose-800 ring-rose-300',
    dot: 'bg-rose-500',
    bar: 'bg-rose-500',
  },
}

export function StatusBadge({ status }: { status: ApplicationStatus }) {
  const style = STATUS_STYLE[status]
  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-xs font-semibold tracking-wide ring-1 ring-inset ${style.chip}`}
    >
      <span className={`h-1.5 w-1.5 rounded-full ${style.dot}`} />
      {status}
    </span>
  )
}

export function Button({
  children,
  variant = 'secondary',
  ...props
}: React.ButtonHTMLAttributes<HTMLButtonElement> & {
  variant?: 'primary' | 'secondary' | 'danger' | 'ghost'
}) {
  const styles = {
    primary:
      'bg-slate-900 text-white shadow-sm hover:bg-slate-800 active:bg-slate-950 focus-visible:outline-slate-900',
    secondary:
      'bg-white text-slate-700 shadow-xs ring-1 ring-inset ring-slate-300 hover:bg-slate-50 hover:text-slate-900',
    danger:
      'bg-white text-rose-600 shadow-xs ring-1 ring-inset ring-rose-200 hover:bg-rose-50 hover:ring-rose-300',
    ghost: 'text-slate-500 hover:bg-slate-100 hover:text-slate-900',
  }[variant]

  return (
    <button
      {...props}
      className={`inline-flex items-center justify-center gap-1.5 rounded-lg px-3 py-1.5 text-sm font-medium transition-all focus-visible:outline-2 focus-visible:outline-offset-2 disabled:cursor-not-allowed disabled:opacity-40 ${styles} ${props.className ?? ''}`}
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
    <div className="animate-rise flex items-start justify-between gap-3 rounded-xl bg-rose-50 p-3.5 text-sm ring-1 ring-inset ring-rose-200">
      <div className="flex gap-3">
        <span className="mt-0.5 flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-rose-600 text-xs font-bold text-white">
          !
        </span>
        <div className="text-rose-900">
          <span className="font-mono text-xs font-semibold text-rose-700">
            {error.status} {error.code}
          </span>
          <p className="mt-0.5">{error.message}</p>
        </div>
      </div>
      {onDismiss && (
        <button
          onClick={onDismiss}
          className="rounded p-0.5 text-rose-400 transition-colors hover:bg-rose-100 hover:text-rose-700"
          aria-label="Dismiss"
        >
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
      {error && <span className="mt-1 block text-xs font-medium text-rose-600">{error}</span>}
    </label>
  )
}

export const inputClass =
  'mt-1.5 w-full rounded-lg border-0 bg-white px-3 py-2 text-sm text-slate-900 shadow-xs ring-1 ring-inset ring-slate-300 transition-shadow placeholder:text-slate-400 focus:ring-2 focus:ring-inset focus:ring-slate-900'

export function Modal({
  title,
  onClose,
  children,
}: {
  title: string
  onClose: () => void
  children: ReactNode
}) {
  // Escape closes the dialog, which is what a keyboard user expects.
  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') onClose()
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [onClose])

  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center bg-slate-900/30 p-4 backdrop-blur-sm sm:items-center">
      <div className="animate-rise w-full max-w-md rounded-2xl bg-white shadow-2xl ring-1 ring-slate-200">
        <div className="flex items-center justify-between border-b border-slate-100 px-5 py-3.5">
          <h2 className="font-semibold tracking-tight text-slate-900">{title}</h2>
          <button
            onClick={onClose}
            className="rounded-lg p-1 text-slate-400 transition-colors hover:bg-slate-100 hover:text-slate-700"
            aria-label="Close"
          >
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
    <div className="rounded-2xl border border-dashed border-slate-300 bg-white/50 px-6 py-14 text-center">
      <div className="mx-auto mb-3 flex h-10 w-10 items-center justify-center rounded-full bg-slate-100 text-lg text-slate-400">
        ○
      </div>
      <p className="font-medium text-slate-800">{title}</p>
      <p className="mt-1 text-sm text-slate-500">{hint}</p>
    </div>
  )
}

export function Spinner() {
  return (
    <div className="flex justify-center py-16">
      <div className="h-6 w-6 animate-spin rounded-full border-2 border-slate-200 border-t-slate-800" />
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
    <div className="flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 pt-3.5 text-sm">
      <span className="text-slate-500">
        Page <span className="font-medium text-slate-700">{page + 1}</span> of{' '}
        {Math.max(totalPages, 1)}
        <span className="mx-2 text-slate-300">·</span>
        {totalElements} {totalElements === 1 ? 'record' : 'records'}
      </span>
      <div className="flex gap-2">
        <Button onClick={() => onChange(page - 1)} disabled={page === 0}>
          ← Previous
        </Button>
        <Button onClick={() => onChange(page + 1)} disabled={page >= totalPages - 1}>
          Next →
        </Button>
      </div>
    </div>
  )
}
