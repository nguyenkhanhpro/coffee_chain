import React, { Suspense, useEffect, useId } from 'react'
import { Icon, Text, useNavigate } from 'zmp-ui'

import { ChipListRef } from '@/components/chip-list'
import { MerchantNotFoundError } from '@/constants/errors'
import { CartFloatingCounter } from '@/modules/orders/components/cart-floating-counter'
import { ProductItem } from '@/modules/products/components'
import { useMenu } from '@/modules/products/use-menu'

import { useMerchant } from '../use-merchant'
import { MenuEmpty } from './menu-empty'
import { MerchantMenuPageLoading } from './merchant-menu-page-loading'

const ChipList = React.lazy(() => import('@/components/chip-list'))

export function MerchantMenuPage() {
  const navigate = useNavigate()
  const { data: merchant, isLoading: merchantLoading } = useMerchant()
  const { data: menu, isLoading: menuLoading } = useMenu()

  const id = useId()

  const isLoading = merchantLoading || menuLoading

  const chipListRef = React.useRef<ChipListRef<React.Key>>(null)
  const scrollingRef = React.useRef<boolean>(false)
  const scrollingTimeout = React.useRef<ReturnType<typeof setTimeout>>()

  useEffect(() => {
    function onScroll() {
      if (scrollingRef.current) return
      const items = document.querySelectorAll(`.section-wrapper-${CSS.escape(id)}`)
      let middleId = ''
      const middle = window.innerHeight / 2
      items.forEach((item) => {
        const rect = item.getBoundingClientRect()
        if (rect.top < middle && rect.bottom > middle) {
          middleId = item.getAttribute('data-id') || ''
        }
      })
      if (middleId) {
        chipListRef.current?.setActive(Number(middleId))
      }
    }
    const page = document.querySelector('.zaui-page')
    page?.addEventListener('scroll', onScroll)
    return () => {
      page?.removeEventListener('scroll', onScroll)
    }
  }, [id])

  if (isLoading) return <MerchantMenuPageLoading />
  if (!merchant || !menu) throw new MerchantNotFoundError()

  const options = menu.map((item) => ({ label: item.category.name, value: item.category.id }))

  return (
    <div className="coffee-page">
      <div className="coffee-gradient-header px-4 pt-4 pb-5">
        <div className="flex items-center justify-between">
          <div>
            <div className="text-xs text-white/75">Xin chào, bạn ơi</div>
            <div className="text-2xl font-bold mt-1">Cà phê</div>
          </div>
          <div className="w-10 h-10 rounded-full bg-white/90 flex items-center justify-center text-primary">
            <Icon icon="zi-notif-ring" size={22} />
          </div>
        </div>
        <button className="coffee-card mt-4 px-3 py-3 flex items-center gap-3 w-full text-left" onClick={() => navigate('/branches')}>
          <div className="w-9 h-9 rounded-full bg-[#6E3216] text-white flex items-center justify-center">
            <Icon icon="zi-location-solid" size={18} />
          </div>
          <div className="min-w-0 flex-1">
            <div className="text-xs text-text-secondary">Chi nhánh đang chọn</div>
            <div className="font-semibold truncate">{merchant.branches?.[0]?.name || 'Tây Hồ'}</div>
          </div>
          <span className="text-xs text-[#2F6B2F] font-semibold whitespace-nowrap">Đang mở cửa</span>
        </button>
        <div className="grid grid-cols-4 gap-2 mt-3">
          {[
            ['Voucher', '🎟️', '/vouchers'],
            ['Đổi điểm', '★', '/vouchers?tab=redeem'],
            ['Ví', '₫', '/info'],
            ['Đơn hàng', '▣', '/orders?tab=orders'],
          ].map(([label, icon, route]) => (
            <button key={label} className="flex flex-col items-center gap-1 text-primary text-xs" onClick={() => navigate(route)}>
              <div className="w-10 h-10 rounded-xl bg-[#FFF1D6] flex items-center justify-center">
                <span className="text-lg font-bold">{icon}</span>
              </div>
              <span>{label}</span>
            </button>
          ))}
        </div>
      </div>
      <div className="bg-background sticky top-0 z-10 border-t border-border overflow-hidden">
        <Suspense fallback={<div className="h-[48px]" />}>
          <ChipList
            ref={chipListRef}
            className="py-2 bg-background"
            defaultValue={options[0]}
            options={options}
            onChange={(option) => {
              const page = document.querySelector('.zaui-page')
              const el = document.getElementById(`section-${id}-${option.value}`)
              scrollingRef.current = true
              clearTimeout(scrollingTimeout.current)
              if (page && el) {
                page.scrollTo({
                  top: el.offsetTop - 152,
                  behavior: 'smooth',
                })
              }
              scrollingTimeout.current = setTimeout(() => {
                scrollingRef.current = false
              }, 1500)
            }}
          />
        </Suspense>
      </div>
      <div style={{ height: 52 }} />
      {menu.length === 0 && <MenuEmpty />}
      {menu.length > 0 && (
        <div className="bg-background py-4">
          <div className="px-4 flex flex-col gap-4">
            <div className="coffee-card px-4 py-3 bg-[#FFF1D6] border-0">
              <div className="text-primary font-bold">Dành cho bạn</div>
              <div className="text-sm text-text-secondary mt-1">Món ngon quen thuộc, chọn nhanh cho hôm nay.</div>
            </div>
            {menu.map((menuItem) => (
              <div
                key={menuItem.category.id}
                data-id={menuItem.category.id}
                className={`section-wrapper-${id}`}
                id={`section-wrapper-${id}-${menuItem.category.id}`}
              >
                <Text size="large" className="font-medium" id={`section-${id}-${menuItem.category.id}`}>
                  {menuItem.category.name}
                </Text>
                <div className="mt-3 grid grid-cols-2 gap-3">
                  {menuItem.products?.map((product) => <ProductItem key={product.id} item={product} />)}
                </div>
              </div>
            ))}
          </div>
        </div>
      )}
      <CartFloatingCounter />
      <div className="bg-white" style={{ height: 48 }} />
    </div>
  )
}
