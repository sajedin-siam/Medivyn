import type { ButtonHTMLAttributes } from 'react'
import { useTranslation } from 'react-i18next'
import { translateChildren } from '../../i18n'
import { buttonClass, type sizes, type variants } from './buttonClass'

export interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: keyof typeof variants
  size?: keyof typeof sizes
  loading?: boolean
}

export function Button({ variant = 'primary', size = 'md', loading, disabled, className, children, ...props }: ButtonProps) {
  const { t } = useTranslation()
  return (
    <button
      {...props}
      disabled={disabled || loading}
      aria-busy={loading || undefined}
      className={buttonClass(variant, size, className)}
    >
      {loading && <span className="size-4 animate-spin rounded-full border-2 border-current border-t-transparent" aria-hidden />}
      {translateChildren(children, t)}
    </button>
  )
}
