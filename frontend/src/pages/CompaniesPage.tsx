import { useCallback, useState } from 'react'
import { Link } from 'react-router-dom'
import { companies } from '../api/resources'
import type { Company, CompanyInput } from '../types'
import { ApiError } from '../api/client'
import { useAsync } from '../hooks/useAsync'
import { CompanyForm } from '../components/CompanyForm'
import { Button, EmptyState, ErrorBanner, Modal, Pagination, Spinner } from '../components/ui'

export function CompaniesPage() {
  const [page, setPage] = useState(0)
  const [editing, setEditing] = useState<Company | null>(null)
  const [creating, setCreating] = useState(false)
  const [actionError, setActionError] = useState<ApiError>()

  const load = useCallback(() => companies.list(page), [page])
  const { data, error, loading, reload } = useAsync(load, [page])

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
          await companies.remove(company.id, true)
          reload()
          return
        }
        return
      }
      setActionError(failure)
    }
  }

  return (
    <div className="space-y-4">
      <header className="flex items-end justify-between gap-4">
        <div>
          <h1 className="text-xl font-semibold text-slate-900">Companies</h1>
          <p className="text-sm text-slate-500">Open a company to track its applications.</p>
        </div>
        <Button variant="primary" onClick={() => setCreating(true)}>
          Add company
        </Button>
      </header>

      {actionError && <ErrorBanner error={actionError} onDismiss={() => setActionError(undefined)} />}
      {error && <ErrorBanner error={error} />}

      {loading && !data ? (
        <Spinner />
      ) : data && data.content.length === 0 ? (
        <EmptyState title="No companies yet" hint="Add one to start tracking applications." />
      ) : (
        <div className="overflow-hidden rounded-xl bg-white ring-1 ring-slate-200">
          {/* A table on wide screens, stacked cards on narrow ones. */}
          <table className="hidden w-full text-sm sm:table">
            <thead className="border-b border-slate-200 bg-slate-50 text-left text-xs uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-4 py-2.5 font-medium">Company</th>
                <th className="px-4 py-2.5 font-medium">Role</th>
                <th className="px-4 py-2.5 font-medium">Location</th>
                <th className="px-4 py-2.5" />
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {data?.content.map((company) => (
                <tr key={company.id} className="hover:bg-slate-50">
                  <td className="px-4 py-3">
                    <Link
                      to={`/companies/${company.id}`}
                      className="font-medium text-slate-900 hover:underline"
                    >
                      {company.name}
                    </Link>
                  </td>
                  <td className="px-4 py-3 text-slate-600">{company.role}</td>
                  <td className="px-4 py-3 text-slate-600">{company.location}</td>
                  <td className="px-4 py-3">
                    <div className="flex justify-end gap-2">
                      <Button onClick={() => setEditing(company)}>Edit</Button>
                      <Button variant="danger" onClick={() => remove(company)}>
                        Delete
                      </Button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>

          <ul className="divide-y divide-slate-100 sm:hidden">
            {data?.content.map((company) => (
              <li key={company.id} className="space-y-2 p-4">
                <Link to={`/companies/${company.id}`} className="font-medium text-slate-900">
                  {company.name}
                </Link>
                <p className="text-sm text-slate-600">
                  {company.role} · {company.location}
                </p>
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
            <div className="px-4 pb-3">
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
        <Modal
          title={editing ? 'Edit company' : 'Add company'}
          onClose={() => {
            setCreating(false)
            setEditing(null)
          }}
        >
          <CompanyForm
            company={editing ?? undefined}
            onSubmit={save}
            onCancel={() => {
              setCreating(false)
              setEditing(null)
            }}
          />
        </Modal>
      )}
    </div>
  )
}
