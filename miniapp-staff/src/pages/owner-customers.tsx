import React from 'react'
import { Button, Page, useNavigate } from 'zmp-ui'

import { PageContainer } from '@/components'
import { Routes } from '@/constants/routes'

export default function OwnerCustomersPage() {
  const navigate = useNavigate()
  return <Page className="coffee-page"><PageContainer withBottomNav>
    <div className="coffee-gradient-header px-4 pt-5 pb-8"><div className="text-xs text-white/75">CRM khách hàng</div><div className="text-2xl font-bold mt-1">Hồ sơ khách</div><div className="text-sm text-white/80 mt-2">Nguyễn Minh Anh, 09xx xxx 123</div></div>
    <div className="px-4 pt-4 pb-5 space-y-3"><div className="coffee-card p-4 flex items-center gap-3"><div className="w-11 h-11 rounded-full bg-primary text-white flex items-center justify-center font-bold">MA</div><div><div className="font-bold text-primary">Hạng Bạc</div><div className="text-xs text-text-secondary mt-1">320 điểm</div></div><span className="ml-auto text-xs text-text-secondary">Vàng: còn 180</span></div><div className="coffee-card overflow-hidden"><div className="px-4 py-3 border-b border-border font-bold">Tóm tắt khách hàng</div><div className="px-4 py-3 border-b border-border flex justify-between"><span>Nhóm khách</span><span className="text-primary">Nhóm trung thành</span></div><div className="px-4 py-3 border-b border-border flex justify-between"><span>Ví hiện tại</span><span className="font-semibold">20.000đ</span></div><div className="px-4 py-3 flex justify-between"><span>Đơn gần nhất</span><span className="text-text-secondary">75.000đ</span></div></div><Button fullWidth variant="primary">Gửi voucher</Button><button className="coffee-card w-full p-4 text-left" onClick={() => navigate(Routes.owner.segments())}><div className="font-bold text-primary">Xem phân khúc khách hàng</div><div className="text-sm text-text-secondary mt-1">Tìm nhóm khách phù hợp cho chiến dịch AI</div></button></div>
  </PageContainer></Page>
}
