import { useCallback, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { applications, companies } from '../api/resources'
import type { Application, ApplicationInput, ApplicationStatus } from '../types'
import { ApiError } from '../api/client'
import { useAsync } from '../hooks/useAsync'
import { ApplicationForm } from '../components/ApplicationForm'
import { StatusPipeline } from '../components/StatusPipeline'
import { Button, EmptyState, ErrorBanner, Modal, Pagination, Spinner, StatusBadge } from '../components/ui'

const FILTERS: (ApplicationStatus | 'ALL')[] = ['ALL', 'APPLIED', 'INTERVIEW', 'OFFER', 'REJECTED']

export function CompanyDetailPage() {
  const companyId = Number(useParams().id)

  const [page, setPage] = useState(0)
  const [filter, setFilter] = useState<ApplicationStatus | 'ALL'>('ALL')
  const [editing, setEditing] = useState<Application | null>(null)
  const [creating, setCreating] = useState(false)
  const [busyId, setBusyId] = useState<number>()
  const [actionError, setActionError] = useState<ApiError>()

  const loadCompany = useCallback(() => companies.get(companyId), [companyId])
  const company = useAsync(loadCompany, [companyId])

  const loadApplications = useCallback(
    () => applications.listByCompany(companyId, page, filter === 'ALL' ? undefined : filter),
    [companyId, page, filter],
  )
  const list = useAsync(loadApplications, [companyId, page, filter])

  async function save(input: ApplicationInput) {
    if (editing) await applications.update(editing.id, input)
    else await applications.create(companyId, input)
    setEditing(null)
    setCreating(false)
    list.reload()
  }

  /**
   * The server is the authority on the pipeline. The UI only offers the moves
   * it reported, but a refusal is still surfaced rather than swallowed.
   */
  async function changeStatus(application: Application, status: ApplicationStatus) {
    setActionError(undefined)
    setBusyId(application.id)
    try {
      await applications.changeStatus(application.id, status)
      list.reload()
    } catch (caught) {
      setActionError(caught as ApiError)
    } finally {
      setBusyId(undefined)
    }
  }

  async function remove(application: Application) {
    setActionError(undefined)
    try {
      await applications.remove(application.id)
      list.reload()
    } catch (caught) {
      setActionError(caught as ApiError)
    }
  }

  if (company.error) {
    return (
      <div className="space-y-4">
        <BackLink />
        <ErrorBanner error={company.error} />
      </div>
    )
  }

  return (
    <div className="space-y-5">
      <BackLink />

      <header className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-xl font-semibold text-slate-900">
            {company.data?.name ?? '…'}
          </h1>
          {company.data && (
            <p className="text-sm text-slate-500">
              {company.data.role} · {company.data.location}
            </p>
          )}
        </div>
        <Button variant="primary" onClick={() => setCreating(true)}>
          Add application
        </Button>
      </header>

      <div className="flex flex-wrap gap-1.5">
        {FILTERS.map((option) => (
          <button
            key={option}
            onClick={() => {
              setFilter(option)
              setPage(0) // a narrower result set may not have the current page
            }}
            className={`rounded-full px-3 py-1 text-xs font-medium transition-colors ${
              filter === option
                ? 'bg-slate-900 text-white'
                : 'bg-white text-slate-600 ring-1 ring-inset ring-slate-300 hover:bg-slate-50'
            }`}
          >
            {option === 'ALL' ? 'All' : option}
          </button>
        ))}
      </div>

      {actionError && <ErrorBanner error={actionError} onDismiss={() => setActionError(undefined)} />}
      {list.error && <ErrorBanner error={list.error} />}

      {list.loading && !list.data ? (
        <Spinner />
      ) : list.data && list.data.content.length === 0 ? (
        <EmptyState
          title={filter === 'ALL' ? 'No applications yet' : `Nothing at ${filter}`}
          hint={filter === 'ALL' ? 'Add one to start tracking it.' : 'Try a different stage.'}
        />
      ) : (
        <div className="space-y-3">
          {list.data?.content.map((application) => (
            <article
              key={application.id}
              className="space-y-4 rounded-xl bg-white p-4 ring-1 ring-slate-200"
            >
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                  <div className="flex items-center gap-2">
                    <StatusBadge status={application.status} />
                    <span className="text-sm text-slate-500">
                      applied {application.appliedDate}
                    </span>
                  </div>
                  {application.notes && (
                    <p className="mt-2 text-sm text-slate-700">{application.notes}</p>
                  )}
                </div>
                <div className="flex gap-2">
                  <Button onClick={() => setEditing(application)}>Edit</Button>
                  <Button variant="danger" onClick={() => remove(application)}>
                    Delete
                  </Button>
                </div>
              </div>

              <div className="border-t border-slate-100 pt-3">
                <StatusPipeline
                  application={application}
                  busy={busyId === application.id}
                  onChange={(status) => changeStatus(application, status)}
                />
              </div>
            </article>
          ))}

          {list.data && (
            <Pagination
              page={list.data.page}
              totalPages={list.data.totalPages}
              totalElements={list.data.totalElements}
              onChange={setPage}
            />
          )}
        </div>
      )}

      {(creating || editing) && (
        <Modal
          title={editing ? 'Edit application' : 'Add application'}
          onClose={() => {
            setCreating(false)
            setEditing(null)
          }}
        >
          <ApplicationForm
            application={editing ?? undefined}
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

function BackLink() {
  return (
    <Link to="/" className="text-sm text-slate-500 hover:text-slate-900">
      ← All companies
    </Link>
  )
}
