import { api } from './client'
import type {
  Application,
  ApplicationInput,
  ApplicationStatus,
  Company,
  CompanyInput,
  PageResponse,
} from '../types'

/** One function per endpoint, so no component builds a URL itself. */

export const companies = {
  list: (page: number, size = 8) =>
    api.get<PageResponse<Company>>(`/companies?page=${page}&size=${size}`),

  get: (id: number) => api.get<Company>(`/companies/${id}`),

  create: (input: CompanyInput) => api.post<Company>('/companies', input),

  update: (id: number, input: CompanyInput) => api.put<Company>(`/companies/${id}`, input),

  /** Cascading also deletes the company's applications. */
  remove: (id: number, cascade = false) =>
    api.delete(`/companies/${id}${cascade ? '?cascade=true' : ''}`),
}

export const applications = {
  listByCompany: (companyId: number, page: number, status?: ApplicationStatus, size = 8) => {
    const params = new URLSearchParams({ page: String(page), size: String(size) })
    if (status) params.set('status', status)
    return api.get<PageResponse<Application>>(`/companies/${companyId}/applications?${params}`)
  },

  create: (companyId: number, input: ApplicationInput) =>
    api.post<Application>(`/companies/${companyId}/applications`, input),

  update: (id: number, input: ApplicationInput) =>
    api.put<Application>(`/applications/${id}`, input),

  /** The only way to move an application through the pipeline. */
  changeStatus: (id: number, status: ApplicationStatus) =>
    api.patch<Application>(`/applications/${id}/status`, { status }),

  remove: (id: number) => api.delete(`/applications/${id}`),
}
