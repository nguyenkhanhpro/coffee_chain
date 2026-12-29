import React from 'react'
import { Button, Page } from 'zmp-ui'

import { PageContainer } from '@/components'

const branches = [['Tây Hồ', 'Đang mở cửa', '12 đơn đang xử lý'], ['Ba Đình', 'Đang mở cửa', '8 đơn đang xử lý'], ['Cầu Giấy', 'Đã đóng cửa', '0 đơn đang xử lý']]

export default function OwnerBranchesPage() {
  return <Page className="coffee-page"><PageContainer withBottomNav>
    <div className="coffee-gradient-header px-4 pt-5 pb-8"><div className="text-xs text-white/75">Quản trị toàn chuỗi</div><div className="text-2xl font-bold mt-1">Chi nhánh</div></div>
    <div className="px-4 pt-4 pb-5 space-y-3">{branches.map(([name, state, orders]) => <div key={name} className="coffee-card p-4"><div className="flex justify-between"><div><div className="font-bold text-primary">{name}</div><div className="text-sm text-text-secondary mt-1">{orders}</div></div><span className={`text-xs font-semibold ${state === 'Đang mở cửa' ? 'text-[#2F6B2F]' : 'text-text-secondary'}`}>{state}</span></div><div className="flex gap-2 mt-3"><Button size="small" variant="secondary">Xem</Button><Button size="small" variant="secondary">Sửa</Button></div></div>)}<Button fullWidth variant="primary">+ Thêm chi nhánh</Button></div>
  </PageContainer></Page>
}
