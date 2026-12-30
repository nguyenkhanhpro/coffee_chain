import React, { useEffect, useRef, useState } from 'react'
import { useNavigate } from 'zmp-ui'

import { MerchantNotFoundError } from '@/constants/errors'
import { Routes } from '@/constants/routes'
import { BrandIconProps, OrderIcon, RankIcon, VoucherIcon, WalletIcon } from '@/components/icons/brand-icons'
import { CartFloatingCounter } from '@/modules/orders/components/cart-floating-counter'
import { ProductItem } from '@/modules/products/components'
import { useMenu } from '@/modules/products/use-menu'
import logo from '@/static/images/customer.png'

import { useMerchant } from '@/modules/merchants/use-merchant'
import { BranchPicker } from './branch-sheet'
import { HomePageLoading } from './home-page-loading'
import './home-page.scss'

const ACTIONS: [string, (p: BrandIconProps) => JSX.Element, string][] = [
  ['Voucher', VoucherIcon, '/vouchers'],
  ['Đổi điểm', RankIcon, '/vouchers?tab=redeem'],
  ['Ví', WalletIcon, '/wallet'],
  ['Đơn hàng', OrderIcon, Routes.merchant.orders()],
]

export function HomePage() {
  const navigate = useNavigate()
  const { data: merchant, isLoading: merchantLoading } = useMerchant()
  const { data: menu, isLoading: menuLoading } = useMenu()
  const [active, setActive] = useState<number>()
  const [scrolled, setScrolled] = useState(false)
  const [stuck, setStuck] = useState(false)
  const manualScroll = useRef(false)
  const manualScrollTimer = useRef<ReturnType<typeof setTimeout>>()

  useEffect(() => {
    const page = document.querySelector('.zaui-page')
    function onScroll() {
      const header = document.querySelector('.mam-header')
      const bar = document.querySelector('.mam-pills')
      setScrolled((page?.scrollTop ?? 0) > 4)
      if (header && bar) setStuck(bar.getBoundingClientRect().top <= header.getBoundingClientRect().bottom + 1)
      // Mục đang xem là mục cuối cùng đã cuộn lên tới dưới thanh danh mục
      const passed = Array.from(document.querySelectorAll<HTMLElement>('.mam-section')).filter(
        (el) => el.getBoundingClientRect().top < 200,
      )
      if (!manualScroll.current) setActive(passed.length ? Number(passed[passed.length - 1].dataset.id) : undefined)
    }
    page?.addEventListener('scroll', onScroll)
    return () => {
      page?.removeEventListener('scroll', onScroll)
      clearTimeout(manualScrollTimer.current)
    }
  }, [merchantLoading, menuLoading])

  // Cuộn thanh danh mục để mục đang xem luôn hiện ra
  useEffect(() => {
    const on = document.querySelector<HTMLElement>('.mam-pills .on')
    const bar = on?.parentElement
    if (on && bar) {
      bar.scrollTo({ left: on.offsetLeft - (bar.clientWidth - on.clientWidth) / 2, behavior: 'smooth' })
    }
  }, [active])

  if (merchantLoading || menuLoading) return <HomePageLoading />
  if (!merchant || !menu) throw new MerchantNotFoundError()

  // Tạm lấy 2 món đầu, sau này thay bằng API gợi ý (B14)
  const forYou = menu.flatMap((m) => m.products ?? []).slice(0, 2)
  const current = active ?? menu[0]?.category.id

  return (
    <div className={`mam-home${scrolled ? ' scrolled' : ''}${stuck ? ' stuck' : ''}`}>
      <header className="mam-header">
        <img src={logo} alt="Logo Mầm Cà Phê" />
        <b>Mầm cà phê</b>
      </header>

      <BranchPicker />

      <div className="mam-actions">
        {ACTIONS.map(([label, Icon, to]) => (
          <button key={label} onClick={() => navigate(to)}>
            <i>
              <Icon />
            </i>
            {label}
          </button>
        ))}
      </div>

      <nav className="mam-pills">
        {menu.map(({ category }) => (
          <button
            key={category.id}
            className={category.id === current ? 'on' : ''}
            onClick={() => {
              setActive(category.id)
              manualScroll.current = true
              clearTimeout(manualScrollTimer.current)
              const page = document.querySelector('.zaui-page') as HTMLElement | null
              const section = document.getElementById('cat-' + category.id)
              if (page && section) {
                page.scrollTo({
                  top: section.getBoundingClientRect().top + page.scrollTop - 120,
                  behavior: 'smooth',
                })
              }
              manualScrollTimer.current = setTimeout(() => {
                manualScroll.current = false
              }, 900)
            }}
          >
            {category.name}
          </button>
        ))}
      </nav>

      <h2>Dành cho bạn</h2>
      <div className="mam-grid">
        {forYou.map((p) => (
          <ProductItem key={p.id} item={p} />
        ))}
      </div>

      {menu.map(({ category, products }) => (
        <section key={category.id} id={`cat-${category.id}`} data-id={category.id} className="mam-section">
          <h2>{category.name}</h2>
          <div className="mam-grid">
            {products?.map((p) => <ProductItem key={p.id} item={p} />)}
          </div>
        </section>
      ))}

      <CartFloatingCounter />
    </div>
  )
}
