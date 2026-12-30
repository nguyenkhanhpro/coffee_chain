import React from 'react'
import { useLocation } from 'react-router-dom'
import { Button, Page, Tabs, Text, useNavigate } from 'zmp-ui'

import { CoffeePageHeader, PageContainer } from '@/components'

export default function VouchersPage() {
  const navigate = useNavigate()
  const location = useLocation()
  const activeTab = new URLSearchParams(location.search).get('tab') === 'redeem' ? 'redeem' : 'mine'
  return (
    <Page className="coffee-page">
      <PageContainer withBottomNav>
        <CoffeePageHeader title="Voucher của tôi" onBack={() => navigate('/info')} />
        <div className="px-4 py-4">
          <Tabs className="zaui-tabs-fluid" activeKey={activeTab} onChange={(key) => navigate(`/vouchers?tab=${key}`, { animate: false, replace: true })}>
            <Tabs.Tab key="mine" label="Của tôi" />
            <Tabs.Tab key="redeem" label="Đổi điểm" />
          </Tabs>
          {activeTab === 'mine' && <div className="space-y-3 mt-4">
            {[
              ['GIAM15K', 'Giảm 15.000đ tiền hàng', 'Có hiệu lực đến 31/12/2026'],
              ['QUAYLAI', 'Ưu đãi khách hàng thân thiết', 'Có thời hạn'],
            ].map(([code, title, note]) => (
              <div key={code} className="coffee-card p-4 flex items-center gap-3">
                <div className="w-12 h-12 rounded-xl bg-[#FFF1D6] text-primary flex items-center justify-center font-bold">%</div>
                <div className="flex-1"><div className="font-bold text-primary">{code}</div><div className="text-sm mt-1">{title}</div><div className="text-xs text-text-secondary mt-1">{note}</div></div>
                <Button size="small" variant="secondary">Dùng</Button>
              </div>
            ))}
          </div>}
          {activeTab === 'redeem' && <div className="coffee-card mt-4 p-4 bg-[#FFF1D6] border-0"><Text size="small" className="text-text-secondary">Điểm của bạn</Text><div className="text-xl font-bold text-primary mt-1">320 điểm</div><div className="mt-4 flex items-center justify-between"><span>Voucher 10.000đ</span><Button size="small" variant="primary">100 điểm</Button></div><div className="mt-3 flex items-center justify-between"><span>Voucher 30.000đ</span><Button size="small" variant="primary">280 điểm</Button></div></div>}
        </div>
      </PageContainer>
    </Page>
  )
}
