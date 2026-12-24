import { Plus } from '@phosphor-icons/react'
import { useState } from 'react'
import { useSaveTask } from '../api'
import type { Status } from '../types'

export function QuickAdd({ status, epicId = null }: { status: Status; epicId?: number | null }) {
  const [title, setTitle] = useState('')
  const save = useSaveTask()
  return (
    <form
      className="quick-add"
      onSubmit={(e) => {
        e.preventDefault()
        if (!title.trim() || save.isPending) return
        save.mutate({ input: { title, status, epicId } }, { onSuccess: () => setTitle('') })
      }}
    >
      <Plus size={18} aria-hidden />
      <input value={title} maxLength={200} onChange={(e) => setTitle(e.target.value)} placeholder="Добавить задачу" aria-label="Название новой задачи" />
      {title.trim() && <button className="button small" disabled={save.isPending}>Добавить</button>}
    </form>
  )
}
