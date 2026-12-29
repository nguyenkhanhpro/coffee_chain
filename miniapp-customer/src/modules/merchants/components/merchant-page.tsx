import React from 'react'
import { Icon, Text, useNavigate } from 'zmp-ui'

import { Routes } from '@/constants/routes'

const quickLinks = [
  ['Voucher', '🎟️', 'voucher', Routes.merchant.vouchers()],
  ['Đơn hàng', '▣', 'orders', Routes.merchant.orders()],
  ['Địa chỉ', '⌖', 'address', Routes.merchant.address()],
]

export function MerchantPage() {
  const navigate = useNavigate()

  return (
    <div className="coffee-page min-h-screen pb-5">
      <div className="coffee-gradient-header px-4 pt-6 pb-8 rounded-b-[28px]">
        <div className="flex items-center justify-between">
          <div>
            <div className="text-sm text-white/70">Tài khoản</div>
            <div className="text-2xl font-bold mt-1">Nguyễn Văn A</div>
            <div className="text-sm text-white/80 mt-1">Thành viên Coffee Chain</div>
          </div>
          <div className="w-14 h-14 rounded-full bg-[#F8B850] text-primary flex items-center justify-center text-xl font-bold">A</div>
        </div>
        <div className="mt-5 rounded-2xl bg-white/12 border border-white/20 px-4 py-3 flex items-center justify-between">
          <div><div className="text-xs text-white/70">Hạng hiện tại</div><div className="font-bold mt-1">Hạng Bạc</div></div>
          <div className="text-right"><div className="text-xs text-white/70">Điểm tích lũy</div><div className="font-bold mt-1">320 điểm</div></div>
        </div>
      </div>

      <div className="px-4 -mt-4">
        <div className="coffee-card p-4">
          <div className="flex items-center justify-between">
            <div><div className="text-xs text-text-secondary">Tiến độ lên hạng Vàng</div><div className="font-bold text-primary mt-1">Còn 180 điểm</div></div>
            <Icon icon="zi-star-solid" size={24} className="text-[#F8B850]" />
          </div>
          <div className="h-2 bg-[#FFF1D6] rounded-full mt-3 overflow-hidden"><div className="h-full w-[64%] bg-[#F8B850] rounded-full" /></div>
        </div>

        <div className="grid grid-cols-3 gap-2 mt-4">
          {quickLinks.map(([label, icon, key, route]) => (
            <button key={key} className="coffee-card py-3 flex flex-col items-center gap-2 text-primary" onClick={() => navigate(route)}>
              <span className="text-lg">{icon}</span><span className="text-xs font-semibold">{label}</span>
            </button>
          ))}
        </div>

        <div className="coffee-card mt-4 overflow-hidden">
          <div className="px-4 py-3 border-b border-border font-bold">Ví hoàn tiền</div>
          <div className="px-4 py-4 flex items-center justify-between"><div><Text size="small" className="text-text-secondary">Chỉ dùng cho đơn sau</Text><div className="text-xl font-bold text-[#52200A] mt-1">20.000đ</div></div><span className="text-2xl text-primary font-bold">₫</span></div>
        </div>

        <div className="coffee-card mt-4 overflow-hidden">
          <div className="px-4 py-3 border-b border-border font-bold">Lịch sử giao dịch</div>
          <div className="px-4 py-3 flex items-center justify-between border-b border-border"><div><div className="font-medium">Hoàn đơn #A081</div><div className="text-xs text-text-secondary mt-1">Ví</div></div><div className="text-[#2F6B2F] font-bold">+45.000đ</div></div>
          <div className="px-4 py-3 flex items-center justify-between"><div><div className="font-medium">Đơn #A097 hoàn tất</div><div className="text-xs text-text-secondary mt-1">Điểm</div></div><div className="text-[#2F6B2F] font-bold">+75</div></div>
        </div>
      </div>
    </div>
  )
}
