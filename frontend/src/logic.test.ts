import { describe, expect, it } from 'vitest'
import { byPosition, daySummary, dueLabel, isOverdue, moveTask, plural } from './logic'
import type { Status, Task } from './types'

const task = (id: number, status: Status, position: number, dueDate: string | null = null): Task => ({
  id, status, position, dueDate, title: `t${id}`, description: '', priority: 'MEDIUM', epicId: null, createdAt: '', updatedAt: '',
})
const ids = (tasks: Task[], status: Status) => tasks.filter((t) => t.status === status).sort(byPosition).map((t) => t.id)

describe('moveTask', () => {
  const tasks = [task(1, 'NEW', 0), task(2, 'NEW', 1), task(3, 'NEW', 2), task(4, 'DONE', 0)]
  it('переставляет внутри колонки', () => expect(ids(moveTask(tasks, 3, 'NEW', 1), 'NEW')).toEqual([3, 1, 2]))
  it('переносит в другую колонку перед задачей', () => {
    const next = moveTask(tasks, 2, 'DONE', 4)
    expect(ids(next, 'DONE')).toEqual([2, 4])
    expect(ids(next, 'NEW')).toEqual([1, 3])
  })
  it('без соседа ставит в конец', () => expect(ids(moveTask(tasks, 1, 'DONE', null), 'DONE')).toEqual([4, 1]))
})

describe('сроки', () => {
  it('называет близкие дни, в том числе через границу года', () => {
    expect(dueLabel('2027-01-01', '2026-12-31')).toBe('Завтра')
    expect(dueLabel('2026-12-31', '2026-12-31')).toBe('Сегодня')
    expect(dueLabel('2027-01-15', '2026-12-31')).toContain('2027')
  })
  it('готовая задача не просрочена', () => {
    expect(isOverdue(task(1, 'NEW', 0, '2026-01-01'), '2026-01-02')).toBe(true)
    expect(isOverdue(task(1, 'DONE', 0, '2026-01-01'), '2026-01-02')).toBe(false)
  })
  it('собирает сводку', () => {
    expect(daySummary([task(1, 'NEW', 0, '2026-01-02'), task(2, 'NEW', 1, '2026-01-01')], '2026-01-02'))
      .toBe('На сегодня 1 задача, просрочено: 1.')
  })
})

it('склоняет числа', () => {
  expect([1, 3, 5, 11, 21, 112].map((n) => plural(n, 'задача', 'задачи', 'задач')))
    .toEqual(['1 задача', '3 задачи', '5 задач', '11 задач', '21 задача', '112 задач'])
})
