import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { companies } from '../api/resources'
import type { Company, CompanyInput } from '../types'
import { ApiError } from '../api/client'
import { useAsync } from '../hooks/useAsync'
import { CompanyForm } from '../components/CompanyForm'
import { Button, EmptyState, ErrorBanner, Modal, Pagination, Spinner } from '../components/ui'

/** First letter of the company name, used for the avatar tile. */
function initial(name: string) {
  return name.trim().charAt(0).toUpperCase() || '?'
}

export function CompaniesPage() {
  const [page, setPage] = useState(0)
  const [editing, setEditing] = useState<Company | null>(null)
  const [creating, setCreating] = useState(false)
  const [actionError, setActionError] = useState<ApiError>()

  const load = useCallback(() => companies.list(page), [page])
  const { data, error, loading, reload } = useAsync(load, [page])

  // Deleting the last record on the last page leaves us past the end: the server
  // returns an empty page even though records exist. Step back rather than
  // showing an empty list.
  useEffect(() => {
    if (data && data.content.length === 0 && data.totalElements > 0 && page > 0) {
      setPage(Math.max(0, data.totalPages - 1))
    }
  }, [data, page])

  async function save(input: CompanyInput) {
    if (editing) await companies.update(editing.id, input)
    else await companies.create(input)
    setEditing(null)
    setCreating(false)
    reload()
  }

  /**
   * Deleting a company that still has applications comes back as a 409. Rather
   * than pre-checking, the conflict is caught and the user is offered the
   * cascade the API already supports.
   */
  async function remove(company: Company) {
    setActionError(undefined)
    try {
      await companies.remove(company.id)
      reload()
    } catch (caught) {
      const failure = caught as ApiError
      if (failure.code === 'CONFLICT') {
        const alsoDeleteApplications = window.confirm(
          `${failure.message}\n\nDelete this company and all of its applications?`,
        )
        if (alsoDeleteApplications) {
          // The cascade needs its own guard: a failure here is a separate
          // request and would otherwise go unreported.
          try {
            await companies.remove(company.id, true)
            reload()
          } catch (cascadeFailure) {
            setActionError(cascadeFailure as ApiError)
          }
        }
        return
      }
      setActionError(failure)
    }
  }

  function closeForm() {
    setCreating(false)
    setEditing(null)
  }

  return (
    <div className="space-y-5">
      <header className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold text-slate-900">Companies</h1>
          <p className="mt-0.5 text-sm text-slate-500">
            Open a company to track its applications.
          </p>
        </div>
        <Button variant="primary" onClick={() => setCreating(true)}>
          + Add company
        </Button>
      </header>

      {actionError && (
        <ErrorBanner error={actionError} onDismiss={() => setActionError(undefined)} />
      )}
      {error && <ErrorBanner error={error} />}

      {loading && !data ? (
        <Spinner />
      ) : data && data.totalElements === 0 ? (
        // Keyed off totalElements, not the current page: an empty page is not
        // the same as an empty database.
        <EmptyState title="No companies yet" hint="Add one to start tracking applications." />
      ) : (
        <div className="animate-rise overflow-hidden rounded-2xl bg-white shadow-sm ring-1 ring-slate-200">
          <ul className="divide-y divide-slate-100">
            {data?.content.map((company) => (
              <li
                key={company.id}
                className="group flex flex-wrap items-center gap-4 px-4 py-3.5 transition-colors hover:bg-slate-50/80"
              >
                <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-gradient-to-br from-slate-700 to-slate-900 text-sm font-bold text-white shadow-sm">
                  {initial(company.name)}
                </span>

                <div className="min-w-0 flex-1">
                  <Link
                    to={`/companies/${company.id}`}
                    className="font-semibold text-slate-900 transition-colors group-hover:text-indigo-600"
                  >
                    {company.name}
                  </Link>
                  <p className="truncate text-sm text-slate-500">
                    {company.role}
                    <span className="mx-1.5 text-slate-300">·</span>
                    {company.location}
                  </p>
                </div>

                <div className="flex gap-2">
                  <Button onClick={() => setEditing(company)}>Edit</Button>
                  <Button variant="danger" onClick={() => remove(company)}>
                    Delete
                  </Button>
                </div>
              </li>
            ))}
          </ul>

          {data && (
            <div className="px-4 pb-3.5">
              <Pagination
                page={data.page}
                totalPages={data.totalPages}
                totalElements={data.totalElements}
                onChange={setPage}
              />
            </div>
          )}
        </div>
      )}

      {(creating || editing) && (
        <Modal title={editing ? 'Edit company' : 'Add company'} onClose={closeForm}>
          <CompanyForm
            company={editing ?? undefined}
            onSubmit={save}
            onCancel={closeForm}
          />
        </Modal>
      )}
    </div>
  )
}
