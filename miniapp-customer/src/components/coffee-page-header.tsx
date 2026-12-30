import React from 'react'
import { Icon } from 'zmp-ui'

type Props = {
  title: string
  subtitle?: string
  onBack: () => void
}

export function CoffeePageHeader({ title, subtitle, onBack }: Props) {
  return (
    <div className="coffee-gradient-header px-4 pt-4 pb-5">
      <button type="button" aria-label="Quay lại" className="coffee-header-back" onClick={onBack}>
        <Icon icon="zi-arrow-left" size={20} />
      </button>
      <div className="ml-12 -mt-9">
        <div className="text-xl font-bold text-white">{title}</div>
        {subtitle && <div className="text-xs text-white/75 mt-1">{subtitle}</div>}
      </div>
    </div>
  )
}
