import {
  closestCorners, DndContext, DragOverlay, KeyboardSensor, MouseSensor, TouchSensor, useDroppable, useSensor, useSensors,
  type Announcements, type DragEndEvent, type DragOverEvent,
} from '@dnd-kit/core'
import { SortableContext, sortableKeyboardCoordinates, useSortable, verticalListSortingStrategy } from '@dnd-kit/sortable'
import { CSS } from '@dnd-kit/utilities'
import { MagnifyingGlass, Plus, TextAlignLeft } from '@phosphor-icons/react'
import { useMemo, useState, useSyncExternalStore } from 'react'
import { Link, useSearchParams } from 'react-router'
import { useEpics, useMoveTask, useTasks } from '../api'
import { QuickAdd } from '../components/QuickAdd'
import { Loaded } from '../components/State'
import { TaskMeta } from '../components/TaskMeta'
import { byPosition, daySummary, isoDay } from '../logic'
import { PRIORITIES, PRIORITY_LABEL, STATUSES, STATUS_LABEL, type Epic, type Status, type Task } from '../types'

type Columns = Record<Status, number[]>
const narrow = window.matchMedia('(max-width: 800px)')
const useNarrow = () => useSyncExternalStore(
  (cb) => { narrow.addEventListener('change', cb); return () => narrow.removeEventListener('change', cb) }, () => narrow.matches)

export function BoardPage() {
  const tasks = useTasks()
  const epics = useEpics()
  return <Loaded queries={[tasks, epics]}>{() => <Board tasks={tasks.data!} epics={epics.data!} />}</Loaded>
}

function Board({ tasks, epics }: { tasks: Task[]; epics: Epic[] }) {
  const [, setParams] = useSearchParams()
  const [query, setQuery] = useState('')
  const [priority, setPriority] = useState('')
  const [epicId, setEpicId] = useState('')
  const [active, setActive] = useState<Status>('NEW')
  const [drag, setDrag] = useState<{ id: number; columns: Columns } | null>(null)
  const isNarrow = useNarrow()
  const move = useMoveTask()

  const byId = useMemo(() => new Map(tasks.map((t) => [t.id, t])), [tasks])
  const epicById = useMemo(() => new Map(epics.map((e) => [e.id, e])), [epics])
  const filtered = Boolean(query.trim() || priority || epicId)
  const settled = useMemo(() => {
    const needle = query.trim().toLowerCase()
    const visible = tasks.filter((t) =>
      (!needle || t.title.toLowerCase().includes(needle) || t.description.toLowerCase().includes(needle))
      && (!priority || t.priority === priority)
      && (!epicId || (epicId === 'none' ? t.epicId === null : t.epicId === Number(epicId)))).sort(byPosition)
    return Object.fromEntries(STATUSES.map((s) => [s, visible.filter((t) => t.status === s).map((t) => t.id)])) as Columns
  }, [tasks, query, priority, epicId])
  const columns = drag?.columns ?? settled

  const sensors = useSensors(
    useSensor(MouseSensor, { activationConstraint: { distance: 6 } }),
    useSensor(TouchSensor, { activationConstraint: { delay: 220, tolerance: 8 } }),
    useSensor(KeyboardSensor, {
      coordinateGetter: sortableKeyboardCoordinates,
      keyboardCodes: { start: ['Space'], cancel: ['Escape'], end: ['Space', 'Enter'] },
    }),
  )

  const columnOf = (cols: Columns, id: string | number): Status =>
    (STATUSES as (string | number)[]).includes(id) ? (id as Status) : STATUSES.find((s) => cols[s].includes(Number(id)))!

  /** Новая раскладка, если отпустить карточку над over. */
  const place = (cols: Columns, e: DragOverEvent | DragEndEvent): Columns => {
    if (!e.over) return cols
    const id = Number(e.active.id)
    const from = columnOf(cols, id)
    const to = columnOf(cols, e.over.id)
    if (!from || !to || e.over.id === e.active.id) return cols
    const oldIndex = cols[from].indexOf(id)
    const target = cols[to].filter((x) => x !== id)
    let index = target.indexOf(Number(e.over.id))
    if (index === -1) index = target.length
    else if (from === to) index = cols[to].indexOf(Number(e.over.id))
    else {
      const rect = e.active.rect.current.translated
      if (rect && rect.top > e.over.rect.top + e.over.rect.height / 2) index += 1
    }
    if (from === to && index === oldIndex) return cols
    target.splice(index, 0, id)
    return { ...cols, [from]: cols[from].filter((x) => x !== id), [to]: target }
  }

  const finish = (e: DragEndEvent) => {
    if (drag && e.over) {
      const cols = place(drag.columns, e)
      const to = columnOf(cols, drag.id)
      const index = cols[to].indexOf(drag.id)
      const changed = to !== byId.get(drag.id)?.status || index !== settled[to].indexOf(drag.id)
      if (changed) move.mutate({ id: drag.id, status: to, beforeId: cols[to][index + 1] ?? null })
    }
    setDrag(null)
  }

  const name = (id: string | number) => byId.get(Number(id))?.title ?? STATUS_LABEL[id as Status] ?? ''
  const announcements: Announcements = {
    onDragStart: ({ active: a }) => `Взята задача «${name(a.id)}»`,
    onDragOver: ({ active: a, over }) => over ? `«${name(a.id)}» над «${name(over.id)}»` : undefined,
    onDragEnd: ({ active: a, over }) => over ? `«${name(a.id)}» перемещена` : 'Задача осталась на месте',
    onDragCancel: () => 'Перемещение отменено',
  }
  const open = (task: string) => setParams((p) => { p.set('task', task); return p })

  return (
    <>
      <header className="page-head">
        <div>
          <h1>Доска</h1>
          <p className="lead">{daySummary(tasks, isoDay(new Date()))}</p>
        </div>
        <button className="button primary" onClick={() => open('new')}><Plus size={18} weight="bold" />Новая задача</button>
      </header>

      {tasks.length > 0 && (
        <div className="filters" role="search">
          <label className="search">
            <MagnifyingGlass size={18} aria-hidden />
            <input type="search" placeholder="Найти задачу" aria-label="Найти задачу" value={query} onChange={(e) => setQuery(e.target.value)} />
          </label>
          <select aria-label="Приоритет" value={priority} onChange={(e) => setPriority(e.target.value)}>
            <option value="">Приоритет</option>
            {PRIORITIES.map((p) => <option key={p} value={p}>{PRIORITY_LABEL[p]}</option>)}
          </select>
          <select aria-label="Эпик" value={epicId} onChange={(e) => setEpicId(e.target.value)}>
            <option value="">Эпик</option>
            <option value="none">Без эпика</option>
            {epics.map((e) => <option key={e.id} value={e.id}>{e.title}</option>)}
          </select>
          {filtered && <button className="button quiet" onClick={() => { setQuery(''); setPriority(''); setEpicId('') }}>Сбросить</button>}
        </div>
      )}

      {isNarrow && (
        <div className="segments column-switch" role="group" aria-label="Колонка">
          {STATUSES.map((s) => (
            <button key={s} aria-pressed={active === s} onClick={() => setActive(s)}>{STATUS_LABEL[s]} <span>{settled[s].length}</span></button>
          ))}
        </div>
      )}

      <DndContext
        sensors={sensors} collisionDetection={closestCorners}
        accessibility={{ announcements, screenReaderInstructions: { draggable: 'Enter открывает задачу. Пробел берёт её, стрелки двигают, пробел отпускает, Escape отменяет.' } }}
        onDragStart={(e) => setDrag({ id: Number(e.active.id), columns: settled })}
        onDragOver={(e) => setDrag((d) => {
          if (!d || !e.over || columnOf(d.columns, e.active.id) === columnOf(d.columns, e.over.id)) return d
          return { ...d, columns: place(d.columns, e) }
        })}
        onDragEnd={finish} onDragCancel={() => setDrag(null)}
      >
        <div className="board">
          {STATUSES.filter((s) => !isNarrow || s === active).map((status) => (
            <Column key={status} status={status} ids={columns[status]} filtered={filtered}>
              {columns[status].map((id) => {
                const task = byId.get(id)
                return task && <Card key={id} task={task} epic={epicById.get(task.epicId ?? 0)} onOpen={() => open(String(id))} />
              })}
            </Column>
          ))}
        </div>
        <DragOverlay>{drag && byId.get(drag.id) && <CardFace task={byId.get(drag.id)!} epic={epicById.get(byId.get(drag.id)!.epicId ?? 0)} lifted />}</DragOverlay>
      </DndContext>

      {tasks.length > 0 && epics.length === 0 && (
        <p className="hint">Большое дело удобно разбить на шаги. Для этого есть <Link to="/epics">эпики</Link>.</p>
      )}
    </>
  )
}

