import React, { useState } from 'react'
import { Button, Page } from 'zmp-ui'

import { PageContainer, StaffBranchSwitcher } from '@/components'

const products = [
  ['Cà phê sữa đá', '29.000đ', true],
  ['Bạc xỉu', '35.000đ', true],
  ['Cà phê muối', '39.000đ', true],
  ['Cà phê trứng', '42.000đ', false],
]

export default function StaffMenuPage() {
  const [category, setCategory] = useState('Cà phê')
  return (
    <Page className="coffee-page">
      <PageContainer withBottomNav>
        <div className="coffee-gradient-header px-4 pt-5 pb-5"><StaffBranchSwitcher /><div className="text-sm text-white/80 mt-2">Thực đơn chi nhánh</div></div>
        <div className="px-4 py-3 flex gap-2 overflow-x-auto hide-scrollbar">{['Cà phê', 'Trà', 'Đá xay', 'Bánh'].map((item) => <button key={item} onClick={() => setCategory(item)} className={`shrink-0 px-4 py-2 rounded-full text-sm font-semibold ${category === item ? 'bg-primary text-white' : 'bg-background border border-border text-text-secondary'}`}>{item}</button>)}</div>
        <div className="px-4 pb-6"><div className="coffee-card overflow-hidden"><div className="px-4 py-3 border-b border-border flex items-center justify-between"><span className="font-bold">{category}</span><span className="text-xs text-text-secondary">4 món</span></div>{products.map(([name, price, available]) => <div key={String(name)} className="px-4 py-4 border-b border-border last:border-0 flex items-center gap-3"><div className="w-12 h-12 rounded-xl bg-[#FFF1D6] flex items-center justify-center text-xl">☕</div><div className="flex-1"><div className="font-semibold">{name}</div><div className="text-sm text-[#52200A] font-bold mt-1">{price}</div></div><div className="text-right"><div className={`text-xs font-semibold ${available ? 'text-[#2F6B2F]' : 'text-danger'}`}>{available ? 'Bật' : 'Tạm hết'}</div><Button size="small" variant="secondary" className="mt-2">{available ? 'Tắt' : 'Mở'}</Button></div></div>)}</div><Button fullWidth variant="primary" className="mt-4">+ Thêm món vào chuỗi</Button></div>
      </PageContainer>
    </Page>
  )
}
