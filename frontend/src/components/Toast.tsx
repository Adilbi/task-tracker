import { useEffect, useRef, useState } from 'react'

let show: (message: string) => void = () => {}
export const toast = (message: string) => show(message)

/** popover поднимает сообщение поверх открытого диалога. */
export function Toaster() {
  const ref = useRef<HTMLDivElement>(null)
  const [message, setMessage] = useState<{ text: string } | null>(null)
  useEffect(() => {
    show = (text) => setMessage({ text })
  }, [])
  useEffect(() => {
    if (!message) return
    const element = ref.current!
    element.showPopover()
    const timer = setTimeout(() => setMessage(null), 5000)
    return () => {
      clearTimeout(timer)
      element.hidePopover()
    }
  }, [message])
  return <div ref={ref} popover="manual" className="toast" role="status">{message?.text}</div>
}
