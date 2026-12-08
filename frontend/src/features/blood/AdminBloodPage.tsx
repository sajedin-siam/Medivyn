import { useQuery } from '@tanstack/react-query'
import { Droplet } from 'lucide-react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { api } from '../../api/client'
import type { BloodRequest, Hospital } from '../../api/types'
import { EmptyState, PageHeader, QueryState } from '../../components/common'
import { Button } from '../../components/ui/button'
import { Card } from '../../components/ui/card'
import { Dialog } from '../../components/ui/dialog'
import { Field, Input, Select } from '../../components/ui/form'
import { useAction } from '../../hooks/useAction'
import { BloodRequestCard } from './BloodRequestCard'
import { BloodRequestDialog } from './BloodRequestDialog'

function ConfirmDonationDialog({ request, onClose }: { request: BloodRequest; onClose: () => void }) {
  const { t } = useTranslation()
  const [responseId, setResponseId] = useState('')
  const [units, setUnits] = useState(1)
  const path = `/admin/blood-requests/${request.id}`
  const candidateKey = ['donation-candidates', request.id]
  const candidates = useQuery({ queryKey: candidateKey, queryFn: () => api.get<{ responseId: string; donorName: string }[]>(`${path}/donors`) })
  const confirm = useAction(() => api.post(`${path}/confirm-donation`, { responseId, units }), {
    success: 'Donation recorded',
    invalidate: [['blood-requests'], candidateKey],
    onSuccess: onClose,
  })
  const remaining = request.units - (request.receivedUnits ?? 0)

  return <Dialog open onClose={onClose} title="Record donation">
    <QueryState query={candidates}>
      {(list) => list.length ? (
        <form className="space-y-4" onSubmit={(e) => { e.preventDefault(); confirm.mutate(undefined) }}>
          <Field label="Donor" required>
            <Select value={responseId} onChange={(e) => setResponseId(e.target.value)} required>
              <option value="">{t('Select the donor who donated')}</option>
              {list.map((d) => <option key={d.responseId} value={d.responseId}>{d.donorName}</option>)}
            </Select>
          </Field>
          <Field label="Units received" required><Input type="number" min="1" max={remaining} value={units || ''} onChange={(e) => setUnits(Number(e.target.value))} required /></Field>
          <div className="flex justify-end gap-2">
            <Button type="button" variant="secondary" onClick={onClose}>Cancel</Button>
            <Button type="submit" loading={confirm.isPending} disabled={!responseId || units < 1 || units > remaining}>Record donation</Button>
          </div>
        </form>
      ) : <p>{t('No eligible donors are waiting to be confirmed.')}</p>}
    </QueryState>
  </Dialog>
}

export function AdminBloodPage() {
  const { t } = useTranslation()
  const hospital = useQuery({ queryKey: ['hospital'], queryFn: () => api.get<Hospital>('/admin/hospital') })
  const [open, setOpen] = useState(false)
  const reqs = useQuery({ queryKey: ['blood-requests'], queryFn: () => api.get<BloodRequest[]>('/blood-requests'), refetchInterval: 20_000 })
  const [selected, setSelected] = useState<BloodRequest | null>(null)

  return (
    <>
      <PageHeader title="Blood requests" description="Post requests for the hospital and confirm completed donations."
        action={<Button variant="danger" disabled={!hospital.data} onClick={() => setOpen(true)}><Droplet className="size-4" /> Request blood</Button>} />
      <QueryState query={reqs}>
        {(list) => list.length ? (
          <div className="space-y-4">
            {list.map((r) => (
              <BloodRequestCard key={r.id} r={r} showRequester actions={r.status === 'OPEN' && (
                <Button size="sm" disabled={r.acceptedDonors === 0} title={r.acceptedDonors === 0 ? t('No donor has accepted yet') : undefined}
                  onClick={() => setSelected(r)}>
                  Confirm donation
                </Button>
              )} />
            ))}
          </div>
        ) : <Card><EmptyState icon={Droplet} title="No blood requests" /></Card>}
      </QueryState>
      {selected && <ConfirmDonationDialog key={selected.id} request={selected} onClose={() => setSelected(null)} />}
      {hospital.data && <BloodRequestDialog key={hospital.data.id} open={open} onClose={() => setOpen(false)} hospital={hospital.data} />}
    </>
  )
}
