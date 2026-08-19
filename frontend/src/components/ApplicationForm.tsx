import { useState } from 'react'
import type { Application, ApplicationInput } from '../types'
import { ApiError } from '../api/client'
import { Button, ErrorBanner, Field, inputClass } from './ui'

/**
 * Today in the user's own timezone, as yyyy-MM-dd.
 *
 * `toISOString()` alone would give the date in UTC, which is a day behind for
 * anyone east of Greenwich during their early morning — the form would then
 * default to yesterday and refuse today, while the server, which compares
 * against its own local date, would have accepted it.
 */
function todayLocal(): string {
  const now = new Date()
  const localMidnight = new Date(now.getTime() - now.getTimezoneOffset() * 60_000)
  return localMidnight.toISOString().slice(0, 10)
}

/**
 * Create or edit an application.
 *
 * There is no status control here by design: a new application always opens at
 * APPLIED, and moving it on is a separate operation with its own rules. The
 * form only ever sends appliedDate and notes.
 */
export function ApplicationForm({
  application,
  onSubmit,
  onCancel,
}: {
  application?: Application
  onSubmit: (input: ApplicationInput) => Promise<void>
  onCancel: () => void
}) {
  const [input, setInput] = useState<ApplicationInput>({
    appliedDate: application?.appliedDate ?? todayLocal(),
    notes: application?.notes ?? '',
  })
  const [error, setError] = useState<ApiError>()
  const [saving, setSaving] = useState(false)

  async function submit(event: React.FormEvent) {
    event.preventDefault()
    setSaving(true)
    try {
      await onSubmit(input)
    } catch (caught) {
      setError(caught as ApiError)
    } finally {
      setSaving(false)
    }
  }

  const showBanner = error && error.fieldErrors.length === 0

  return (
    <form onSubmit={submit} className="space-y-4">
      {showBanner && <ErrorBanner error={error} />}

      <Field label="Applied on" error={error?.fieldError('appliedDate')}>
        <input
          type="date"
          className={inputClass}
          value={input.appliedDate}
          // The server rejects a future date; stopping it here saves a round trip.
          max={todayLocal()}
          onChange={(event) => setInput({ ...input, appliedDate: event.target.value })}
        />
      </Field>

      <Field label="Notes" error={error?.fieldError('notes')}>
        <textarea
          rows={3}
          className={inputClass}
          value={input.notes}
          maxLength={1000}
          placeholder="Referred by a friend"
          onChange={(event) => setInput({ ...input, notes: event.target.value })}
        />
      </Field>

      {!application && (
        <p className="rounded-lg bg-slate-50 px-3 py-2 text-xs text-slate-500">
          New applications always start at <span className="font-medium">APPLIED</span>.
        </p>
      )}

      <div className="flex justify-end gap-2 pt-1">
        <Button type="button" onClick={onCancel}>
          Cancel
        </Button>
        <Button type="submit" variant="primary" disabled={saving}>
          {saving ? 'Saving…' : application ? 'Save changes' : 'Add application'}
        </Button>
      </div>
    </form>
  )
}
