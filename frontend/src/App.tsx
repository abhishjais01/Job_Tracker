import { BrowserRouter, Route, Routes } from 'react-router-dom'
import { CompaniesPage } from './pages/CompaniesPage'
import { CompanyDetailPage } from './pages/CompanyDetailPage'

export default function App() {
  return (
    <BrowserRouter>
      <div className="min-h-screen bg-slate-50">
        <header className="border-b border-slate-200 bg-white">
          <div className="mx-auto max-w-4xl px-4 py-3">
            <span className="font-semibold tracking-tight text-slate-900">
              Job Application Tracker
            </span>
          </div>
        </header>

        <main className="mx-auto max-w-4xl px-4 py-6">
          <Routes>
            <Route path="/" element={<CompaniesPage />} />
            <Route path="/companies/:id" element={<CompanyDetailPage />} />
            <Route path="*" element={<p className="text-slate-600">Page not found.</p>} />
          </Routes>
        </main>
      </div>
    </BrowserRouter>
  )
}
