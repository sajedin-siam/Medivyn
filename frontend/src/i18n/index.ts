import i18n from 'i18next'
import { Children, type ReactNode } from 'react'
import { initReactI18next } from 'react-i18next'
import bn from './bn.json'
import en from './en.json'

const saved = typeof localStorage !== 'undefined' ? localStorage.getItem('mediconnect-lang') : null

// Page text uses the English sentence itself as its key, so en.json holds only the layout keys and plural forms,
// and bn.json maps each English sentence to Bangla. A sentence missing from bn.json shows in English.
i18n.use(initReactI18next).init({
  resources: { en: { translation: en }, bn: { translation: bn } },
  lng: saved === 'bn' ? 'bn' : 'en',
  fallbackLng: 'en',
  keySeparator: false,
  nsSeparator: false,
  interpolation: { escapeValue: false },
})

document.documentElement.lang = i18n.language
i18n.on('languageChanged', (lng) => {
  document.documentElement.lang = lng
  localStorage.setItem('mediconnect-lang', lng)
})

/** Translates the plain text parts of children (keeping icons and spacing), for shared components such as Button. */
export function translateChildren(children: ReactNode, t: (key: string) => string): ReactNode {
  return Children.map(children, (c) => {
    if (typeof c !== 'string') return c
    const key = c.trim()
    return key ? c.replace(key, t(key)) : c
  })
}

export default i18n
