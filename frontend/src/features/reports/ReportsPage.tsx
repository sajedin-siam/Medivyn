import { useQuery } from '@tanstack/react-query'
import { FileText, Send, Sparkles, Upload } from 'lucide-react'
import { useRef, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { toast } from 'sonner'
import { API_MODE, api } from '../../api/client'
import type { Hospital, MedicalReport } from '../../api/types'
import { EmptyState, PageHeader, QueryState } from '../../components/common'
import { Badge } from '../../components/ui/badge'
import { Button } from '../../components/ui/button'
import { Card } from '../../components/ui/card'
import { Dialog } from '../../components/ui/dialog'
import { Field, Select } from '../../components/ui/form'
import { useAction } from '../../hooks/useAction'
import { formatDate } from '../../lib/format'

const ALLOWED = ['application/pdf', 'image/jpeg', 'image/png']
const MAX_MB = 10

function SendDialog({ report, onClose }: { report: MedicalReport | null; onClose: () => void }) {
  const { t } = useTranslation()
  const [hospitalId, setHospitalId] = useState('')
  const hospitals = useQuery({ queryKey: ['hospitals', ''], queryFn: () => api.get<Hospital[]>('/hospitals'), enabled: !!report })
  const send = useAction(() => api.post(`/reports/${report!.id}/send`, { hospitalId }), { success: 'Report sent', invalidate: [['reports']], onSuccess: onClose })
  return (
    <Dialog open={!!report} onClose={onClose} title={t('Send {{file}}', { file: report?.fileName ?? '' })}>
      <div className="space-y-4">
        <Field label="Hospital" required>
          <Select value={hospitalId} onChange={(e) => setHospitalId(e.target.value)}>
            <option value="" disabled>{t('Select hospital')}</option>
            {hospitals.data?.map((h) => <option key={h.id} value={h.id}>{h.name} ({h.area})</option>)}
          </Select>
        </Field>
        <p className="text-xs text-neutral-500">{t('Only this hospital will be able to view the report.')}</p>
        <div className="flex justify-end gap-2"><Button variant="secondary" onClick={onClose}>Cancel</Button><Button disabled={!hospitalId} loading={send.isPending} onClick={() => send.mutate(undefined)}>Send report</Button></div>
      </div>
    </Dialog>
  )
}

export function ReportsPage() {
  const { t } = useTranslation()
  const reports = useQuery({ queryKey: ['reports'], queryFn: () => api.get<MedicalReport[]>('/reports') })
  const fileRef = useRef<HTMLInputElement>(null)
  const [sending, setSending] = useState<MedicalReport | null>(null)
  const download = useAction((report: MedicalReport) => api.download(`/reports/${report.id}/file`, report.fileName))
  const upload = useAction((file: File) => {
    const fd = new FormData()
    fd.append('file', file)
    return api.post<MedicalReport>('/reports', fd)
  }, { success: 'Report uploaded', invalidate: [['reports']] })

  function onPick(file?: File) {
    if (!file) return
    if (!ALLOWED.includes(file.type)) return toast.error(t('Only PDF, JPG and PNG files are allowed'))
    if (file.size > MAX_MB * 1024 * 1024) return toast.error(t('Files must be under {{mb}} MB', { mb: MAX_MB }))
    upload.mutate(file)
  }

  return (
    <>
      <PageHeader title="Medical reports" description="Upload copies of your test reports. An AI summary of the key findings is added when available."
        action={<Button loading={upload.isPending} onClick={() => fileRef.current?.click()}><Upload className="size-4" /> Upload report</Button>} />
      <input ref={fileRef} type="file" accept=".pdf,.jpg,.jpeg,.png" className="hidden" onChange={(e) => { onPick(e.target.files?.[0]); e.target.value = '' }} />
      <QueryState query={reports}>
        {(list) => list.length ? (
          <div className="grid gap-4 md:grid-cols-2">
            {list.map((r) => (
              <Card key={r.id} className="flex flex-col p-5">
                <div className="flex items-start gap-3">
                  <div className="rounded-lg bg-accent-50 p-2.5 text-accent-600"><FileText className="size-5" aria-hidden /></div>
                  <div className="min-w-0 flex-1">
                    <p className="truncate font-medium">{r.fileName}</p>
                    <p className="text-xs text-neutral-500">{t('Uploaded {{date}}', { date: formatDate(r.uploadedAt) })}</p>
                  </div>
                </div>
                <div className="mt-4 flex-1 rounded-lg bg-neutral-50 p-3 text-sm">
                  <p className="mb-1 flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wide text-accent-600"><Sparkles className="size-3.5" aria-hidden /> {t('AI summary')}</p>
                  {r.aiSummary ? <p className="text-neutral-700">{r.aiSummary}</p> : <p className="text-neutral-500">{t('Summary unavailable right now.')}</p>}
                  <p className="mt-2 text-xs font-medium text-neutral-600">{t('Assistive only. Not a diagnosis.')}</p>
                </div>
                <div className="mt-4 flex flex-wrap items-center gap-2">
                  {r.sentTo.map((h) => <Badge key={h} tone="success">{t('Sent to {{hospital}}', { hospital: h })}</Badge>)}
                  {r.hasFile && <Button size="sm" variant="secondary" loading={download.isPending && download.variables === r} onClick={() => download.mutate(r)}>Download</Button>}
                  {(API_MODE === 'mock' || r.hasFile) && <Button size="sm" variant="secondary" className="ml-auto" onClick={() => setSending(r)}><Send className="size-4" /> Send to hospital</Button>}
                </div>
              </Card>
            ))}
          </div>
        ) : <Card><EmptyState icon={FileText} title="No reports uploaded" description="PDF, JPG or PNG up to 10 MB." /></Card>}
      </QueryState>
      <SendDialog key={sending?.id} report={sending} onClose={() => setSending(null)} />
    </>
  )
}
