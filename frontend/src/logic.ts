import type { Status, Task } from './types'

/** Дата по часам пользователя в виде ГГГГ-ММ-ДД. */
export function isoDay(date: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

function dayNumber(iso: string): number {
  const [y, m, d] = iso.split('-').map(Number)
  return Date.UTC(y, m - 1, d) / 86_400_000
}

export function dueLabel(due: string, today: string): string {
  const diff = dayNumber(due) - dayNumber(today)
  if (diff === 0) return 'Сегодня'
  if (diff === 1) return 'Завтра'
  if (diff === -1) return 'Вчера'
  const sameYear = due.slice(0, 4) === today.slice(0, 4)
  return new Intl.DateTimeFormat('ru', {
    day: 'numeric', month: 'short', timeZone: 'UTC', ...(sameYear ? {} : { year: 'numeric' }),
  }).format(new Date(`${due}T00:00:00Z`))
}

export function isOverdue(task: Pick<Task, 'dueDate' | 'status'>, today: string): boolean {
  return task.dueDate !== null && task.status !== 'DONE' && task.dueDate < today
}

export function plural(n: number, one: string, few: string, many: string): string {
  const d = n % 10
  const h = n % 100
  if (d === 1 && h !== 11) return `${n} ${one}`
  if (d >= 2 && d <= 4 && (h < 12 || h > 14)) return `${n} ${few}`
  return `${n} ${many}`
}

/** Повторяет серверную перестановку, чтобы доска обновлялась сразу. */
export function moveTask(tasks: Task[], id: number, status: Status, beforeId: number | null): Task[] {
  const task = tasks.find((t) => t.id === id)
  if (!task) return tasks
  const column = tasks.filter((t) => t.status === status && t.id !== id).sort(byPosition)
  const at = column.findIndex((t) => t.id === beforeId)
  column.splice(at === -1 ? column.length : at, 0, { ...task, status })
  const moved = new Map(column.map((t, position) => [t.id, { ...t, position }]))
  return tasks.map((t) => moved.get(t.id) ?? t)
}

export function byPosition(a: Task, b: Task): number {
  return a.position - b.position || a.id - b.id
}

export function daySummary(tasks: Task[], today: string): string {
  const open = tasks.filter((t) => t.status !== 'DONE')
  const dueToday = open.filter((t) => t.dueDate === today).length
  const overdue = open.filter((t) => isOverdue(t, today)).length
  if (tasks.length === 0) return 'Пока пусто. Запишите первое дело.'
  if (open.length === 0) return 'Всё сделано.'
  const parts = []
  if (dueToday) parts.push(`на сегодня ${plural(dueToday, 'задача', 'задачи', 'задач')}`)
  if (overdue) parts.push(`просрочено: ${overdue}`)
  if (!parts.length) return `Открыто: ${open.length}. Срочного нет.`
  const text = parts.join(', ')
  return text[0].toUpperCase() + text.slice(1) + '.'
}
