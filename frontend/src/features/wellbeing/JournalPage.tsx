import { useQuery } from '@tanstack/react-query'
import { BookHeart, Lock, Share2, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { api } from '../../api/client'
import type { Doctor, JournalEntry } from '../../api/types'
import { EmptyState, MoodIcon, PageHeader, QueryState } from '../../components/common'
import { Badge } from '../../components/ui/badge'
import { Button } from '../../components/ui/button'
import { Card, CardBody, CardHeader } from '../../components/ui/card'
import { Dialog } from '../../components/ui/dialog'
import { Textarea } from '../../components/ui/form'
import { useAction } from '../../hooks/useAction'
import { useConfirm } from '../../hooks/useConfirm'
import { cn, formatDate } from '../../lib/format'
import { moodLabel } from '../../lib/mood'

function NewEntry() {
  const { t } = useTranslation()
  const [mood, setMood] = useState<JournalEntry['mood'] | null>(null)
  const [text, setText] = useState('')
  const save = useAction(() => api.post('/journal', { mood, text }), { success: 'Entry saved privately', invalidate: [['journal']], onSuccess: () => { setMood(null); setText('') } })
  return (
    <Card>
      <CardHeader title="How are you feeling today?" description="Entries are private unless you choose to share them." />
      <CardBody>
        <form className="space-y-4" onSubmit={(e) => { e.preventDefault(); save.mutate(undefined) }}>
          <fieldset>
            <legend className="sr-only">{t('Mood from 1 (very low) to 5 (very good)')}</legend>
            <div className="grid grid-cols-5 gap-2">
              {([1, 2, 3, 4, 5] as const).map((m) => (
                <label key={m} className={cn('flex cursor-pointer flex-col items-center gap-1.5 rounded-lg border px-1 py-3 text-center text-sm font-medium transition-colors has-[:focus-visible]:outline-2 has-[:focus-visible]:outline-offset-2 has-[:focus-visible]:outline-brand-600', mood === m ? 'border-accent-600 bg-accent-50 text-accent-800' : 'border-neutral-200 text-neutral-700 hover:border-accent-600')}>
                  <input type="radio" name="mood" className="sr-only" checked={mood === m} onChange={() => setMood(m)} />
                  <MoodIcon mood={m} className="size-7" />
                  {moodLabel(m)}
                </label>
              ))}
            </div>
          </fieldset>
          <Textarea aria-label={t('Journal entry')} value={text} onChange={(e) => setText(e.target.value)} placeholder={t('Write about your day, your thoughts or anything on your mind…')} />
          <div className="flex justify-end"><Button type="submit" disabled={!mood || !text.trim()} loading={save.isPending}>Save entry</Button></div>
        </form>
      </CardBody>
    </Card>
  )
}

function ShareDialog({ entry, onClose }: { entry: JournalEntry | null; onClose: () => void }) {
  const { t } = useTranslation()
  const doctors = useQuery({ queryKey: ['my-doctors'], queryFn: () => api.get<Doctor[]>('/my-doctors'), enabled: !!entry })
  const update = useAction((sharedWith: string[]) => api.put(`/journal/${entry!.id}`, { sharedWith }), { invalidate: [['journal']] })
  const [shared, setShared] = useState<string[]>(entry?.sharedWith ?? [])
  return (
    <Dialog open={!!entry} onClose={onClose} title="Share with a doctor">
      <p className="mb-4 text-sm text-neutral-600">{t('Only the doctors you tick can read this entry. You can stop sharing at any time.')}</p>
      <div className="space-y-2">
        {doctors.data?.length ? doctors.data.map((d) => (
          <label key={d.id} className="flex items-center gap-3 rounded-lg border border-neutral-200 p-3">
            <input type="checkbox" className="size-4 accent-brand-700" checked={shared.includes(d.id)}
              onChange={(e) => setShared((s) => (e.target.checked ? [...s, d.id] : s.filter((x) => x !== d.id)))} />
            <span><span className="block text-sm font-medium">{d.name}</span><span className="block text-xs text-neutral-500">{t(d.specialty)}</span></span>
          </label>
        )) : <p className="text-sm text-neutral-500">{t('You can share with doctors you have an appointment with.')}</p>}
      </div>
      <div className="mt-5 flex justify-end gap-2">
        <Button variant="secondary" onClick={onClose}>Cancel</Button>
        <Button loading={update.isPending} onClick={() => update.mutate(shared, { onSuccess: onClose })}>Save sharing</Button>
      </div>
    </Dialog>
  )
}

export function JournalPage() {
  const { t } = useTranslation()
  const journal = useQuery({ queryKey: ['journal'], queryFn: () => api.get<JournalEntry[]>('/journal') })
  const [sharing, setSharing] = useState<JournalEntry | null>(null)
  const [confirmDialog, ask] = useConfirm()
  const del = useAction((id: string) => api.del(`/journal/${id}`), { success: 'Entry deleted', invalidate: [['journal']] })

  return (
    <>
      <PageHeader title="My journal" description="A private space to track your mood and thoughts." />
      <div className="space-y-6">
        <NewEntry />
        <QueryState query={journal}>
          {(list) => list.length ? (
            <ul className="space-y-3">
              {list.map((e) => (
                <li key={e.id}><Card className="p-5">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="flex items-center gap-1.5 font-medium"><MoodIcon mood={e.mood} className="size-5 text-accent-600" />{moodLabel(e.mood)}</span>
                    <span className="text-sm text-neutral-500">· {formatDate(e.date)}</span>
                    <span className="ml-auto">
                      {e.sharedWith.length
                        ? <Badge tone="accent">{t('Shared with {{count}} doctors', { count: e.sharedWith.length })}</Badge>
                        : <Badge><Lock className="mr-1 size-3" aria-hidden /> Private</Badge>}
                    </span>
                  </div>
                  <p className="mt-2 whitespace-pre-line text-neutral-700">{e.text}</p>
                  <div className="mt-3 flex gap-2">
                    <Button size="sm" variant="ghost" onClick={() => setSharing(e)}><Share2 className="size-4" /> Sharing</Button>
                    <Button size="sm" variant="ghost" onClick={() => ask('Delete this journal entry?', 'Delete entry', () => del.mutate(e.id))}><Trash2 className="size-4" /> Delete</Button>
                  </div>
                </Card></li>
              ))}
            </ul>
          ) : <Card><EmptyState icon={BookHeart} title="No entries yet" description="Write your first entry above." /></Card>}
        </QueryState>
      </div>
      <ShareDialog key={sharing?.id ?? 'none'} entry={sharing} onClose={() => setSharing(null)} />
      {confirmDialog}
    </>
  )
}
