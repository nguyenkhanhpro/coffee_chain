import React from 'react'
import { Page } from 'zmp-ui'

import { PageContainer, StaffBranchSwitcher } from '@/components'

export default function StaffStatsPage() {
  return (
    <Page className="coffee-page">
      <PageContainer withBottomNav>
        <div className="coffee-gradient-header px-4 pt-5 pb-5"><StaffBranchSwitcher /><div className="text-sm text-white/80 mt-2">Thống kê chi nhánh</div></div>
        <div className="px-4 py-3 flex gap-2"><button className="px-4 py-2 rounded-full bg-primary text-white text-sm font-semibold">Hôm nay</button><button className="px-4 py-2 rounded-full bg-background border border-border text-text-secondary text-sm font-semibold">Tuần</button><button className="px-4 py-2 rounded-full bg-background border border-border text-text-secondary text-sm font-semibold">Tháng</button></div>
        <div className="px-4 space-y-3 pb-6"><div className="coffee-card p-4"><div className="text-sm text-text-secondary">Doanh thu</div><div className="text-3xl font-bold text-primary mt-2">4.250.000đ</div><div className="text-sm text-[#2F6B2F] mt-2">96 đơn • +12% so với hôm qua</div><div className="h-28 mt-4 rounded-xl bg-[#FFF1D6] relative overflow-hidden"><div className="absolute left-0 right-0 bottom-0 h-[68%] bg-[#F8B850] rounded-t-[45%] opacity-70" /></div></div><div className="coffee-card p-4"><div className="font-bold">Món bán chạy</div>{[['Cà phê sữa đá', '38 ly'], ['Bạc xỉu', '21 ly'], ['Trà đào cam sả', '17 ly']].map(([name, value], index) => <div key={name} className="flex items-center justify-between py-3 border-b border-border last:border-0"><div><span className="text-text-secondary mr-2">0{index + 1}</span>{name}</div><span className="font-bold text-primary">{value}</span></div>)}</div><div className="coffee-card p-4"><div className="font-bold">Hiệu quả voucher</div><div className="flex items-center justify-between mt-4"><div><div className="font-semibold">GIAM15K</div><div className="text-xs text-text-secondary mt-1">Phát 100, dùng 34</div></div><div className="text-2xl font-bold text-[#2F6B2F]">34%</div></div></div></div>
      </PageContainer>
    </Page>
  )
}
