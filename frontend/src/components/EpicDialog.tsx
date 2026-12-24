import { useState } from 'react'
import { useSaveEpic } from '../api'
import { COLORS, COLOR_LABEL, type Epic, type EpicInput } from '../types'
import { Dialog } from './Dialog'

export function EpicDialog({ epic, onClose, onSaved }: { epic?: Epic; onClose: () => void; onSaved?: (epic: Epic) => void }) {
  const save = useSaveEpic()
  const [initial] = useState<EpicInput>({ title: epic?.title ?? '', description: epic?.description ?? '', color: epic?.color ?? 'CLAY' })
  const [form, setForm] = useState(initial)
  const dirty = JSON.stringify(form) !== JSON.stringify(initial)
  return (
    <Dialog title={epic ? 'Изменить эпик' : 'Новый эпик'} onClose={() => { if (!dirty || window.confirm('Закрыть без сохранения?')) onClose() }}>
      <form className="form" onSubmit={(e) => {
        e.preventDefault()
        save.mutate({ id: epic?.id, input: form }, { onSuccess: (saved) => { onClose(); onSaved?.(saved) } })
      }}>
        <label className="field">
          <span>Название</span>
          <input className="input title-input" data-autofocus={!epic} required maxLength={200} value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} />
        </label>
        <label className="field">
          <span>Описание</span>
          <textarea className="input" rows={4} maxLength={5000} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
        </label>
        <fieldset className="field">
          <legend>Цвет</legend>
          <div className="swatches">
            {COLORS.map((color) => (
              <label key={color} data-color={color} title={COLOR_LABEL[color]}>
                <input type="radio" name="color" aria-label={COLOR_LABEL[color]} checked={form.color === color} onChange={() => setForm({ ...form, color })} />
              </label>
            ))}
          </div>
        </fieldset>
        <footer className="dialog-foot">
          <button className="button primary" disabled={save.isPending || !form.title.trim()}>{epic ? 'Сохранить' : 'Создать'}</button>
        </footer>
      </form>
    </Dialog>
  )
}
