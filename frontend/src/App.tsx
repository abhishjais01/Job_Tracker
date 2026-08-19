import { BrowserRouter, Link, Route, Routes } from 'react-router-dom'
import { CompaniesPage } from './pages/CompaniesPage'
import { CompanyDetailPage } from './pages/CompanyDetailPage'

export default function App() {
  return (
    <BrowserRouter>
      {/* A soft indigo wash at the top fading into the page background. */}
      <div className="min-h-screen bg-slate-50 bg-[radial-gradient(60rem_28rem_at_50%_-8rem,var(--color-indigo-100),transparent)]">
        <header className="sticky top-0 z-40 border-b border-slate-200/70 bg-white/80 backdrop-blur">
          <div className="mx-auto flex max-w-5xl items-center gap-2.5 px-4 py-3">
            <Link to="/" className="flex items-center gap-2.5">
              <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-slate-900 text-sm font-bold text-white">
                J
              </span>
              <span className="font-semibold tracking-tight text-slate-900">
                Job Application Tracker
              </span>
            </Link>
          </div>
        </header>

        <main className="mx-auto max-w-5xl px-4 py-8">
          <Routes>
            <Route path="/" element={<CompaniesPage />} />
            <Route path="/companies/:id" element={<CompanyDetailPage />} />
            <Route
              path="*"
              element={
                <div className="rounded-2xl bg-white p-10 text-center shadow-sm ring-1 ring-slate-200">
                  <p className="font-medium text-slate-900">Page not found</p>
                  <Link to="/" className="mt-1 block text-sm text-indigo-600 hover:underline">
                    Back to companies
                  </Link>
                </div>
              }
            />
          </Routes>
        </main>
      </div>
    </BrowserRouter>
  )
}
