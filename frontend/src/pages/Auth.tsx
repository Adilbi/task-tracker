import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { api } from '../api'
import type { Account, Epic, Status, Task } from '../types'
import { CardFace } from './Board'

type Sample = Pick<Task, 'title' | 'dueDate' | 'status' | 'priority' | 'description'>
const sample = (title: string, status: Status, rest: Partial<Sample> = {}): Sample =>
  ({ title, status, dueDate: null, priority: 'MEDIUM', description: '', ...rest })
const move: Pick<Epic, 'title' | 'color'> = { title: 'Переезд', color: 'LAKE' }

export function AuthPage() {
  const [mode, setMode] = useState<'login' | 'register' | 'forgot'>('login')
  const [form, setForm] = useState({ name: '', email: '', password: '' })
  const client = useQueryClient()
  const isNew = mode === 'register'
  const features = useQuery({ queryKey: ['features'], staleTime: Infinity, queryFn: () => api<{ passwordReset: boolean }>('GET', '/api/auth/features') })
  const submit = useMutation({
    mutationFn: () => api<Account>('POST', `/api/auth/${mode}`, isNew ? form : { email: form.email, password: form.password }),
    onSuccess: (account) => client.setQueryData(['me'], account),
    onError: () => {}, // ошибка видна прямо в форме
  })
  const field = (key: keyof typeof form) => ({ value: form[key], onChange: (e: { target: { value: string } }) => setForm({ ...form, [key]: e.target.value }) })
  if (mode === 'forgot') return <ForgotForm email={form.email} onBack={() => setMode('login')} />
  return (
    <main className="auth">
      <div className="auth-form">
        <h1>Дела под рукой</h1>
        <p className="lead">Записывайте задачи, собирайте большие дела в эпики и двигайте карточки по доске.</p>
        <form className="form" onSubmit={(e) => { e.preventDefault(); submit.mutate() }}>
          {isNew && <label className="field"><span>Имя</span><input className="input" required maxLength={80} autoComplete="name" {...field('name')} /></label>}
          <label className="field"><span>Почта</span><input className="input" type="email" required autoComplete="email" {...field('email')} /></label>
          <label className="field">
            <span>Пароль{isNew && ', от 8 символов'}</span>
            <input className="input" type="password" required minLength={isNew ? 8 : undefined} maxLength={72} autoComplete={isNew ? 'new-password' : 'current-password'} {...field('password')} />
          </label>
          {submit.isError && <p className="error" role="alert">{submit.error.message}</p>}
          <button className="button primary" disabled={submit.isPending}>{isNew ? 'Создать аккаунт' : 'Войти'}</button>
        </form>
        {!isNew && features.data?.passwordReset && (
          <p className="switch"><button className="link" onClick={() => { setMode('forgot'); submit.reset() }}>Забыли пароль?</button></p>
        )}
        <p className="switch">
          {isNew ? 'Уже есть аккаунт?' : 'Впервые здесь?'}{' '}
          <button className="link" onClick={() => { setMode(isNew ? 'login' : 'register'); submit.reset() }}>{isNew ? 'Войти' : 'Создать аккаунт'}</button>
        </p>
      </div>
      <figure className="auth-sample" aria-label="Пример доски">
        <div className="column" data-status="NEW"><h2>Новые</h2><div className="cards">
          <CardFace task={sample('Собрать документы', 'NEW')} epic={move} />
          <CardFace task={sample('Записаться к врачу', 'NEW', { priority: 'HIGH' })} />
        </div></div>
        <div className="column" data-status="IN_PROGRESS"><h2>В работе</h2><div className="cards">
          <CardFace task={sample('Найти грузчиков на субботу', 'IN_PROGRESS')} epic={move} />
        </div></div>
        <div className="column" data-status="DONE"><h2>Готово</h2><div className="cards">
          <CardFace task={sample('Купить коробки', 'DONE')} epic={move} />
        </div></div>
      </figure>
    </main>
  )
}

function ForgotForm({ email: initial, onBack }: { email: string; onBack: () => void }) {
  const [email, setEmail] = useState(initial)
  const send = useMutation({ mutationFn: () => api('POST', '/api/auth/password/forgot', { email }), onError: () => {} })
  return (
    <main className="auth-form solo">
      <h1>{send.isSuccess ? 'Проверьте почту' : 'Забыли пароль?'}</h1>
      {send.isSuccess ? (
        <p className="lead" role="status">Если адрес {email} зарегистрирован, мы отправили на него ссылку. Она действует 30 минут. Не видите письма? Загляните в «Спам».</p>
      ) : (
        <>
          <p className="lead">Пришлём ссылку, по которой можно задать новый.</p>
          <form className="form" onSubmit={(e) => { e.preventDefault(); send.mutate() }}>
            <label className="field"><span>Почта</span><input className="input" type="email" required autoFocus autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} /></label>
            {send.isError && <p className="error" role="alert">{send.error.message}</p>}
            <button className="button primary" disabled={send.isPending}>Прислать ссылку</button>
          </form>
        </>
      )}
      <p className="switch"><button className="link" onClick={onBack}>Вернуться ко входу</button></p>
    </main>
  )
}
