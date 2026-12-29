import React from 'react'
import { Button, Icon, Page, useNavigate } from 'zmp-ui'

import { PageContainer } from '@/components'

export default function OwnerProfilePage() {
  const navigate = useNavigate()
  return <Page className="coffee-page"><PageContainer withBottomNav>
    <div className="coffee-gradient-header px-4 pt-5 pb-8"><button aria-label="Quay lại" className="w-10 h-10 rounded-full bg-white text-primary flex items-center justify-center shadow-sm" onClick={() => navigate('/owner', { animate: false, replace: true })}><Icon icon="zi-arrow-left" size={22} /></button><div className="flex flex-col items-center mt-2"><div className="w-24 h-24 rounded-full bg-white border-4 border-[#F8B850] text-primary flex items-center justify-center text-3xl font-bold shadow-lg">OV</div><div className="text-xl font-bold mt-3">Owner Coffee Chain</div><div className="text-sm text-white/80 mt-1">Quản trị viên toàn chuỗi</div></div></div>
    <div className="px-4 pt-4 pb-5 space-y-3"><div className="coffee-card p-4"><div className="text-xs text-text-secondary">Quyền truy cập</div><div className="font-bold text-primary mt-1">OWNER</div><div className="text-sm text-text-secondary mt-1">Quản lý chi nhánh, CRM, voucher và báo cáo toàn chuỗi.</div></div><div className="coffee-card overflow-hidden"><div className="px-4 py-3 border-b border-border font-bold">Tài khoản</div><div className="px-4 py-4 flex justify-between"><span>Email</span><span className="text-text-secondary">owner@coffeechain.vn</span></div><div className="px-4 py-4 border-t border-border flex justify-between"><span>Trạng thái</span><span className="text-[#2F6B2F] font-semibold">Đang hoạt động</span></div></div></div>
  </PageContainer></Page>
}
