import { PencilSimple, Plus } from '@phosphor-icons/react'
import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router'
import { recordView, useDelete, useEpics, useTasks } from '../api'
import { DeleteButton } from '../components/Dialog'
import { EpicDialog } from '../components/EpicDialog'
import { QuickAdd } from '../components/QuickAdd'
import { Loaded } from '../components/State'
import { TaskMeta } from '../components/TaskMeta'
import { byPosition, plural } from '../logic'
import { EPIC_STATUS, STATUSES, STATUS_LABEL, type Epic, type Task } from '../types'

const tasksWord = (n: number) => plural(n, 'задача', 'задачи', 'задач')

function Progress({ epic }: { epic: Epic }) {
  return (
    <div className="progress">
      <progress max={epic.total || 1} value={epic.done} data-color={epic.color} aria-label="Готово задач" />
      <span>{epic.total ? `${epic.done} из ${epic.total}` : 'Нет задач'}</span>
    </div>
  )
}

export function EpicsPage() {
  const epics = useEpics()
  const [creating, setCreating] = useState(false)
  const navigate = useNavigate()
  return (
    <Loaded queries={[epics]}>{() => (
      <>
        <header className="page-head">
          <div>
            <h1>Эпики</h1>
            <p className="lead">Большие дела, разбитые на задачи.</p>
          </div>
          <button className="button primary" onClick={() => setCreating(true)}><Plus size={18} weight="bold" />Новый эпик</button>
        </header>
        {epics.data!.length === 0
          ? <div className="empty"><p>Эпиков пока нет. Начните с одного большого дела, например «Ремонт кухни» или «Запуск сайта».</p></div>
          : (
            <ul className="epic-list">
              {epics.data!.map((epic) => (
                <li key={epic.id}>
                  <Link to={`/epics/${epic.id}`} className="epic-card" data-color={epic.color}>
                    <span className="epic-status">{EPIC_STATUS[epic.status]}</span>
                    <strong>{epic.title}</strong>
                    {epic.description && <span className="epic-text">{epic.description}</span>}
                    <Progress epic={epic} />
                  </Link>
                </li>
              ))}
            </ul>
          )}
        {creating && <EpicDialog onClose={() => setCreating(false)} onSaved={(e) => navigate(`/epics/${e.id}`)} />}
      </>
    )}</Loaded>
  )
}

export function EpicPage() {
  const id = Number(useParams().id)
  const epics = useEpics()
  const tasks = useTasks()
  const epic = epics.data?.find((e) => e.id === id)
  const exists = Boolean(epic)
  useEffect(() => { if (exists) recordView('EPIC', id) }, [exists, id])
  return (
    <Loaded queries={[epics, tasks]}>{() => epic
      ? <EpicView epic={epic} tasks={tasks.data!.filter((t) => t.epicId === id).sort(byPosition)} />
      : <div className="empty"><p>Такого эпика нет. Возможно, его удалили.</p><Link className="button" to="/epics">Все эпики</Link></div>
    }</Loaded>
  )
}

function EpicView({ epic, tasks }: { epic: Epic; tasks: Task[] }) {
  const [editing, setEditing] = useState(false)
  const [armed, setArmed] = useState(false)
  const [, setParams] = useSearchParams()
  const remove = useDelete('epics')
  const navigate = useNavigate()
  return (
    <article className="epic-page">
      <Link to="/epics" className="back">Все эпики</Link>
      <header className="page-head">
        <div>
          <h1><span className="dot" data-color={epic.color} />{epic.title}</h1>
          {epic.description && <p className="lead prewrap">{epic.description}</p>}
        </div>
        <button className="button" onClick={() => setEditing(true)}><PencilSimple size={18} />Изменить</button>
      </header>
      <div className="epic-summary"><span>{EPIC_STATUS[epic.status]}</span><Progress epic={epic} /></div>
      {STATUSES.map((status) => {
        const rows = tasks.filter((t) => t.status === status)
        return rows.length > 0 && (
          <section key={status} className="rows">
            <h2>{STATUS_LABEL[status]}</h2>
            <ul>{rows.map((task) => (
              <li key={task.id}>
                <button onClick={() => setParams((p) => { p.set('task', String(task.id)); return p })}>
                  <span className="card-title">{task.title}</span><TaskMeta task={task} />
                </button>
              </li>
            ))}</ul>
          </section>
        )
      })}
      <QuickAdd status="NEW" epicId={epic.id} />
      <footer className="danger-zone">
        <DeleteButton label="Удалить эпик" armed={armed} setArmed={setArmed} busy={remove.isPending}
          question={tasks.length ? `Вместе с ним удалится ${tasksWord(tasks.length)}.` : 'Удалить этот эпик?'}
          onDelete={() => remove.mutate(epic.id, { onSuccess: () => navigate('/epics', { replace: true }) })} />
      </footer>
      {editing && <EpicDialog epic={epic} onClose={() => setEditing(false)} />}
    </article>
  )
}
