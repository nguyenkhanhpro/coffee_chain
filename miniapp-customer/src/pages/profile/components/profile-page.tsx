import React from 'react'
import { useNavigate } from 'zmp-ui'

import { BrandIconProps, OrderIcon, RankIcon, StoreIcon, VoucherIcon, WalletIcon } from '@/components/icons/brand-icons'
import { Routes } from '@/constants/routes'
import { useZaloUser } from '../../user-info'
import '@/css/mam-extra.css'
import './profile-page.css'

type Icon = (p: BrandIconProps) => JSX.Element

const quickLinks: [string, Icon, string][] = [
  ['Voucher', VoucherIcon, Routes.merchant.vouchers()],
  ['Đơn hàng', OrderIcon, Routes.merchant.orders()],
  ['Địa chỉ', StoreIcon, Routes.merchant.address()],
]

const Badge = ({ icon: I }: { icon: Icon }) => (
  <i className="mam-badge">
    <I />
  </i>
)

const Row = ({ icon, title, note, value, onClick }: { icon: Icon; title: string; note: string; value: string; onClick?: () => void }) => (
  <button className="mam-row" onClick={onClick}>
    <Badge icon={icon} />
    <span>
      <b>{title}</b>
      <small>{note}</small>
    </span>
    <em>{value}</em>
  </button>
)

// Dữ liệu tạm, thay bằng GET /api/me/loyalty
export function ProfilePage() {
  const navigate = useNavigate()
  const user = useZaloUser()

  return (
    <div className="mam-orders mam-profile">
      <header className="mam-top">
        <button className="mam-avatar" aria-label="Mở hồ sơ của tôi" onClick={() => navigate('/me')}>
          <img src={user.avatar} alt="" />
        </button>
        <b>Tài khoản</b>
      </header>

      <div className="mam-hero">
        <strong>Hạng Bạc, 320 điểm</strong>
        <span>Còn 180 điểm lên hạng Vàng</span>
        <div className="mam-progress">
          <div style={{ width: '64%' }} />
        </div>
      </div>

      <div className="mam-quick">
        {quickLinks.map(([label, icon, to]) => (
          <button key={label} onClick={() => navigate(to)}>
            <Badge icon={icon} />
            {label}
          </button>
        ))}
      </div>

      <Row icon={WalletIcon} title="Ví hoàn tiền" note="Chỉ dùng cho đơn sau" value="20.000đ" onClick={() => navigate('/wallet')} />

      <h2>Lịch sử giao dịch</h2>
      <Row icon={WalletIcon} title="Hoàn đơn #A081" note="Ví" value="+45.000đ" />
      <Row icon={RankIcon} title="Đơn #A097 hoàn tất" note="Điểm" value="+75" />
    </div>
  )
}