import React, { useState } from 'react'
import { Page, useNavigate } from 'zmp-ui'

import { PageContainer } from '@/components'
import { WalletIcon } from '@/components/icons/brand-icons'
import { Routes } from '@/constants/routes'
import '@/css/mam-extra.css'
import './wallet.css'

// Dữ liệu tạm, thay bằng ví và lịch sử giao dịch từ GET /api/me/loyalty
const HISTORY = [
  { id: 1, title: 'Hoàn đơn #A081', note: 'Khách hủy trong 3 phút', amount: 45000 },
  { id: 2, title: 'Thanh toán đơn #A097', note: 'Trừ từ ví', amount: -25000 },
]
const money = (n: number) => `${n.toLocaleString('vi-VN')}đ`
const FILTERS = ['Tất cả', 'Tiền hoàn', 'Đã dùng']

export default function WalletPage() {
  const navigate = useNavigate()
  const [filter, setFilter] = useState(0)
  const list = HISTORY.filter((h) => filter === 0 || (filter === 1 ? h.amount > 0 : h.amount < 0))

  return (
    <Page className="mam-orders">
      <PageContainer withBottomNav noInsetTop>
        <header className="mam-top">
          <button aria-label="Quay lại" onClick={() => navigate(-1)}>
            ‹
          </button>
          <b>Ví hoàn tiền</b>
        </header>

        <div className="mam-list mam-wallet">
          <div className="mam-balance">
            <span>Số dư hiện tại</span>
            <strong>{money(20000)}</strong>
            <small>Chỉ dùng cho đơn sau. Không nạp thêm, không rút ra.</small>
            <button onClick={() => navigate(Routes.merchant.page())}>Đặt món ngay</button>
          </div>

          <nav className="mam-tabs">
            {FILTERS.map((label, i) => (
              <button key={label} className={i === filter ? 'on' : ''} onClick={() => setFilter(i)}>
                {label}
              </button>
            ))}
          </nav>

          {list.map((h) => (
            <div key={h.id} className="mam-card">
              <b>{h.title}</b>
              <span>{h.note}</span>
              <em className={h.amount > 0 ? 'in' : ''}>
                {h.amount > 0 ? '+' : '−'}
                {money(Math.abs(h.amount))}
              </em>
            </div>
          ))}

          <div className="mam-rules">
            <i>
              <WalletIcon />
            </i>
            <b>Tiền vào ví khi nào?</b>
            <span>Khi bạn hủy đơn trong 3 phút sau thanh toán và quán chưa pha chế, hoặc khi chi nhánh không thực hiện được đơn.</span>
          </div>
        </div>
      </PageContainer>
    </Page>
  )
}