function Column({ status, ids, filtered, children }: { status: Status; ids: number[]; filtered: boolean; children: React.ReactNode }) {
  const { setNodeRef, isOver } = useDroppable({ id: status })
  return (
    <section className="column" data-status={status} data-over={isOver || undefined} aria-label={STATUS_LABEL[status]} ref={setNodeRef}>
      <h2>{STATUS_LABEL[status]} <span>{ids.length}</span></h2>
      <SortableContext items={ids} strategy={verticalListSortingStrategy}>
        <div className="cards">
          {children}
          {ids.length === 0 && <p className="column-empty">{filtered ? 'Ничего не нашлось' : 'Здесь пока пусто'}</p>}
        </div>
      </SortableContext>
      <QuickAdd status={status} />
    </section>
  )
}

function Card({ task, epic, onOpen }: { task: Task; epic?: Epic; onOpen: () => void }) {
  const { attributes, listeners, setNodeRef, transform, transition, isDragging } = useSortable({ id: task.id })
  return (
    <div
      ref={setNodeRef} {...attributes} {...listeners} className="card-slot" aria-roledescription="карточка"
      style={{ transform: CSS.Translate.toString(transform), transition, opacity: isDragging ? 0.35 : undefined }}
      onClick={onOpen}
      onKeyDown={(e) => {
        if (e.key === 'Enter' && !isDragging) { e.preventDefault(); onOpen() } else listeners?.onKeyDown?.(e)
      }}
    >
      <CardFace task={task} epic={epic} />
    </div>
  )
}

export function CardFace({ task, epic, lifted }: {
  task: Pick<Task, 'title' | 'dueDate' | 'status' | 'priority' | 'description'>; epic?: Pick<Epic, 'title' | 'color'>; lifted?: boolean
}) {
  return (
    <div className="card" data-lifted={lifted || undefined} data-done={task.status === 'DONE' || undefined}>
      <span className="card-head">
        <span className="card-title">{task.title}</span>
        {task.description && <TextAlignLeft size={16} aria-label="Есть описание" />}
      </span>
      <TaskMeta task={task} epic={epic} />
    </div>
  )
}
