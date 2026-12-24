import { X } from '@phosphor-icons/react'
import { useEffect, useRef, type ReactNode } from 'react'

export function Dialog({ title, onClose, children }: { title: string; onClose: () => void; children: ReactNode }) {
  const ref = useRef<HTMLDialogElement>(null)
  const pressedBackdrop = useRef(false)
  useEffect(() => {
    const dialog = ref.current!
    const opener = document.activeElement as HTMLElement | null
    if (!dialog.open) dialog.showModal()
    const first = dialog.querySelector<HTMLElement>('input[data-autofocus=true]') ?? dialog.querySelector<HTMLElement>('h2')
    first?.focus()
    return () => {
      dialog.close()
      opener?.focus?.()
    }
  }, [])
  return (
    <dialog
      ref={ref}
      aria-label={title}
      onCancel={(e) => { e.preventDefault(); onClose() }}
      onMouseDown={(e) => { pressedBackdrop.current = e.target === ref.current }}
      onClick={(e) => { if (e.target === ref.current && pressedBackdrop.current) onClose() }}
    >
      <div className="dialog-body">
        <header className="dialog-head">
          <h2 tabIndex={-1}>{title}</h2>
          <button type="button" className="icon-button" onClick={onClose} aria-label="Закрыть"><X size={20} /></button>
        </header>
        {children}
      </div>
    </dialog>
  )
}

/** Кнопка удаления со вторым нажатием для подтверждения. */
export function DeleteButton({ label, question, onDelete, busy, armed, setArmed }: {
  label: string; question: string; onDelete: () => void; busy: boolean; armed: boolean; setArmed: (v: boolean) => void
}) {
  if (!armed) return <button type="button" className="button quiet" onClick={() => setArmed(true)}>{label}</button>
  return (
    <div className="confirm">
      <span>{question}</span>
      <button type="button" className="button danger" onClick={onDelete} disabled={busy} autoFocus>Удалить</button>
      <button type="button" className="button quiet" onClick={() => setArmed(false)}>Оставить</button>
    </div>
  )
}
