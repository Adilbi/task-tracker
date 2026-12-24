import type { ReactNode } from 'react'

/** Общая обёртка загрузки и ошибки для страниц. */
export function Loaded({ queries, children }: {
  queries: { isPending: boolean; isError: boolean; error: Error | null; refetch: () => unknown }[]; children: () => ReactNode
}) {
  const failed = queries.find((q) => q.isError && q.isPending === false)
  if (failed) {
    return (
      <div className="empty" role="alert">
        <p>{failed.error?.message}</p>
        <button className="button" onClick={() => queries.forEach((q) => q.refetch())}>Повторить</button>
      </div>
    )
  }
  if (queries.some((q) => q.isPending)) return <p className="loading" role="status">Загружаем…</p>
  return children()
}
