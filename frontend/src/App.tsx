import { ClockCounterClockwise, GearSix, Kanban, SignOut, Stack } from '@phosphor-icons/react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Link, NavLink, Route, Routes, useLocation } from 'react-router'
import { api, useMe } from './api'
import { Loaded } from './components/State'
import { TaskDialogRoute } from './components/TaskDialog'
import { AuthPage } from './pages/Auth'
import { BoardPage } from './pages/Board'
import { EpicPage, EpicsPage } from './pages/Epics'
import { HistoryPage } from './pages/History'
import { ResetPage } from './pages/Reset'
import { SettingsPage } from './pages/Settings'
import type { Account } from './types'

export function App() {
  const { pathname } = useLocation()
  const me = useMe()
  if (pathname === '/reset') return <ResetPage />
  return <Loaded queries={[me]}>{() => me.data ? <Shell me={me.data} /> : <AuthPage />}</Loaded>
}

function Shell({ me }: { me: Account }) {
  const client = useQueryClient()
  const logout = useMutation({
    mutationFn: () => api('POST', '/api/auth/logout'),
    onSuccess: () => { client.clear(); window.location.assign('/') },
  })
  return (
    <div className="shell">
      <a className="skip" href="#main">К содержимому</a>
      <aside>
        <Link to="/" className="brand"><img src="/favicon.svg" alt="" width="30" height="30" />Трекер задач</Link>
        <nav aria-label="Разделы">
          <NavLink to="/" end><Kanban size={21} />Доска</NavLink>
          <NavLink to="/epics"><Stack size={21} />Эпики</NavLink>
          <NavLink to="/history"><ClockCounterClockwise size={21} />История</NavLink>
          <NavLink to="/settings"><GearSix size={21} />Настройки</NavLink>
        </nav>
        <div className="who">
          <span title={me.email}>{me.name}</span>
          <button className="icon-button" onClick={() => logout.mutate()} disabled={logout.isPending} aria-label="Выйти" title="Выйти"><SignOut size={20} /></button>
        </div>
      </aside>
      <main id="main" tabIndex={-1}>
        <Routes>
          <Route path="/" element={<BoardPage />} />
          <Route path="/epics" element={<EpicsPage />} />
          <Route path="/epics/:id" element={<EpicPage />} />
          <Route path="/history" element={<HistoryPage />} />
          <Route path="/settings" element={<SettingsPage me={me} />} />
          <Route path="*" element={<div className="empty"><p>Такой страницы нет.</p><Link className="button" to="/">На доску</Link></div>} />
        </Routes>
        <TaskDialogRoute />
      </main>
    </div>
  )
}
