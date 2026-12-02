import { render, screen } from '@testing-library/react'
import { afterEach, expect, test } from 'vitest'
import i18n from '.'
import { PageHeader, StatusBadge } from '../components/common'
import bn from './bn.json'

afterEach(() => i18n.changeLanguage('en'))

test('pages switch to Bangla, and untranslated text stays English', async () => {
  await i18n.changeLanguage('bn')
  render(<><PageHeader title="My appointments" description="Not in bn.json" /><StatusBadge status="MORE_INFO_NEEDED" /></>)
  expect(screen.getByRole('heading')).toHaveTextContent('আমার অ্যাপয়েন্টমেন্ট')
  expect(screen.getByText('Not in bn.json')).toBeInTheDocument()
  expect(screen.getByText('আরও তথ্য দরকার')).toBeInTheDocument()
  expect(i18n.t('{{count}} units', { count: 3 })).toBe('3 ইউনিট')
})

test('every Bangla translation keeps the placeholders of its English key', () => {
  const vars = (s: string) => [...s.matchAll(/{{(\w+)}}/g)].map((m) => m[1]).sort().join()
  for (const [key, text] of Object.entries(bn as Record<string, string>)) {
    if (key.includes('{{')) expect(vars(text), key).toBe(vars(key.replace(/_(one|other)$/, '')))
  }
})
