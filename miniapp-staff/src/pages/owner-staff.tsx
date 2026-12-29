import React, { useState } from 'react'
import { Button, Page } from 'zmp-ui'

import { PageContainer } from '@/components'

const staffByBranch: Record<string, string[]> = { 'Tây Hồ': ['Nguyễn Văn A', 'Trần Minh Đức'], 'Ba Đình': ['Lê Thu Hà', 'Phạm Quốc Bảo'], 'Cầu Giấy': ['Đỗ Ngọc Mai'] }

export default function OwnerStaffPage() {
  const [branch, setBranch] = useState('Tây Hồ')
  return <Page className="coffee-page"><PageContainer withBottomNav>
    <div className="coffee-gradient-header px-4 pt-5 pb-8"><div className="text-xs text-white/75">Quản trị toàn chuỗi</div><div className="text-2xl font-bold mt-1">Nhân viên</div><div className="text-sm text-white/80 mt-2">Quản lý nhân sự theo chi nhánh</div></div>
    <div className="px-4 pt-4 pb-5"><div className="flex gap-2 overflow-x-auto hide-scrollbar mb-4">{Object.keys(staffByBranch).map((item) => <button key={item} onClick={() => setBranch(item)} className={`shrink-0 px-4 py-2 rounded-full text-sm font-semibold border ${branch === item ? 'bg-primary text-white border-primary' : 'bg-background text-text-secondary border-border'}`}>{item}</button>)}</div><div className="space-y-3">{staffByBranch[branch].map((name, index) => <div key={name} className="coffee-card p-4 flex items-center gap-3"><div className="w-11 h-11 rounded-full bg-[#FFF1D6] text-primary flex items-center justify-center font-bold">NV</div><div className="flex-1"><div className="font-bold text-primary">{name}</div><div className="text-xs text-text-secondary mt-1">Nhân viên • {index === 0 ? 'Đang trong ca' : 'Ngoài ca'}</div></div><button className="text-primary text-sm font-semibold">Sửa</button></div>)}<Button fullWidth variant="primary">+ Thêm nhân viên</Button></div></div>
  </PageContainer></Page>
}
