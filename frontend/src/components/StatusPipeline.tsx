import type { Application, ApplicationStatus } from '../types'
import { Button, STATUS_STYLE, StatusBadge } from './ui'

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
  const accent = STATUS_STYLE[application.status]

  // nextStates comes from a Set on the server, so its order is not guaranteed.
  // Sorting here keeps the buttons in a stable, sensible order between renders.
  const moves = [...application.nextStates].sort(
    (a, b) => STAGE_ORDER.indexOf(a) - STAGE_ORDER.indexOf(b),
  )

  return (
    <div className="space-y-4">
      <div className="flex items-start">
        {track.map((stage, index) => {
          const reached = index <= currentStep
          const isCurrent = index === currentStep
          return (
            <div key={stage} className="flex flex-1 items-center last:flex-none">
              <div className="flex flex-col items-center gap-1.5">
                <div
                  className={`flex h-7 w-7 items-center justify-center rounded-full text-[11px] font-bold transition-all ${
                    isCurrent
                      ? `${accent.bar} text-white shadow-sm ring-4 ring-slate-100`
                      : reached
                        ? 'bg-slate-800 text-white'
                        : 'bg-white text-slate-300 ring-1 ring-slate-200'
                  }`}
                >
                  {reached && !isCurrent ? '✓' : index + 1}
                </div>
                <span
                  className={`text-[10px] font-semibold tracking-wide ${
                    isCurrent ? 'text-slate-900' : reached ? 'text-slate-600' : 'text-slate-300'
                  }`}
                >
                  {stage}
                </span>
              </div>
              {index < track.length - 1 && (
                <div className="mx-2 mb-5 h-0.5 flex-1 rounded-full bg-slate-200">
                  <div
                    className={`h-full rounded-full transition-all duration-300 ${index < currentStep ? `w-full ${accent.bar}` : 'w-0'}`}
                  />
                </div>
              )}
            </div>
          )
        })}
      </div>

      {isFinal ? (
        <p className="flex items-center gap-2 text-xs text-slate-500">
          <StatusBadge status={application.status} />
          is a final stage — no further changes.
        </p>
      ) : (
        <div className="flex flex-wrap items-center gap-2">
          <span className="text-xs font-semibold tracking-wide text-slate-400 uppercase">
            Move to
          </span>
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
