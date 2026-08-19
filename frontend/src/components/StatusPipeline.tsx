import type { Application, ApplicationStatus } from '../types'
import { Button, StatusBadge } from './ui'

/** Display order for the transition buttons: progress first, rejection last. */
const STAGE_ORDER: ApplicationStatus[] = ['APPLIED', 'INTERVIEW', 'OFFER', 'REJECTED']

/**
 * Shows where an application sits in the pipeline and offers only the moves the
 * server says are legal.
 *
 * The buttons come straight from `nextStates` on the response — the client
 * never decides what is allowed, it only renders what the API reports. An
 * application in a final stage therefore has no buttons at all, and the server
 * still rejects an illegal move if one is somehow attempted.
 */
export function StatusPipeline({
  application,
  onChange,
  busy,
}: {
  application: Application
  onChange: (status: ApplicationStatus) => void
  busy: boolean
}) {
  // A rejection replaces the final step; every other path ends at an offer.
  const track: ApplicationStatus[] =
    application.status === 'REJECTED'
      ? ['APPLIED', 'INTERVIEW', 'REJECTED']
      : ['APPLIED', 'INTERVIEW', 'OFFER']

  const currentStep = track.indexOf(application.status)
  const isFinal = application.nextStates.length === 0

  // nextStates comes from a Set on the server, so its order is not guaranteed.
  // Sorting here keeps the buttons in a stable, sensible order between renders.
  const moves = [...application.nextStates].sort(
    (a, b) => STAGE_ORDER.indexOf(a) - STAGE_ORDER.indexOf(b),
  )

  return (
    <div className="space-y-3">
      <div className="flex items-center">
        {track.map((stage, index) => {
          const reached = index <= currentStep
          const isCurrent = index === currentStep
          return (
            <div key={stage} className="flex flex-1 items-center last:flex-none">
              <div className="flex flex-col items-center gap-1">
                <div
                  className={`flex h-7 w-7 items-center justify-center rounded-full text-xs font-semibold ring-1 ring-inset ${
                    isCurrent
                      ? 'bg-slate-900 text-white ring-slate-900'
                      : reached
                        ? 'bg-slate-200 text-slate-600 ring-slate-300'
                        : 'bg-white text-slate-300 ring-slate-200'
                  }`}
                >
                  {reached && !isCurrent ? '✓' : index + 1}
                </div>
                <span
                  className={`text-[11px] font-medium ${reached ? 'text-slate-700' : 'text-slate-400'}`}
                >
                  {stage}
                </span>
              </div>
              {index < track.length - 1 && (
                <div
                  className={`mx-2 mb-4 h-px flex-1 ${index < currentStep ? 'bg-slate-400' : 'bg-slate-200'}`}
                />
              )}
            </div>
          )
        })}
      </div>

      {isFinal ? (
        <p className="text-xs text-slate-500">
          <StatusBadge status={application.status} /> is a final stage — no further changes.
        </p>
      ) : (
        <div className="flex flex-wrap items-center gap-2">
          <span className="text-xs font-medium text-slate-500">Move to</span>
          {moves.map((next) => (
            <Button key={next} onClick={() => onChange(next)} disabled={busy}>
              {next}
            </Button>
          ))}
        </div>
      )}
    </div>
  )
}
