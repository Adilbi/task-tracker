import { CalendarBlank, Flag } from '@phosphor-icons/react'
import { dueLabel, isOverdue, isoDay } from '../logic'
import type { Epic, Task } from '../types'

export function EpicTag({ epic }: { epic: Pick<Epic, 'title' | 'color'> }) {
  return <span className="epic-tag" data-color={epic.color}>{epic.title}</span>
}

export function TaskMeta({ task, epic }: {
  task: Pick<Task, 'dueDate' | 'status' | 'priority'>; epic?: Pick<Epic, 'title' | 'color'>
}) {
  const today = isoDay(new Date())
  const overdue = isOverdue(task, today)
  if (!epic && !task.dueDate && task.priority === 'MEDIUM') return null
  return (
    <span className="meta">
      {epic && <EpicTag epic={epic} />}
      {task.priority === 'HIGH' && <span className="flag"><Flag size={15} weight="fill" />Важно</span>}
      {task.priority === 'LOW' && <span>Не к спеху</span>}
      {task.dueDate && (
        <span className={overdue ? 'overdue' : undefined}>
          <CalendarBlank size={15} />{dueLabel(task.dueDate, today)}{overdue && <span className="sr-only">, просрочено</span>}
        </span>
      )}
    </span>
  )
}
