import { useEffect, useState, type FormEvent } from 'react'
import { useSearchParams } from 'react-router'
import { recordView, useDelete, useEpics, useSaveTask, useTasks } from '../api'
import { PRIORITIES, PRIORITY_LABEL, STATUSES, STATUS_ONE, type Task, type TaskInput } from '../types'
import { Choice } from './Choice'
import { DeleteButton, Dialog } from './Dialog'

/** Карточка открывается адресом ?task=12 или ?task=new, поэтому работает кнопка «Назад». */
export function TaskDialogRoute() {
  const [params, setParams] = useSearchParams()
  const { data: tasks } = useTasks()
  const key = params.get('task')
  if (!key || !tasks) return null
  const close = () => setParams((p) => { p.delete('task'); p.delete('epic'); return p })
  const task = tasks.find((t) => String(t.id) === key)
  if (key !== 'new' && !task) {
    return <Dialog title="Задача не найдена" onClose={close}><p>Возможно, её уже удалили.</p></Dialog>
  }
  return <TaskDialog key={key} task={task} epicId={Number(params.get('epic')) || null} onClose={close} />
}

function TaskDialog({ task, epicId, onClose }: { task?: Task; epicId: number | null; onClose: () => void }) {
  const { data: epics = [] } = useEpics()
  const save = useSaveTask()
  const remove = useDelete('tasks')
  const [armed, setArmed] = useState(false)
  const [initial] = useState<TaskInput>(() => ({
    title: task?.title ?? '', description: task?.description ?? '', status: task?.status ?? 'NEW',
    priority: task?.priority ?? 'MEDIUM', dueDate: task?.dueDate ?? null, epicId: task ? task.epicId : epicId,
  }))
  const [form, setForm] = useState(initial)
  const set = (patch: Partial<TaskInput>) => setForm((f) => ({ ...f, ...patch }))
  const dirty = JSON.stringify(form) !== JSON.stringify(initial)

  const id = task?.id
  useEffect(() => { if (id) recordView('TASK', id) }, [id])

  const close = () => { if (!dirty || window.confirm('Закрыть без сохранения?')) onClose() }
  const submit = (e: FormEvent) => {
    e.preventDefault()
    save.mutate({ id, input: form }, { onSuccess: onClose })
  }

  return (
    <Dialog title={task ? 'Задача' : 'Новая задача'} onClose={close}>
      <form onSubmit={submit} className="form">
        <label className="field">
          <span>Название</span>
          <input className="input title-input" required maxLength={200} data-autofocus={!task} value={form.title} onChange={(e) => set({ title: e.target.value })} />
        </label>
        <label className="field">
          <span>Описание</span>
          <textarea className="input" rows={5} maxLength={5000} value={form.description} onChange={(e) => set({ description: e.target.value })} />
        </label>
        <Choice legend="Статус" name="status" options={STATUSES} labels={STATUS_ONE} value={form.status} onChange={(status) => set({ status })} />
        <Choice legend="Приоритет" name="priority" options={PRIORITIES} labels={PRIORITY_LABEL} value={form.priority} onChange={(priority) => set({ priority })} />
        <div className="field-row">
          <label className="field">
            <span>Срок</span>
            <input className="input" type="date" max="9999-12-31" value={form.dueDate ?? ''} onChange={(e) => set({ dueDate: e.target.value || null })} />
          </label>
          <label className="field">
            <span>Эпик</span>
            <select className="input" value={form.epicId ?? ''} onChange={(e) => set({ epicId: Number(e.target.value) || null })}>
              <option value="">Без эпика</option>
              {epics.map((epic) => <option key={epic.id} value={epic.id}>{epic.title}</option>)}
            </select>
          </label>
        </div>
        <footer className="dialog-foot">
          {id && (
            <DeleteButton label="Удалить" question="Удалить задачу?" armed={armed} setArmed={setArmed} busy={remove.isPending}
              onDelete={() => remove.mutate(id, { onSuccess: onClose })} />
          )}
          {!armed && <button className="button primary" disabled={save.isPending || !form.title.trim()}>{task ? 'Сохранить' : 'Создать'}</button>}
        </footer>
      </form>
    </Dialog>
  )
}
