import React from 'react'
import { Text } from 'zmp-ui'

import { useOrderSessionOwner } from '@/modules/orders/use-order-session'
import { clsx } from '@/utils/clsx'

type Props = {
  highlightOwner?: boolean
}

export function OrdersHeader({ highlightOwner }: Props) {
  const owner = useOrderSessionOwner()
  return (
    <div className="coffee-gradient-header px-4 pt-4 pb-5">
      <div>
        <Text size="xLarge" className="font-bold text-white">
          Đơn hàng
        </Text>
        {owner && (
          <Text size="small" className="text-white/75">
            <span>Người tạo: </span>
            <span className={clsx(highlightOwner && 'text-primary font-bold')}>{owner.name}</span>
          </Text>
        )}
      </div>
    </div>
  )
}
