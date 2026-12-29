import React from 'react'
import { Button, Icon, Page, useNavigate } from 'zmp-ui'

import { PageContainer } from '@/components'

export default function AddressPage() {
  const navigate = useNavigate()
  return (
    <Page className="coffee-page">
      <PageContainer withBottomNav>
        <div className="coffee-gradient-header px-4 pt-4 pb-7 flex items-center justify-between">
          <div className="flex items-center gap-3"><div className="w-9 h-9 rounded-full bg-white text-primary flex items-center justify-center font-bold">☕</div><div className="font-bold text-lg">Địa chỉ giao</div></div>
          <div className="flex items-center gap-2"><button className="w-9 h-9 rounded-full bg-white text-primary font-bold" onClick={() => navigate('/info')}>•••</button><button className="w-9 h-9 rounded-full bg-white text-primary text-xl" onClick={() => navigate('/info')}>×</button></div>
        </div>
        <div className="px-4 py-4">
          <div className="coffee-section-title mb-3">Địa chỉ đã lưu</div>
          {[
            ['Nhà', 'Số nhà, đường, phường', true],
            ['Công ty', 'Số nhà, đường, phường', false],
          ].map(([label, address, primary]) => (
            <div key={String(label)} className="coffee-card p-4 mb-3 flex items-center gap-3">
              <div className="w-10 h-10 rounded-xl bg-[#FFF1D6] text-primary flex items-center justify-center"><Icon icon="zi-location-solid" size={20} /></div>
              <div className="flex-1"><div className="font-bold">{label} {primary && <span className="text-xs text-[#2F6B2F] ml-2">Mặc định</span>}</div><div className="text-sm text-text-secondary mt-1">{address}</div></div>
              {!primary && <Button size="small" variant="secondary">Sửa</Button>}
            </div>
          ))}
          <Button fullWidth variant="secondary" icon={<Icon icon="zi-plus" />}>Thêm địa chỉ</Button>
        </div>
      </PageContainer>
    </Page>
  )
}
