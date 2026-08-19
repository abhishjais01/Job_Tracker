import { useCallback, useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { applications, companies } from '../api/resources'
import type { Application, ApplicationInput, ApplicationStatus } from '../types'
import { ApiError } from '../api/client'
import { useAsync } from '../hooks/useAsync'
import { ApplicationForm } from '../components/ApplicationForm'
import { StatusPipeline } from '../components/StatusPipeline'
import {
  Button,
  EmptyState,
  ErrorBanner,
  Modal,
  Pagination,
  Spinner,
  STATUS_STYLE,
  StatusBadge,
} from '../components/ui'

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

  // Deleting the last record on the last page leaves us past the end: the server
  // returns an empty page even though records exist. Step back rather than
  // showing an empty list.
  useEffect(() => {
    const data = list.data
    if (data && data.content.length === 0 && data.totalElements > 0 && page > 0) {
      setPage(Math.max(0, data.totalPages - 1))
    }
  }, [list.data, page])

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

  function closeForm() {
    setCreating(false)
    setEditing(null)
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

      <header className="flex flex-wrap items-center justify-between gap-4 rounded-2xl bg-white p-5 shadow-sm ring-1 ring-slate-200">
        <div className="flex items-center gap-4">
          <span className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-gradient-to-br from-slate-700 to-slate-900 text-lg font-bold text-white shadow-sm">
            {(company.data?.name ?? '?').trim().charAt(0).toUpperCase()}
          </span>
          <div>
            <h1 className="text-2xl font-semibold text-slate-900">{company.data?.name ?? '…'}</h1>
            {company.data && (
              <p className="mt-0.5 text-sm text-slate-500">
                {company.data.role}
                <span className="mx-1.5 text-slate-300">·</span>
                {company.data.location}
              </p>
            )}
          </div>
        </div>
        <Button variant="primary" onClick={() => setCreating(true)}>
          + Add application
        </Button>
      </header>

      <div className="flex flex-wrap items-center gap-1.5">
        {FILTERS.map((option) => {
          const active = filter === option
          return (
            <button
              key={option}
              onClick={() => {
                setFilter(option)
                setPage(0) // a narrower result set may not have the current page
                setActionError(undefined) // the previous failure no longer applies
              }}
              className={`inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 text-xs font-semibold transition-all ${
                active
                  ? 'bg-slate-900 text-white shadow-sm'
                  : 'bg-white text-slate-600 ring-1 ring-inset ring-slate-200 hover:bg-slate-50 hover:text-slate-900'
              }`}
            >
              {option !== 'ALL' && (
                <span
                  className={`h-1.5 w-1.5 rounded-full ${active ? 'bg-white/70' : STATUS_STYLE[option].dot}`}
                />
              )}
              {option === 'ALL' ? 'All' : option}
            </button>
          )
        })}
        {list.data && (
          <span className="ml-auto text-xs text-slate-400">
            {list.data.totalElements} {list.data.totalElements === 1 ? 'application' : 'applications'}
          </span>
        )}
      </div>

      {actionError && (
        <ErrorBanner error={actionError} onDismiss={() => setActionError(undefined)} />
      )}
      {list.error && <ErrorBanner error={list.error} />}

      {list.loading && !list.data ? (
        <Spinner />
      ) : list.data && list.data.totalElements === 0 ? (
        // Keyed off totalElements, not the current page: an empty page is not
        // the same as no matching applications.
        <EmptyState
          title={filter === 'ALL' ? 'No applications yet' : `Nothing at ${filter}`}
          hint={filter === 'ALL' ? 'Add one to start tracking it.' : 'Try a different stage.'}
        />
      ) : (
        <div className="space-y-3">
          {list.data?.content.map((application) => (
            <article
              key={application.id}
              className="animate-rise relative space-y-4 overflow-hidden rounded-2xl bg-white p-4 pl-5 shadow-sm ring-1 ring-slate-200 transition-shadow hover:shadow-md"
            >
              {/* Colour stripe echoing the current stage. */}
              <span
                className={`absolute inset-y-0 left-0 w-1 ${STATUS_STYLE[application.status].bar}`}
              />

              <div className="flex flex-wrap items-start justify-between gap-3">
                <div className="min-w-0">
                  <div className="flex flex-wrap items-center gap-2">
                    <StatusBadge status={application.status} />
                    <span className="text-sm text-slate-500">
                      applied {application.appliedDate}
                    </span>
                  </div>
                  {application.notes && (
                    <p className="mt-2 text-sm leading-relaxed text-slate-700">
                      {application.notes}
                    </p>
                  )}
                </div>
                <div className="flex gap-2">
                  <Button onClick={() => setEditing(application)}>Edit</Button>
                  <Button variant="danger" onClick={() => remove(application)}>
                    Delete
                  </Button>
                </div>
              </div>

              <div className="border-t border-slate-100 pt-4">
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
        <Modal title={editing ? 'Edit application' : 'Add application'} onClose={closeForm}>
          <ApplicationForm
            application={editing ?? undefined}
            onSubmit={save}
            onCancel={closeForm}
          />
        </Modal>
      )}
    </div>
  )
}

function BackLink() {
  return (
    <Link
      to="/"
      className="inline-flex items-center gap-1 text-sm font-medium text-slate-500 transition-colors hover:text-slate-900"
    >
      ← All companies
    </Link>
  )
}
