import React from 'react'
import { Page, useNavigate } from 'zmp-ui'

import { PageContainer } from '@/components'
import { Routes } from '@/constants/routes'

export default function OwnerDashboardPage() {
  const navigate = useNavigate()
  return <Page className="coffee-page"><PageContainer withBottomNav>
    <div className="coffee-gradient-header px-4 pt-5 pb-8"><div className="text-xs text-white/75">Quản trị toàn chuỗi</div><div className="text-2xl font-bold mt-1">Tổng quan Owner</div><div className="text-sm text-white/80 mt-2">Theo dõi vận hành, doanh thu và khách hàng</div></div>
    <div className="px-4 pt-4 pb-5 space-y-3">
      <div className="coffee-card p-4 grid grid-cols-2 gap-3"><div><div className="text-xs text-text-secondary">Doanh thu hôm nay</div><div className="text-xl font-bold text-primary mt-1">12.850.000đ</div></div><div><div className="text-xs text-text-secondary">Tổng đơn</div><div className="text-xl font-bold text-primary mt-1">286</div></div><div><div className="text-xs text-text-secondary">Chi nhánh hoạt động</div><div className="text-xl font-bold text-primary mt-1">3/3</div></div><div><div className="text-xs text-text-secondary">Khách mới</div><div className="text-xl font-bold text-primary mt-1">42</div></div></div>
      <div className="coffee-card p-4 bg-[#FFF1D6] border-0"><div className="flex justify-between items-center"><div><div className="text-xs text-text-secondary">AI gợi ý hôm nay</div><div className="font-bold text-primary mt-1">Chăm sóc nhóm sắp rời bỏ</div><div className="text-sm text-text-secondary mt-1">31 khách chưa quay lại hơn 30 ngày.</div></div><button className="text-primary font-bold" onClick={() => navigate(Routes.owner.marketing())}>Mở →</button></div></div>
      <div className="grid grid-cols-2 gap-3"><button className="coffee-card p-4 text-left" onClick={() => navigate(Routes.owner.branches())}><div className="text-2xl text-primary">⌖</div><div className="font-bold mt-2">Chi nhánh</div><div className="text-xs text-text-secondary mt-1">3 cửa hàng</div></button><button className="coffee-card p-4 text-left" onClick={() => navigate(Routes.owner.marketing())}><div className="text-2xl text-primary">%</div><div className="font-bold mt-2">Chiến dịch</div><div className="text-xs text-text-secondary mt-1">2 đang chạy</div></button></div>
      <div className="grid grid-cols-2 gap-3"><button className="coffee-card p-4 text-left" onClick={() => navigate(Routes.owner.customers())}><div className="text-2xl text-primary">♟</div><div className="font-bold mt-2">Khách hàng</div><div className="text-xs text-text-secondary mt-1">1.248 thành viên</div></button><button className="coffee-card p-4 text-left" onClick={() => navigate(Routes.owner.staff())}><div className="text-2xl text-primary">♙</div><div className="font-bold mt-2">Nhân viên</div><div className="text-xs text-text-secondary mt-1">Theo từng chi nhánh</div></button></div>
      <button className="coffee-card w-full p-4 flex items-center gap-3 text-left" onClick={() => navigate('/owner/profile')}><div className="w-11 h-11 rounded-full bg-primary text-white flex items-center justify-center font-bold">OV</div><div><div className="font-bold">Hồ sơ Owner</div><div className="text-xs text-text-secondary mt-1">Quản trị viên toàn chuỗi</div></div><span className="ml-auto text-primary">→</span></button>
    </div>
  </PageContainer></Page>
}
