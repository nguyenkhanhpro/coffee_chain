import React from 'react'
import { Button, Icon, Page, useNavigate } from 'zmp-ui'

import { PageContainer, StaffBranchSwitcher } from '@/components'
import { useStaffBranch } from '@/modules/staff/use-staff-branch'

export default function StaffProfilePage() {
  const navigate = useNavigate()
  const branch = useStaffBranch()

  return (
    <Page className="coffee-page">
      <PageContainer withBottomNav>
        <div className="coffee-gradient-header px-4 pt-5 pb-8">
          <button aria-label="Quay lại" className="w-10 h-10 rounded-full bg-white text-primary flex items-center justify-center shadow-sm" onClick={() => navigate('/', { animate: false, replace: true })}><Icon icon="zi-arrow-left" size={22} /></button>
          <div className="flex flex-col items-center mt-2">
            <div className="w-24 h-24 rounded-full bg-white border-4 border-[#F8B850] text-primary flex items-center justify-center text-3xl font-bold shadow-lg">NV</div>
            <div className="text-xl font-bold mt-3">Nguyễn Văn A</div>
            <div className="text-sm text-white/80 mt-1">Nhân viên • Chi nhánh {branch.name}</div>
          </div>
        </div>
        <div className="px-4 py-4 space-y-3">
          <div className="coffee-card p-4"><div className="text-xs text-text-secondary">Ca làm hiện tại</div><div className="font-bold text-primary mt-1">08:00 — 17:00</div><div className="text-sm text-text-secondary mt-1">Đang trong ca</div></div>
          <div className="coffee-card overflow-hidden"><div className="px-4 py-3 border-b border-border font-bold">Tài khoản</div><div className="px-4 py-4 flex justify-between"><span>Số điện thoại</span><span className="text-text-secondary">0901 234 567</span></div><div className="px-4 py-4 border-t border-border flex justify-between"><span>Vai trò</span><span className="text-primary font-semibold">Nhân viên</span></div></div>
          <Button fullWidth variant="secondary" onClick={() => navigate('/owner')}>Xem giao diện Owner</Button>
          <div className="coffee-card p-4"><StaffBranchSwitcher inHeader={false} /></div>
        </div>
      </PageContainer>
    </Page>
  )
}
