import React from 'react'
import { Button, Page, useNavigate } from 'zmp-ui'

import { PageContainer } from '@/components'
import { Routes } from '@/constants/routes'

const segments = [['Giá trị cao', 'Mua thường xuyên, chi tiêu nhiều', '42'], ['Trung thành', 'Mua đều', '118'], ['Khách mới', 'Ít đơn', '76'], ['Sắp rời bỏ', 'Lâu chưa quay lại', '31'], ['Đã rời bỏ', 'Rất lâu không mua', '19']]

export default function OwnerSegmentsPage() {
  const navigate = useNavigate()
  return <Page className="coffee-page"><PageContainer withBottomNav>
    <div className="coffee-gradient-header px-4 pt-5 pb-8"><div className="text-xs text-white/75">CRM khách hàng</div><div className="text-2xl font-bold mt-1">Phân khúc khách</div><div className="text-sm text-white/80 mt-2">RFM theo toàn hệ thống</div></div>
    <div className="px-4 pt-4 pb-5 space-y-3"><div className="coffee-card p-4 bg-[#FFF1D6] border-0"><div className="text-xs text-text-secondary">AI đề xuất</div><div className="font-bold text-primary mt-1">Chăm sóc nhóm sắp rời bỏ</div><div className="text-sm text-text-secondary mt-1">31 khách chưa quay lại hơn 30 ngày.</div></div>{segments.map(([name, description, count]) => <div key={name} className="coffee-card p-4 flex items-center gap-3"><div className="w-11 h-11 rounded-full bg-[#FFF1D6] text-primary flex items-center justify-center font-bold">♟</div><div className="flex-1"><div className="font-bold text-primary">{name}</div><div className="text-xs text-text-secondary mt-1">{description}</div></div><span className="text-sm font-semibold">{count}</span></div>)}<Button fullWidth variant="primary" onClick={() => navigate(Routes.owner.marketing())}>Chạy phân khúc</Button></div>
  </PageContainer></Page>
}
