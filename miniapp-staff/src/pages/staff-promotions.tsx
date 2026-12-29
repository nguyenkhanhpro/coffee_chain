import React, { useState } from 'react'
import { Button, Page } from 'zmp-ui'

import { PageContainer, StaffBranchSwitcher } from '@/components'

type PromotionTab = 'voucher' | 'campaigns' | 'tiers'

export default function StaffPromotionsPage() {
  const [tab, setTab] = useState<PromotionTab>('voucher')

  return (
    <Page className="coffee-page">
      <PageContainer withBottomNav>
        <div className="coffee-gradient-header px-4 pt-5 pb-5"><StaffBranchSwitcher /><div className="text-sm text-white/80 mt-2">Quản trị ưu đãi</div></div>
        <div className="px-4 py-3 flex gap-2 overflow-x-auto hide-scrollbar">{([['voucher', 'Voucher'], ['campaigns', 'Chiến dịch'], ['tiers', 'Hạng']] as const).map(([key, label]) => <button key={key} onClick={() => setTab(key)} className={`shrink-0 px-4 py-2 rounded-full text-sm font-semibold border ${tab === key ? 'bg-primary text-white border-primary' : 'bg-background text-text-secondary border-border'}`}>{label}</button>)}</div>
        {tab === 'voucher' && <div className="px-4 space-y-3 pb-6"><div className="coffee-card p-4 bg-[#FFF1D6] border-0"><div className="text-xs text-text-secondary">Đang chạy</div><div className="font-bold text-primary text-lg mt-1">GIAM15K</div><div className="text-sm mt-1">Giảm 15.000đ tiền hàng</div><div className="flex justify-between text-xs text-text-secondary mt-3"><span>Phát 100</span><span>Đã dùng 34</span></div></div><div className="coffee-card p-4"><div className="text-xs text-text-secondary">Nhóm sắp rời bỏ</div><div className="font-bold text-primary text-lg mt-1">Quay lại đi bạn ơi</div><div className="text-sm mt-1">Voucher dành cho khách lâu chưa quay lại</div><Button size="small" variant="secondary" className="mt-3">Xem chiến dịch</Button></div><Button fullWidth variant="primary">+ Chiến dịch mới</Button></div>}
        {tab === 'campaigns' && <div className="px-4 space-y-3 pb-6"><div className="coffee-card p-4 bg-[#FFF1D6] border-0"><div className="text-xs text-text-secondary">AI gợi ý cho chi nhánh</div><div className="font-bold text-primary text-lg mt-1">Quay lại đi bạn ơi</div><div className="text-sm mt-1">31 khách chưa quay lại hơn 30 ngày. Tạo voucher 15.000đ để kích hoạt lại nhóm khách này.</div><Button size="small" variant="primary" className="mt-3">Tạo từ gợi ý</Button></div><div className="coffee-card p-4"><div className="flex items-start justify-between"><div><div className="font-bold text-primary">Mua 2 tặng 1</div><div className="text-sm mt-1">Áp dụng cho nhóm Cà phê</div></div><span className="text-xs text-[#2F6B2F] font-semibold">Đang chạy</span></div><div className="flex justify-between text-xs text-text-secondary mt-4"><span>01/06 — 30/06</span><span>Đã dùng 48 lượt</span></div></div><div className="coffee-card p-4"><div className="flex items-start justify-between"><div><div className="font-bold text-primary">Sinh nhật thành viên</div><div className="text-sm mt-1">Tặng voucher cho khách có sinh nhật trong tháng</div></div><span className="text-xs text-text-secondary font-semibold">Sắp chạy</span></div><div className="text-xs text-text-secondary mt-4">Bắt đầu từ 15/06</div></div><Button fullWidth variant="primary">+ Tạo chiến dịch</Button></div>}
        {tab === 'tiers' && <div className="px-4 space-y-3 pb-6"><div className="coffee-card p-4 bg-[#FFF1D6] border-0"><div className="text-xs text-text-secondary">Tổng thành viên</div><div className="text-2xl font-bold text-primary mt-1">1.248 khách</div><div className="text-sm text-text-secondary mt-1">Phân hạng theo tổng chi tiêu toàn hệ thống</div></div>{[['Đồng', '824 khách', 'Từ 0đ', 'bg-[#D5A06A]'], ['Bạc', '286 khách', 'Từ 2.000.000đ', 'bg-[#A9B5C3]'], ['Vàng', '138 khách', 'Từ 5.000.000đ', 'bg-[#F8B850]']].map(([name, count, threshold, color]) => <div key={name} className="coffee-card p-4 flex items-center gap-3"><div className={`w-11 h-11 rounded-full ${color} flex items-center justify-center text-white font-bold`}>{name.charAt(0)}</div><div className="flex-1"><div className="font-bold text-primary">Hạng {name}</div><div className="text-xs text-text-secondary mt-1">{threshold}</div></div><div className="text-sm font-semibold">{count}</div></div>)}<Button fullWidth variant="primary">+ Thêm hạng thành viên</Button></div>}
      </PageContainer>
    </Page>
  )
}
