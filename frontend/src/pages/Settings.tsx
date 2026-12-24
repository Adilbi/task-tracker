import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '../api'
import { Choice } from '../components/Choice'
import { toast } from '../components/Toast'
import { getTheme, setTheme, type Theme } from '../theme'
import type { Account } from '../types'

const THEMES: Record<Theme, string> = { system: 'Как в системе', light: 'Светлая', dark: 'Тёмная' }

export function SettingsPage({ me }: { me: Account }) {
  const client = useQueryClient()
  const [theme, pick] = useState(getTheme)
  const [name, setName] = useState(me.name)
  const [current, setCurrent] = useState('')
  const [next, setNext] = useState('')
  const [deleting, setDeleting] = useState(false)
  const [password, setPassword] = useState('')

  const rename = useMutation({
    mutationFn: () => api<Account>('PUT', '/api/auth/me', { name }),
    onSuccess: (account) => { client.setQueryData(['me'], account); toast('Имя сохранено') },
  })
  const change = useMutation({
    mutationFn: () => api('POST', '/api/auth/password', { currentPassword: current, newPassword: next }),
    onSuccess: () => { setCurrent(''); setNext(''); toast('Пароль изменён, другие устройства вышли из аккаунта') },
  })
  const remove = useMutation({
    mutationFn: () => api('DELETE', '/api/auth/me', { password }),
    onSuccess: () => { client.clear(); window.location.assign('/') },
  })

  return (
    <div className="settings">
      <header className="page-head"><div><h1>Настройки</h1><p className="lead">{me.email}</p></div></header>
      <section>
        <Choice legend="Тема" name="theme" options={['system', 'light', 'dark']} labels={THEMES} value={theme} onChange={(t) => { setTheme(t); pick(t) }} />
      </section>
      <form onSubmit={(e) => { e.preventDefault(); rename.mutate() }}>
        <label className="field"><span>Имя</span><input className="input" required maxLength={80} autoComplete="name" value={name} onChange={(e) => setName(e.target.value)} /></label>
        <button className="button" disabled={rename.isPending || !name.trim() || name === me.name}>Сохранить имя</button>
      </form>
      <form onSubmit={(e) => { e.preventDefault(); change.mutate() }}>
        <h2>Пароль</h2>
        <label className="field"><span>Текущий пароль</span><input className="input" type="password" required autoComplete="current-password" value={current} onChange={(e) => setCurrent(e.target.value)} /></label>
        <label className="field"><span>Новый пароль, от 8 символов</span><input className="input" type="password" required minLength={8} maxLength={72} autoComplete="new-password" value={next} onChange={(e) => setNext(e.target.value)} /></label>
        <button className="button" disabled={change.isPending}>Сменить пароль</button>
      </form>
      <form onSubmit={(e) => { e.preventDefault(); remove.mutate() }}>
        <h2>Удаление аккаунта</h2>
        <p>Все задачи, эпики и история удалятся без возможности восстановления.</p>
        {deleting ? (
          <>
            <label className="field"><span>Введите пароль</span><input className="input" type="password" required autoFocus autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} /></label>
            <div className="confirm"><button className="button danger" disabled={remove.isPending}>Удалить навсегда</button><button type="button" className="button quiet" onClick={() => setDeleting(false)}>Оставить</button></div>
          </>
        ) : <button type="button" className="button quiet" onClick={() => setDeleting(true)}>Удалить аккаунт</button>}
      </form>
    </div>
  )
}
