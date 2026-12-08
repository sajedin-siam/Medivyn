import { BellRing, Users, UserCheck, Siren } from 'lucide-react'
import type { ReactNode } from 'react'
import { useTranslation } from 'react-i18next'
import type { BloodRequest } from '../../api/types'
import { StatusBadge } from '../../components/common'
import { Badge } from '../../components/ui/badge'
import { Card } from '../../components/ui/card'
import { formatDateTime } from '../../lib/format'

export function BloodRequestCard({ r, actions, showRequester }: { r: BloodRequest; actions?: ReactNode; showRequester?: boolean }) {
  const { t } = useTranslation()
  return (
    <Card className="p-5">
      <div className="flex items-start gap-4">
        <div className="grid size-14 shrink-0 place-items-center rounded-xl bg-red-50 text-lg font-bold text-red-700" aria-label={t('Blood group {{group}}', { group: r.bloodGroup })}>{r.bloodGroup}</div>
        <div className="min-w-0 flex-1">
          <div className="flex flex-wrap items-center gap-2">
            <p className="font-semibold">{t('{{count}} units', { count: r.units })} · {r.hospital}</p>
            {r.urgent && <Badge tone="danger" icon={Siren}>Urgent</Badge>}
            <StatusBadge status={r.status} />
          </div>
          <p className="text-sm text-neutral-500">{r.area} · {formatDateTime(r.createdAt)}{showRequester && ` · ${t('by {{name}}', { name: r.requesterName })}`}</p>
          {!!r.receivedUnits && <p className="mt-2 text-sm">{t('{{received}} of {{needed}} units received', { received: r.receivedUnits, needed: r.units })}</p>}
          <dl className="mt-3 flex flex-wrap gap-x-5 gap-y-1 text-sm text-neutral-600">
            <div className="flex items-center gap-1.5"><Users className="size-4" aria-hidden /><dt className="sr-only">{t('Notified')}</dt><dd>{t('{{count}} donors notified', { count: r.notifiedDonors })}</dd></div>
            <div className="flex items-center gap-1.5"><UserCheck className="size-4 text-brand-600" aria-hidden /><dt className="sr-only">{t('Accepted')}</dt><dd>{t('{{count}} accepted', { count: r.acceptedDonors })}</dd></div>
            <div className="flex items-center gap-1.5"><BellRing className="size-4" aria-hidden /><dt className="sr-only">{t('Reminders')}</dt><dd>{t('{{count}} reminders sent', { count: r.remindersSent })}</dd></div>
          </dl>
        </div>
        {actions && <div className="flex flex-col gap-2">{actions}</div>}
      </div>
    </Card>
  )
}
