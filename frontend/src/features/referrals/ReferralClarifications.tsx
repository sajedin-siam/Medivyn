import { useTranslation } from 'react-i18next'
import type { Referral } from '../../api/types'

export function ReferralClarifications({ referral }: { referral: Referral }) {
  const { t } = useTranslation()
  if (!referral.clarifications?.length) return null
  return <dl className="mt-2 space-y-2 border-l-2 border-neutral-200 pl-3 text-sm">
    {referral.clarifications.map((item, position) => <div key={position}>
      {item.request && <><dt className="font-medium">{t('Hospital asked')}</dt><dd>{item.request}</dd></>}
      <dt className="font-medium">{t('Doctor replied')}</dt><dd>{item.reply}</dd>
    </div>)}
  </dl>
}
