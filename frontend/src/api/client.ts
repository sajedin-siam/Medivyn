import { ApiError } from './errors'

export const API_MODE: 'mock' | 'live' = import.meta.env.VITE_API_MODE === 'live' ? 'live' : 'mock'

export { ApiError }

let tokenProvider: () => string | null = () => null
let onUnauthorized: () => void = () => {}

/** Called once by AuthProvider so every request carries the current token. */
export function configureClient(opts: { token: () => string | null; unauthorized: () => void }) {
  tokenProvider = opts.token
  onUnauthorized = opts.unauthorized
}

async function liveResponse(method: string, path: string, body?: unknown) {
  const token = tokenProvider()
  const isForm = body instanceof FormData
  const res = await fetch(`/api${path}`, {
    method,
    headers: {
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...(body && !isForm ? { 'Content-Type': 'application/json' } : {}),
    },
    body: body === undefined ? undefined : isForm ? body : JSON.stringify(body),
  })
  if (res.status === 401) onUnauthorized()
  if (!res.ok) {
    const msg = await res.json().then((j) => j.message as string, () => res.statusText)
    throw new ApiError(res.status, msg || 'Request failed')
  }
  return res
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  if (API_MODE === 'mock') {
    // loaded lazily so live builds don't ship the demo data
    const { mockFetch } = await import('../mock/server')
    return mockFetch<T>(method, path, body)
  }

  const res = await liveResponse(method, path, body)
  // Spring's void handlers answer 200 with an empty body, not 204
  const text = await res.text()
  return (text ? JSON.parse(text) : undefined) as T
}

export const api = {
  async download(path: string, name: string) {
    const response = await liveResponse('GET', path)
    const url = URL.createObjectURL(await response.blob())
    const link = document.createElement('a')
    link.href = url
    link.download = name
    link.click()
    window.setTimeout(() => URL.revokeObjectURL(url), 1000)
  },
  get: <T>(path: string) => request<T>('GET', path),
  post: <T>(path: string, body?: unknown) => request<T>('POST', path, body),
  put: <T>(path: string, body?: unknown) => request<T>('PUT', path, body),
  patch: <T>(path: string, body?: unknown) => request<T>('PATCH', path, body),
  del: <T>(path: string) => request<T>('DELETE', path),
}
