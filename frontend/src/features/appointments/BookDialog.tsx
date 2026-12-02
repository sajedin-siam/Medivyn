import { useQuery } from '@tanstack/react-query'
import { Video, Building } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { api } from '../../api/client'
import type { Appointment, AppointmentType, Doctor } from '../../api/types'
import { Button } from '../../components/ui/button'
import { Dialog } from '../../components/ui/dialog'
import { Field, Input, Textarea } from '../../components/ui/form'
import { useAction } from '../../hooks/useAction'
import { cn, formatTaka, formatTime, localDate } from '../../lib/format'

const today = () => localDate()

export function BookDialog({ doctor, onClose }: { doctor: Doctor | null; onClose: () => void }) {
  const { t } = useTranslation()
  const [date, setDate] = useState(today())
  const [slot, setSlot] = useState<string | null>(null)
  const [type, setType] = useState<AppointmentType>('IN_PERSON')
  const [reason, setReason] = useState('')

  const slots = useQuery({
    queryKey: ['slots', doctor?.id, date],
    queryFn: () => api.get<string[]>(`/doctors/${doctor!.id}/slots?date=${date}`),
    enabled: !!doctor,
  })
  const book = useAction(
    () => api.post<Appointment>('/appointments', { doctorId: doctor!.id, dateTime: slot, type, reason }),
    {
      success: 'Appointment booked',
      invalidate: [['appointments'], ['slots']],
      onSuccess: () => { setSlot(null); setReason(''); onClose() },
    },
  )

  return (
    <Dialog open={!!doctor} onClose={onClose} title={doctor ? t('Book with {{name}}', { name: doctor.name }) : ''}>
      {doctor && (
        <form className="space-y-5" onSubmit={(e) => { e.preventDefault(); book.mutate(undefined) }}>
          <p className="text-sm text-neutral-600">{t(doctor.specialty)} · {doctor.hospital} · {t('Fee')} {formatTaka(doctor.fee)}</p>

          <fieldset>
            <legend className="mb-2 text-sm font-medium text-neutral-700">{t('Visit type')}</legend>
            <div className="grid grid-cols-2 gap-2">
              {([['IN_PERSON', 'In person', Building], ['ONLINE', 'Online session', Video]] as const).map(([v, label, Icon]) => (
                <label key={v} className={cn('flex min-h-11 cursor-pointer items-center gap-2 rounded-lg border px-3 py-2.5 text-sm font-medium has-[:focus-visible]:outline-2 has-[:focus-visible]:outline-offset-2 has-[:focus-visible]:outline-brand-600', type === v ? 'border-brand-600 bg-brand-50 text-brand-800' : 'border-neutral-200 text-neutral-600')}>
                  <input type="radio" name="type" className="sr-only" checked={type === v} onChange={() => setType(v)} />
                  <Icon className="size-4" aria-hidden /> {t(label)}
                </label>
              ))}
            </div>
          </fieldset>

          <Field label="Date" required>
            <Input type="date" min={today()} value={date} onChange={(e) => { setDate(e.target.value); setSlot(null) }} />
          </Field>

          <fieldset>
            <legend className="mb-2 text-sm font-medium text-neutral-700">{t('Available times')}</legend>
            {slots.isPending ? <p className="text-sm text-neutral-500">{t('Loading times…')}</p> : slots.data?.length ? (
              <div className="grid grid-cols-4 gap-2">
                {slots.data.map((s) => (
                  <button type="button" key={s} onClick={() => setSlot(s)} aria-pressed={slot === s}
                    className={cn('rounded-lg border px-2 py-2 text-sm', slot === s ? 'border-brand-700 bg-brand-700 text-white' : 'border-neutral-200 hover:border-brand-600')}>
                    {formatTime(s)}
                  </button>
                ))}
              </div>
            ) : <p className="text-sm text-neutral-500">{t('No free times on this day. Try another date.')}</p>}
          </fieldset>

          <Field label="Reason for visit" required>
            <Textarea value={reason} onChange={(e) => setReason(e.target.value)} placeholder={t('Briefly describe your symptoms')} required />
          </Field>

          <div className="flex justify-end gap-2">
            <Button type="button" variant="secondary" onClick={onClose}>Cancel</Button>
            <Button type="submit" disabled={!slot || !reason.trim()} loading={book.isPending}>Confirm booking</Button>
          </div>
        </form>
      )}
    </Dialog>
  )
}
