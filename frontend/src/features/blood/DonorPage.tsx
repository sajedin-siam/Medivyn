import { useQuery } from '@tanstack/react-query'
import { Droplet, Lock, MapPin, Siren } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { api } from '../../api/client'
import type { DonorAlert, DonorProfile } from '../../api/types'
import { EmptyState, PageHeader, QueryState, StatusBadge } from '../../components/common'
import { Badge } from '../../components/ui/badge'
import { Button } from '../../components/ui/button'
import { Card, CardBody, CardHeader } from '../../components/ui/card'
import { toast } from 'sonner'
import { useAction } from '../../hooks/useAction'
import { formatDate, formatDateTime } from '../../lib/format'

function ProfileCard({ p }: { p: DonorProfile }) {
  const { t } = useTranslation()
  const toggle = useAction((active: boolean) => api.patch<DonorProfile>('/donor/profile', { active }), {
    success: (r) => (r.active ? 'You are now available to donate' : 'You will not receive requests'),
    invalidate: [['donor-profile']],
  })
  const locate = useAction((pos: GeolocationPosition) => api.put<DonorProfile>('/donor/location', { latitude: pos.coords.latitude, longitude: pos.coords.longitude }), {
    success: 'Location saved. You will get requests from hospitals near it.',
    invalidate: [['donor-profile']],
  })
  const shareLocation = () => navigator.geolocation?.getCurrentPosition(
    (pos) => locate.mutate(pos),
    () => toast.error(t('Could not get your location. Allow location access and try again.')),
  )
  const recovering = !!p.eligibleFrom && new Date(p.eligibleFrom) > new Date()
  return (
    <Card>
      <CardBody className="flex flex-wrap items-center gap-6">
        <div className="grid size-16 place-items-center rounded-2xl bg-red-50 text-2xl font-bold text-red-700" aria-label={t('Your blood group {{group}}', { group: p.bloodGroup })}>{p.bloodGroup}</div>
        <div className="flex-1">
          <p className="flex items-center gap-2 font-semibold">
            {t('Status:')} <Badge tone={p.active ? 'success' : 'neutral'}>{p.active ? 'Active' : 'Inactive'}</Badge>
          </p>
          <p className="mt-1 text-sm text-neutral-500">{t('Last donation:')} {p.lastDonation ? formatDate(p.lastDonation) : t('none recorded')}</p>
          <p className="mt-1 flex flex-wrap items-center gap-2 text-sm text-neutral-500">
            <MapPin className="size-4" aria-hidden />
            {t(p.locationShared ? 'Location shared for matching' : 'No location shared: you may get requests from far away')}
            <Button size="sm" variant="ghost" loading={locate.isPending} onClick={shareLocation}>{p.locationShared ? 'Update my location' : 'Use my current location'}</Button>
          </p>
          {recovering && <p className="mt-1 text-sm text-amber-700">{t('Recovery period until {{date}}. You can set yourself active after that.', { date: formatDate(p.eligibleFrom!) })}</p>}
        </div>
        <label className="flex items-center gap-3">
          <span className="text-sm font-medium">{t('Available to donate')}</span>
          <input type="checkbox" role="switch" className="peer sr-only" checked={p.active} disabled={toggle.isPending || (recovering && !p.active)}
            onChange={(e) => toggle.mutate(e.target.checked)} />
          <span aria-hidden className="relative h-7 w-12 rounded-full bg-neutral-300 transition-colors peer-checked:bg-brand-600 peer-disabled:opacity-50 peer-focus-visible:outline-2 peer-focus-visible:outline-offset-2 peer-focus-visible:outline-brand-600 after:absolute after:left-1 after:top-1 after:size-5 after:rounded-full after:bg-white after:transition-transform peer-checked:after:translate-x-5" />
        </label>
      </CardBody>
    </Card>
  )
}

export function DonorPage() {
  const { t } = useTranslation()
  const profile = useQuery({ queryKey: ['donor-profile'], queryFn: () => api.get<DonorProfile>('/donor/profile') })
  const alerts = useQuery({ queryKey: ['donor-alerts'], queryFn: () => api.get<DonorAlert[]>('/donor/alerts'), refetchInterval: 20_000 })
  const respond = useAction(
    ({ id, response }: { id: string; response: 'ACCEPTED' | 'DECLINED' }) => api.post(`/donor/alerts/${id}/respond`, { response }),
    { success: (r) => ((r as DonorAlert).response === 'ACCEPTED' ? 'Thank you! The hospital has been told you are coming.' : 'Request declined'), invalidate: [['donor-alerts']] },
  )

  return (
    <>
      <PageHeader title="Blood donation" description="Requests from hospitals near you that match your blood group." />
      <div className="space-y-6">
        <QueryState query={profile}>{(p) => <ProfileCard p={p} />}</QueryState>
        <p className="flex items-center gap-2 text-sm text-neutral-500"><Lock className="size-4" aria-hidden /> {t('Your location is used only for matching. It is never shown to patients, hospitals or other donors.')}</p>
        <Card>
          <CardHeader title="Requests" />
          <QueryState query={alerts}>
            {(list) => list.length ? (
              <ul className="divide-y divide-neutral-100">
                {list.map((a) => (
                  <li key={a.id} className="flex flex-wrap items-center gap-4 px-5 py-4">
                    <div className="grid size-12 place-items-center rounded-xl bg-red-50 font-bold text-red-700">{a.bloodGroup}</div>
                    <div className="min-w-0 flex-1">
                      <p className="flex flex-wrap items-center gap-2 font-medium">{t('{{count}} units at {{hospital}}', { count: a.units, hospital: a.hospital })} {a.urgent && <Badge tone="danger" icon={Siren}>Urgent</Badge>}</p>
                      <p className="flex items-center gap-1 text-sm text-neutral-500"><MapPin className="size-3.5" aria-hidden /> {a.area} · {formatDateTime(a.createdAt)}</p>
                    </div>
                    {a.response === 'PENDING' ? (
                      <div className="flex gap-2">
                        <Button size="sm" disabled={respond.isPending} onClick={() => respond.mutate({ id: a.id, response: 'ACCEPTED' })}>I can donate</Button>
                        <Button size="sm" variant="secondary" disabled={respond.isPending} onClick={() => respond.mutate({ id: a.id, response: 'DECLINED' })}>Not now</Button>
                      </div>
                    ) : <StatusBadge status={a.response} />}
                  </li>
                ))}
              </ul>
            ) : <EmptyState icon={Droplet} title="No requests right now" description="We will notify you when someone nearby needs your blood group." />}
          </QueryState>
        </Card>
      </div>
    </>
  )
}
