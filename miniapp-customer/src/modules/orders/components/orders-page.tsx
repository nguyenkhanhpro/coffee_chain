import React, { useEffect } from 'react'
import { useNavigate } from 'zmp-ui'

import { MerchantNotFoundError } from '@/constants/errors'
import { Routes } from '@/constants/routes'
import { useMerchant, useMerchantEnableOrder } from '@/modules/merchants/use-merchant'
import '@/css/mam-extra.css'

import { useOrdersTab } from '../use-orders-tab'
import { CartList } from './cart-list'
import { CartTotal } from './cart-total'
import { OrdersList } from './orders-list'
import { OrdersTotal } from './orders-total'

export function OrdersPage() {
  const navigate = useNavigate()
  const [tab, setTab] = useOrdersTab()
  const { data, isLoading } = useMerchant()
  const enableOrder = useMerchantEnableOrder()

  useEffect(() => {
    if (data && !enableOrder) {
      navigate(Routes.merchant.page(), { replace: true, animate: false })
    }
  }, [navigate, data, enableOrder])

  if (isLoading) return null
  if (!data) throw new MerchantNotFoundError()

  return (
    <div className="mam-orders">
      <div className="mam-sticky">
        <header className="mam-top">
          <b>Đơn hàng</b>
        </header>
        <nav className="mam-tabs">
          <button className={tab === 'cart' ? 'on' : ''} onClick={() => setTab('cart')}>
            Món đang chọn
          </button>
          <button className={tab === 'orders' ? 'on' : ''} onClick={() => setTab('orders')}>
            Món đã gọi
          </button>
        </nav>
      </div>
      {tab === 'cart' ? (
        <>
          <CartList />
          <CartTotal />
        </>
      ) : (
        <>
          <OrdersList />
          <OrdersTotal />
        </>
      )}
    </div>
  )
}