import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Link } from 'react-router'
import { api, useHistory } from '../api'
import { Loaded } from '../components/State'
import { dueLabel, isoDay } from '../logic'
import { STATUS_ONE } from '../types'

export function HistoryPage() {
  const history = useHistory()
  const client = useQueryClient()
  const clear = useMutation({
    mutationFn: () => api('DELETE', '/api/history'),
    onSuccess: () => client.invalidateQueries({ queryKey: ['history'] }),
  })
  const today = isoDay(new Date())
  return (
    <Loaded queries={[history]}>{() => {
      const days = Map.groupBy(history.data!, (item) => isoDay(new Date(item.viewedAt)))
      return (
        <>
          <header className="page-head">
            <div><h1>История</h1><p className="lead">Последние 50 задач и эпиков, которые вы открывали.</p></div>
            {history.data!.length > 0 && <button className="button" disabled={clear.isPending} onClick={() => clear.mutate()}>Очистить</button>}
          </header>
          {history.data!.length === 0 && <div className="empty"><p>Откройте любую задачу, и она появится здесь.</p></div>}
          {[...days].map(([day, items]) => (
            <section key={day} className="rows">
              <h2>{dueLabel(day, today)}</h2>
              <ul>{items.map((item) => (
                <li key={item.kind + item.id}>
                  <Link to={item.kind === 'EPIC' ? `/epics/${item.id}` : `/history?task=${item.id}`}>
                    <span className="card-title">{item.title}</span>
                    <span className="meta">
                      <span>{item.kind === 'EPIC' ? 'Эпик' : STATUS_ONE[item.status!]}</span>
                      <time dateTime={item.viewedAt}>{new Date(item.viewedAt).toLocaleTimeString('ru', { hour: '2-digit', minute: '2-digit' })}</time>
                    </span>
                  </Link>
                </li>
              ))}</ul>
            </section>
          ))}
        </>
      )
    }}</Loaded>
  )
}
