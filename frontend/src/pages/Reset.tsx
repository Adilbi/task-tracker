import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useEffect, useState } from 'react'
import { Link } from 'react-router'
import { api } from '../api'

export function ResetPage() {
  const [token] = useState(() => window.location.hash.slice(1))
  const [password, setPassword] = useState('')
  const client = useQueryClient()
  // убираем ключ из адресной строки и истории браузера
  useEffect(() => { window.history.replaceState(window.history.state, '', '/reset') }, [])
  const save = useMutation({
    mutationFn: () => api('POST', '/api/auth/password/reset', { token, newPassword: password }),
    onSuccess: () => { client.clear() },
    onError: () => {},
  })
  return (
    <main className="auth-form solo">
      <h1>{save.isSuccess ? 'Пароль изменён' : 'Новый пароль'}</h1>
      {save.isSuccess ? (
        <><p className="lead" role="status">На всех устройствах нужно войти заново.</p><p><Link className="button primary" to="/">Войти</Link></p></>
      ) : token ? (
        <form className="form" onSubmit={(e) => { e.preventDefault(); save.mutate() }}>
          <label className="field"><span>Пароль, от 8 символов</span><input className="input" type="password" required autoFocus minLength={8} maxLength={72} autoComplete="new-password" value={password} onChange={(e) => setPassword(e.target.value)} /></label>
          {save.isError && <p className="error" role="alert">{save.error.message}</p>}
          <button className="button primary" disabled={save.isPending}>Сохранить пароль</button>
        </form>
      ) : <p className="lead">Откройте ссылку из письма ещё раз или запросите новую.</p>}
      {!save.isSuccess && <p className="switch"><Link to="/">Вернуться ко входу</Link></p>}
    </main>
  )
}
