import { useCallback, useEffect, useState } from 'react'
import { ApiError } from '../api/client'

/**
 * Runs a fetch and tracks its loading, data and error states.
 *
 * Small on purpose: a data-fetching library would be more capable than this app
 * needs, and this is a few lines that can be read in one sitting.
 */
export function useAsync<T>(load: () => Promise<T>, deps: unknown[]) {
  const [data, setData] = useState<T>()
  const [error, setError] = useState<ApiError>()
  const [loading, setLoading] = useState(true)
  const [reloadCount, setReloadCount] = useState(0)

  const reload = useCallback(() => setReloadCount((count) => count + 1), [])

  useEffect(() => {
    // Guards against a slow response arriving after the inputs changed and
    // overwriting newer data.
    let stale = false
    setLoading(true)

    load()
      .then((result) => {
        if (stale) return
        setData(result)
        setError(undefined)
      })
      .catch((caught) => {
        if (!stale) setError(caught as ApiError)
      })
      .finally(() => {
        if (!stale) setLoading(false)
      })

    return () => {
      stale = true
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...deps, reloadCount])

  return { data, error, loading, reload }
}
