import React, { useState } from 'react'
import { Button, Page, useNavigate } from 'zmp-ui'

import { PageContainer, StaffBranchSwitcher } from '@/components'

const orders = [
  { id: '#A102', type: 'Giao tận nơi', items: 'L cà phê sữa, trà đào', time: '02:14', status: 'Mới' },
  { id: '#A101', type: 'Nhận tại quán', items: '1 bạc xỉu', time: 'Đã nhận', status: 'Đang pha' },
  { id: '#A100', type: 'Nhận tại quán', items: '2 món', time: '08:42', status: 'Sẵn sàng' },
]

export default function StaffOrdersPage() {
  const navigate = useNavigate()
  const [filter, setFilter] = useState('Mới')
  const filters = ['Mới', 'Đang pha', 'Sẵn sàng', 'Đang giao']

  return (
    <Page className="coffee-page">
      <PageContainer withBottomNav>
        <div className="coffee-gradient-header px-4 pt-5 pb-5">
          <StaffBranchSwitcher />
          <div className="coffee-card mt-4 px-4 py-3 flex items-center justify-between bg-[#FFF1D6] border-0"><div><div className="text-xs text-text-secondary">Hôm nay</div><div className="font-bold text-primary mt-1">24 đơn đang xử lý</div></div><button className="w-10 h-10 rounded-full bg-primary text-white flex items-center justify-center font-bold shadow-sm" onClick={() => navigate('/profile')}>NV</button></div>
        </div>
        <div className="px-4 py-3 overflow-x-auto hide-scrollbar flex gap-2">
          {filters.map((item) => <button key={item} onClick={() => setFilter(item)} className={`shrink-0 px-4 py-2 rounded-full text-sm font-semibold border ${filter === item ? 'bg-primary text-white border-primary' : 'bg-background text-text-secondary border-border'}`}>{item}</button>)}
        </div>
        <div className="px-4 pb-5 space-y-3">
          {orders.filter((order) => filter === 'Mới' || order.status === filter).map((order) => (
            <div key={order.id} className="coffee-card p-4">
              <div className="flex items-start justify-between"><div><div className="font-bold text-primary">{order.id}, {order.type}</div><div className="text-sm mt-2">{order.items}</div></div><span className="text-xs text-text-secondary">{order.time}</span></div>
              <div className="flex gap-2 mt-4"><Button size="small" variant="primary">{order.status === 'Mới' ? 'Xác nhận đơn' : order.status === 'Đang pha' ? 'Đã pha xong' : 'Xem đơn'}</Button><Button size="small" variant="secondary">Báo hết món</Button></div>
            </div>
          ))}
        </div>
      </PageContainer>
    </Page>
  )
}
