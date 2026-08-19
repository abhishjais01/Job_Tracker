import { useState } from 'react'
import type { Company, CompanyInput } from '../types'
import { ApiError } from '../api/client'
import { Button, ErrorBanner, Field, inputClass } from './ui'

/**
 * Create or edit a company. Validation is the server's job: a rejected request
 * comes back with a message per field, and those are placed on the matching
 * inputs rather than shown as one lump.
 */
export function CompanyForm({
  company,
  onSubmit,
  onCancel,
}: {
  company?: Company
  onSubmit: (input: CompanyInput) => Promise<void>
  onCancel: () => void
}) {
  const [input, setInput] = useState<CompanyInput>({
    name: company?.name ?? '',
    role: company?.role ?? '',
    location: company?.location ?? '',
  })
  const [error, setError] = useState<ApiError>()
  const [saving, setSaving] = useState(false)

  const set = (field: keyof CompanyInput) => (event: React.ChangeEvent<HTMLInputElement>) =>
    setInput({ ...input, [field]: event.target.value })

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

  // A duplicate is a 409 about the record as a whole, not about one field.
  const showBanner = error && error.fieldErrors.length === 0

  return (
    <form onSubmit={submit} className="space-y-4">
      {showBanner && <ErrorBanner error={error} />}

      <Field label="Company name" error={error?.fieldError('name')}>
        <input className={inputClass} value={input.name} onChange={set('name')} placeholder="Acme" />
      </Field>

      <Field label="Role" error={error?.fieldError('role')}>
        <input
          className={inputClass}
          value={input.role}
          onChange={set('role')}
          placeholder="Backend Engineer"
        />
      </Field>

      <Field label="Location" error={error?.fieldError('location')}>
        <input
          className={inputClass}
          value={input.location}
          onChange={set('location')}
          placeholder="Bengaluru"
        />
      </Field>

      <div className="flex justify-end gap-2 pt-1">
        <Button type="button" onClick={onCancel}>
          Cancel
        </Button>
        <Button type="submit" variant="primary" disabled={saving}>
          {saving ? 'Saving…' : company ? 'Save changes' : 'Add company'}
        </Button>
      </div>
    </form>
  )
}
