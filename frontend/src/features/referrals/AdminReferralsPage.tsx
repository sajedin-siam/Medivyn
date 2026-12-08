import { useQuery } from '@tanstack/react-query'
import { ClipboardList } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { API_MODE, api } from '../../api/client'
import type { MedicalReport, Referral, ReferralStatus } from '../../api/types'
import { EmptyState, PageHeader, QueryState, StatusBadge } from '../../components/common'
import { Badge } from '../../components/ui/badge'
import { Button } from '../../components/ui/button'
import { Card } from '../../components/ui/card'
import { Dialog } from '../../components/ui/dialog'
import { Field, Textarea } from '../../components/ui/form'
import { useAction } from '../../hooks/useAction'
import { formatDate, humanize } from '../../lib/format'
import { ReferralClarifications } from './ReferralClarifications'

function RespondDialog({ target, onClose }: { target: { r: Referral; status: ReferralStatus } | null; onClose: () => void }) {
  const { t } = useTranslation()
  const [note, setNote] = useState('')
  const respond = useAction(
    () => api.post(`/referrals/${target!.r.id}/respond`, { status: target!.status, note: note.trim() || undefined }),
    { success: 'Response sent to the referring doctor', invalidate: [['referrals'], ['received-reports']], onSuccess: () => { setNote(''); onClose() } },
  )
  const needsNote = target?.status !== 'ACCEPTED'
  return (
    <Dialog open={!!target} onClose={onClose} title={target ? `${t(humanize(target.status))}: ${target.r.patientName}` : ''}>
      {target && (
        <div className="space-y-4">
          {target.status === 'ACCEPTED' && <p className="rounded-lg bg-brand-50 p-3 text-sm text-brand-800">{t('The patient’s available report files will appear under Shared medical reports.')}</p>}
          <Field label={needsNote ? 'Note to the doctor (required)' : 'Note to the doctor (optional)'}>
            <Textarea value={note} onChange={(e) => setNote(e.target.value)} placeholder={target.status === 'MORE_INFO_NEEDED' ? t('What information do you need?') : ''} />
          </Field>
          <div className="flex justify-end gap-2">
            <Button variant="secondary" onClick={onClose}>Cancel</Button>
            <Button variant={target.status === 'DECLINED' ? 'danger' : 'primary'} disabled={needsNote && !note.trim()} loading={respond.isPending} onClick={() => respond.mutate(undefined)}>
              {humanize(target.status)}
            </Button>
          </div>
        </div>
      )}
    </Dialog>
  )
}

export function AdminReferralsPage() {
  const { t } = useTranslation()
  const refs = useQuery({ queryKey: ['referrals'], queryFn: () => api.get<Referral[]>('/referrals') })
  const shared = useQuery({ queryKey: ['received-reports'], queryFn: () => api.get<MedicalReport[]>('/hospital/reports'), enabled: API_MODE === 'live' })
  const download = useAction((report: MedicalReport) => api.download(`/reports/${report.id}/file`, report.fileName))
  const [target, setTarget] = useState<{ r: Referral; status: ReferralStatus } | null>(null)
  return (
    <>
      <PageHeader title="Incoming referrals" description="Referral requests sent to your hospital." />
      <Card>
        <QueryState query={refs}>
          {(list) => list.length ? (
            <ul className="divide-y divide-neutral-100">
              {list.map((r) => (
                <li key={r.id} className="flex flex-wrap items-center gap-4 px-5 py-4">
                  <div className="min-w-0 flex-1">
                    <p className="font-medium">{r.patientName} <span className="font-normal text-neutral-500">{t('from {{doctor}}', { doctor: r.fromDoctor })}</span></p>
                    <p className="text-sm text-neutral-500"><Badge tone="accent">{r.service}</Badge> <span className="ml-1">{formatDate(r.createdAt)}</span></p>
                    <p className="mt-1 text-sm text-neutral-600">{r.reason}</p>
                    <ReferralClarifications referral={r} />
                  </div>
                  {r.status === 'PENDING' ? (
                    <div className="flex flex-wrap gap-2">
                      <Button size="sm" onClick={() => setTarget({ r, status: 'ACCEPTED' })}>Accept</Button>
                      <Button size="sm" variant="secondary" onClick={() => setTarget({ r, status: 'MORE_INFO_NEEDED' })}>Need info</Button>
                      <Button size="sm" variant="secondary" onClick={() => setTarget({ r, status: 'DECLINED' })}>Decline</Button>
                    </div>
                  ) : <StatusBadge status={r.status} />}
                </li>
              ))}
            </ul>
          ) : <EmptyState icon={ClipboardList} title="No referrals" />}
        </QueryState>
      </Card>
      {API_MODE === 'live' && <Card className="mt-5 p-5">
        <h2 className="mb-3 text-lg font-semibold">{t('Shared medical reports')}</h2>
        <QueryState query={shared}>
          {(reports) => reports.length ? <ul className="divide-y divide-neutral-100">
            {reports.map((report) => <li key={report.id} className="flex flex-wrap items-center justify-between gap-2 py-2">
              <div><p>{report.fileName}</p><p className="text-sm text-neutral-600">{report.patientName}</p></div>
              <Button size="sm" variant="secondary" loading={download.isPending && download.variables === report} onClick={() => download.mutate(report)}>Download</Button>
            </li>)}
          </ul> : <p className="text-sm text-neutral-600">{t('No reports have been shared with your hospital.')}</p>}
        </QueryState>
      </Card>}
      <RespondDialog key={target ? `${target.r.id}-${target.status}` : undefined} target={target} onClose={() => setTarget(null)} />
    </>
  )
}
