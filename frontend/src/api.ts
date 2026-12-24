import { QueryClient, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { moveTask } from './logic'
import { toast } from './components/Toast'
import type { Account, Epic, EpicInput, HistoryItem, Status, Task, TaskInput } from './types'

export class ApiError extends Error {
  constructor(public status: number, message: string) {
    super(message)
  }
}

function csrfToken(): string {
  return document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/)?.[1] ?? ''
}

export async function api<T = void>(method: string, url: string, body?: unknown): Promise<T> {
  let response: Response
  try {
    response = await fetch(url, {
      method,
      headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': decodeURIComponent(csrfToken()) },
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, 'Нет связи с сервером')
  }
  const text = await response.text()
  if (!response.ok) {
    if (response.status === 401 && !url.startsWith('/api/auth/')) queryClient.setQueryData(['me'], null)
    let detail = 'Что-то пошло не так. Попробуйте ещё раз'
    try {
      detail = JSON.parse(text).detail ?? detail
    } catch { /* ответ без JSON */ }
    throw new ApiError(response.status, detail)
  }
  return (text ? JSON.parse(text) : undefined) as T
}

export const queryClient = new QueryClient({
  defaultOptions: {
    queries: { staleTime: 15_000, retry: (n, e) => n < 2 && !(e instanceof ApiError && e.status >= 400 && e.status < 500) },
    mutations: { onError: (e) => toast(e.message) },
  },
})

export const useMe = () =>
  useQuery({
    queryKey: ['me'],
    staleTime: Infinity,
    queryFn: () => api<Account>('GET', '/api/auth/me').catch((e) => {
      if (e instanceof ApiError && e.status === 401) return null
      throw e
    }),
  })
export const useTasks = () => useQuery({ queryKey: ['tasks'], queryFn: () => api<Task[]>('GET', '/api/tasks') })
export const useEpics = () => useQuery({ queryKey: ['epics'], queryFn: () => api<Epic[]>('GET', '/api/epics') })
export const useHistory = () => useQuery({ queryKey: ['history'], queryFn: () => api<HistoryItem[]>('GET', '/api/history') })

function useRefresh() {
  const client = useQueryClient()
  return () => Promise.all(['tasks', 'epics', 'history'].map((key) => client.invalidateQueries({ queryKey: [key] })))
}

export function useSaveTask() {
  const refresh = useRefresh()
  return useMutation({
    mutationFn: ({ id, input }: { id?: number; input: Partial<TaskInput> & { title: string } }) =>
      id ? api<Task>('PUT', `/api/tasks/${id}`, input) : api<Task>('POST', '/api/tasks', input),
    onSuccess: refresh,
  })
}

export function useMoveTask() {
  const client = useQueryClient()
  const refresh = useRefresh()
  return useMutation({
    mutationKey: ['move'],
    scope: { id: 'move' }, // перестановки уходят на сервер строго по очереди
    mutationFn: ({ id, status, beforeId }: { id: number; status: Status; beforeId: number | null }) =>
      api<Task>('POST', `/api/tasks/${id}/move`, { status, beforeId }),
    onMutate: async ({ id, status, beforeId }) => {
      await client.cancelQueries({ queryKey: ['tasks'] })
      client.setQueryData<Task[]>(['tasks'], (old) => old && moveTask(old, id, status, beforeId))
    },
    onSettled: () => {
      if (client.isMutating({ mutationKey: ['move'] }) === 1) return refresh()
    },
  })
}

export function useSaveEpic() {
  const refresh = useRefresh()
  return useMutation({
    mutationFn: ({ id, input }: { id?: number; input: EpicInput }) =>
      id ? api<Epic>('PUT', `/api/epics/${id}`, input) : api<Epic>('POST', '/api/epics', input),
    onSuccess: refresh,
  })
}

export function useDelete(kind: 'tasks' | 'epics') {
  const refresh = useRefresh()
  return useMutation({
    mutationFn: (id: number) => api('DELETE', `/api/${kind}/${id}`),
    // не ждём обновления списков: иначе экран удалённой записи исчезнет раньше, чем сработает переход с него
    onSuccess: () => { void refresh() },
  })
}

export function recordView(kind: 'TASK' | 'EPIC', id: number) {
  api('POST', '/api/history', { kind, id })
    .then(() => queryClient.invalidateQueries({ queryKey: ['history'] }))
    .catch(() => { /* история не должна мешать работе */ })
}
