import React from 'react'
import { Header, Icon, Page, useNavigate } from 'zmp-ui'

import { PageContainer } from '@/components'
import { MerchantTabs } from '@/modules/merchants/components'

const branches = [
  ['Tây Hồ', 'Đang mở cửa', '0,8 km', '72 Xuân Diệu, Tây Hồ'],
  ['Ba Đình', 'Đang mở cửa', '2,4 km', '18 Liễu Giai, Ba Đình'],
  ['Cầu Giấy', 'Đã đóng cửa', '4,1 km', '25 Trần Thái Tông, Cầu Giấy'],
]

export default function BranchesPage() {
  const navigate = useNavigate()
  return (
    <Page className="coffee-page">
      <PageContainer withBottomNav>
        <Header title="Chọn chi nhánh" onBackClick={() => navigate('/')} />
        <div className="px-4 py-4">
          <div className="text-sm text-text-secondary mb-4">Sắp theo khoảng cách. Dữ liệu mẫu.</div>
          <div className="space-y-3">
            {branches.map(([name, status, distance, address]) => (
              <button key={name} className="coffee-card w-full p-4 text-left" onClick={() => navigate('/')}>
                <div className="flex items-start gap-3">
                  <div className="w-10 h-10 rounded-xl bg-[#FFF1D6] text-primary flex items-center justify-center"><Icon icon="zi-location-solid" size={20} /></div>
                  <div className="flex-1"><div className="font-bold text-base">{name}</div><div className="text-sm text-text-secondary mt-1">{address}</div><div className="flex gap-2 mt-3"><span className={status === 'Đang mở cửa' ? 'text-[#2F6B2F] text-xs font-semibold' : 'text-text-secondary text-xs font-semibold'}>{status}</span><span className="text-xs text-text-secondary">• {distance}</span></div></div>
                  <Icon icon="zi-chevron-right" size={18} className="text-text-secondary" />
                </div>
              </button>
            ))}
          </div>
        </div>
      </PageContainer>
      <MerchantTabs activeTab="menu" />
    </Page>
  )
}
