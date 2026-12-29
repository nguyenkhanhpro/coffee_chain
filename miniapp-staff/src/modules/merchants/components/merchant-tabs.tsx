import React, { useEffect } from 'react'
import { useLocation } from 'react-router-dom'
import { BottomNavigation, useNavigate } from 'zmp-ui'

import { IconNoteSolid } from '@/components/icons'
import { Routes } from '@/constants/routes'

type MenuType = 'orders' | 'menu' | 'promotions' | 'stats' | 'info'

export function MerchantTabs({ activeTab }: { activeTab: MenuType }) {
  const navigate = useNavigate()
  const location = useLocation()
  const isOwner = location.pathname.startsWith('/owner')
  const tab: MenuType | 'ownerDashboard' | 'ownerBranches' | 'ownerMarketing' | 'ownerStats' = isOwner
    ? location.pathname === '/owner/branches'
      ? 'ownerBranches'
      : location.pathname === '/owner/marketing'
        ? 'ownerMarketing'
        : location.pathname === '/owner/stats'
          ? 'ownerStats'
          : 'ownerDashboard'
    : location.pathname === '/menu'
    ? 'menu'
    : location.pathname === '/promotions'
      ? 'promotions'
      : location.pathname === '/stats'
        ? 'stats'
        : activeTab

  useEffect(() => {
    const page = document.querySelector('.zaui-page') as HTMLElement | null
    page?.scrollTo({ top: 0, left: 0, behavior: 'auto' })
    window.scrollTo({ top: 0, left: 0, behavior: 'auto' })
  }, [location.pathname])

  function handleTabChange(tab: string) {
    let url = isOwner ? Routes.owner.dashboard() : Routes.staff.orders()
    if (isOwner) {
      switch (tab) {
        case 'ownerBranches': url = Routes.owner.branches(); break
        case 'ownerMarketing': url = Routes.owner.marketing(); break
        case 'ownerStats': url = Routes.owner.stats(); break
        default: break
      }
      navigate(url, { animate: false, replace: true })
      return
    }
    switch (tab) {
      case 'menu':
        url = Routes.staff.menu()
        break
      case 'promotions':
        url = Routes.staff.promotions()
        break
      case 'stats':
        url = Routes.staff.stats()
        break
      default:
        break
    }
    navigate(url, { animate: false, replace: true })
  }

  if (isOwner) return (
    <BottomNavigation fixed activeKey={tab} onChange={handleTabChange}>
      <BottomNavigation.Item key="ownerDashboard" label="Tổng quan" icon={<span className="text-lg">▥</span>} />
      <BottomNavigation.Item key="ownerBranches" label="Chi nhánh" icon={<span className="text-lg">⌖</span>} />
      <BottomNavigation.Item key="ownerMarketing" label="Marketing" icon={<span className="text-lg">%</span>} />
      <BottomNavigation.Item key="ownerStats" label="Thống kê" icon={<span className="text-lg">▤</span>} />
    </BottomNavigation>
  )

  return (
    <BottomNavigation fixed activeKey={tab} onChange={handleTabChange}>
      <BottomNavigation.Item key="orders" label="Đơn" icon={<span className="text-lg">▣</span>} />
      <BottomNavigation.Item key="menu" label="Thực đơn" icon={<IconNoteSolid />} />
      <BottomNavigation.Item key="promotions" label="Khuyến mãi" icon={<span className="text-lg">%</span>} />
      <BottomNavigation.Item key="stats" label="Thống kê" icon={<span className="text-lg">▥</span>} />
    </BottomNavigation>
  )
}
