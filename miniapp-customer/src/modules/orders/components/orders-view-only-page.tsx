import React from 'react'
import { useOrders } from '../use-orders'
import { OrdersHeader } from './orders-header'
import { OrdersItem } from './orders-item'
import { OrdersEmpty } from './orders-list'
import { OrdersTotal } from './orders-total'

export function OrdersViewOnlyPage() {
  const { data } = useOrders()

  if (!data?.orders?.length) return <OrdersEmpty />

  return (
    <div>
      <OrdersHeader highlightOwner />
      <div className="space-y-2 pb-4">
        <div className="space-y-2">
          {data.orders.map((order, index) => (
            <OrdersItem key={order.id} order={order} num={data.orders.length - index} mutedPrice />
          ))}
        </div>
        <OrdersTotal />
      </div>
    </div>
  )
}
