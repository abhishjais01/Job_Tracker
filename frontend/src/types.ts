/** Mirrors the DTOs the backend returns. Kept in one file so a change to the
 *  API contract shows up as type errors rather than as runtime surprises. */

export type ApplicationStatus = 'APPLIED' | 'INTERVIEW' | 'OFFER' | 'REJECTED'

/** The pipeline in display order, used for the progress indicator. */
export const PIPELINE: ApplicationStatus[] = ['APPLIED', 'INTERVIEW', 'OFFER']

export interface Company {
  id: number
  name: string
  role: string
  location: string
  createdAt: string
  updatedAt: string
}

export interface Application {
  id: number
  companyId: number
  companyName: string
  status: ApplicationStatus
  /** Stages this application may move to next. Empty once it is final. */
  nextStates: ApplicationStatus[]
  appliedDate: string
  notes?: string
  createdAt: string
  updatedAt: string
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  last: boolean
}

export interface FieldError {
  field: string
  message: string
}

/** The single error shape every failed request returns. */
export interface ApiErrorBody {
  timestamp: string
  status: number
  error: string
  message: string
  path: string
  fieldErrors?: FieldError[]
}

export interface CompanyInput {
  name: string
  role: string
  location: string
}

export interface ApplicationInput {
  appliedDate: string
  notes: string
}
