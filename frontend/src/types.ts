export type Status = 'NEW' | 'IN_PROGRESS' | 'DONE'
export type Priority = 'LOW' | 'MEDIUM' | 'HIGH'
export type EpicColor = 'CLAY' | 'HONEY' | 'MOSS' | 'LAKE' | 'PLUM' | 'STONE'

export interface Account { id: number; name: string; email: string }

export interface TaskInput {
  title: string
  description: string
  status: Status
  priority: Priority
  dueDate: string | null
  epicId: number | null
}
export interface Task extends TaskInput { id: number; position: number; createdAt: string; updatedAt: string }

export interface EpicInput { title: string; description: string; color: EpicColor }
export interface Epic extends EpicInput { id: number; status: Status; total: number; done: number; createdAt: string }

export interface HistoryItem { kind: 'TASK' | 'EPIC'; id: number; title: string; status: Status | null; viewedAt: string }

export const STATUSES: Status[] = ['NEW', 'IN_PROGRESS', 'DONE']
export const STATUS_LABEL: Record<Status, string> = { NEW: 'Новые', IN_PROGRESS: 'В работе', DONE: 'Готово' }
export const STATUS_ONE: Record<Status, string> = { NEW: 'Новая', IN_PROGRESS: 'В работе', DONE: 'Готово' }
export const EPIC_STATUS: Record<Status, string> = { NEW: 'Не начат', IN_PROGRESS: 'В работе', DONE: 'Завершён' }
export const PRIORITIES: Priority[] = ['LOW', 'MEDIUM', 'HIGH']
export const PRIORITY_LABEL: Record<Priority, string> = { LOW: 'Низкий', MEDIUM: 'Обычный', HIGH: 'Высокий' }
export const COLORS: EpicColor[] = ['CLAY', 'HONEY', 'MOSS', 'LAKE', 'PLUM', 'STONE']
export const COLOR_LABEL: Record<EpicColor, string> = {
  CLAY: 'Глина', HONEY: 'Мёд', MOSS: 'Мох', LAKE: 'Озеро', PLUM: 'Слива', STONE: 'Камень',
}
