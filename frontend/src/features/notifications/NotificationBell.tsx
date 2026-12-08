import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { Bell } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { api } from '../../api/client'
import type { AppNotification } from '../../api/types'
import { useAction } from '../../hooks/useAction'
import { formatDateTime } from '../../lib/format'

export function NotificationBell() {
  const { t } = useTranslation()
  const [open, setOpen] = useState(false)
  const [page, setPage] = useState(0)
  const ref = useRef<HTMLDivElement>(null)
  // shortcut: polls every 30 s; switch to Server-Sent Events once the backend exposes a stream
  const q = useQuery({
    queryKey: ['notifications', page],
    queryFn: () => api.get<{ items: AppNotification[]; unreadCount: number; hasMore: boolean }>(`/notifications?page=${page}`),
    placeholderData: keepPreviousData,
    refetchInterval: page === 0 ? 30_000 : false,
  })
  const readAll = useAction(() => api.post('/notifications/read-all'), { invalidate: [['notifications']] })
  const unread = q.data?.unreadCount ?? 0

  useEffect(() => {
    const close = (e: MouseEvent) => {
      if (ref.current?.contains(e.target as Node)) return
      setOpen(false)
      setPage(0)
    }
    document.addEventListener('click', close)
    return () => document.removeEventListener('click', close)
  }, [])

  return (
    <div ref={ref} className="relative">
      <button
        onClick={() => { setPage(0); setOpen((o) => !o) }}
        aria-expanded={open}
        aria-label={`${t('common.notifications')}${unread ? ` (${t('{{count}} unread', { count: unread })})` : ''}`}
        className="relative rounded-lg p-2 text-neutral-600 hover:bg-neutral-100"
      >
        <Bell className="size-5" />
        {unread > 0 && <span className="absolute right-1 top-1 grid size-4 place-items-center rounded-full bg-red-600 text-[10px] font-bold text-white">{unread}</span>}
      </button>
      {open && (
        <div className="absolute right-0 z-30 mt-2 w-80 rounded-xl border border-neutral-200 bg-white shadow-lg">
          <div className="flex items-center justify-between border-b border-neutral-100 px-4 py-3">
            <p className="text-sm font-semibold">{t('common.notifications')}</p>
            {unread > 0 && <button className="text-xs font-medium text-brand-700 hover:underline" onClick={() => readAll.mutate(undefined)}>{t('common.markAllRead')}</button>}
          </div>
          <ul className="max-h-96 overflow-y-auto">
            {q.data?.items.length ? q.data.items.map((n) => (
              <li key={n.id} className={`border-b border-neutral-50 px-4 py-3 text-sm ${n.read ? 'text-neutral-500' : 'bg-brand-50/50 text-neutral-900'}`}>
                <p>{t(n.text)}</p>
                <p className="mt-1 text-xs text-neutral-500">{formatDateTime(n.createdAt)}</p>
              </li>
            )) : <li className="px-4 py-6 text-center text-sm text-neutral-500">{t(q.isError ? 'Could not load notifications.' : q.isPending ? 'Loading…' : 'common.noNotifications')}</li>}
          </ul>
          {(page > 0 || q.data?.hasMore) && <div className="flex justify-between border-t border-neutral-100 px-4 py-2 text-xs">
            <button className="text-brand-700 disabled:opacity-40" disabled={page === 0 || q.isPlaceholderData} onClick={() => setPage((p) => p - 1)}>{t('Newer')}</button>
            <button className="text-brand-700 disabled:opacity-40" disabled={!q.data?.hasMore || q.isPlaceholderData} onClick={() => setPage((p) => p + 1)}>{t('Older')}</button>
          </div>}
        </div>
      )}
    </div>
  )
}
