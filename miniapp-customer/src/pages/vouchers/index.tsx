import React, { useState } from 'react'
import { useLocation } from 'react-router-dom'
import { Page, useNavigate, useSnackbar } from 'zmp-ui'

import { PageContainer } from '@/components'
import { VoucherIcon } from '@/components/icons/brand-icons'
import { Routes } from '@/constants/routes'
import '@/css/mam-extra.css'
import './vouchers.css'

// Dữ liệu tạm, thay bằng API voucher của khách và B13 /api/rewards/redeem
const MINE = [
  { code: 'GIAM15K', title: 'Giảm 15.000đ tiền hàng', note: 'Có hiệu lực đến 31/12/2026' },
  { code: 'QUAYLAI', title: 'Ưu đãi khách hàng thân thiết', note: 'Có thời hạn' },
]
const REWARDS = [
  { code: 'GIAM10K', title: 'Voucher 10.000đ', cost: 100 },
  { code: 'GIAM30K', title: 'Voucher 30.000đ', cost: 280 },
  { code: 'GIAM50K', title: 'Voucher 50.000đ', cost: 450 },
]

const Ticket = ({ code, title, note, action, disabled, onClick }: { code: string; title: string; note: string; action: string; disabled?: boolean; onClick: () => void }) => (
  <div className="mam-ticket">
    <div className="mam-stub">
      <VoucherIcon />
    </div>
    <div className="mam-ticket-body">
      <b>{code}</b>
      <span>{title}</span>
      <small>{note}</small>
    </div>
    <button disabled={disabled} onClick={onClick}>
      {action}
    </button>
  </div>
)

export default function VouchersPage() {
  const navigate = useNavigate()
  const { openSnackbar } = useSnackbar()
  const redeem = new URLSearchParams(useLocation().search).get('tab') === 'redeem'
  const [points, setPoints] = useState(320)
  const go = (tab: string) => navigate(`/vouchers?tab=${tab}`, { animate: false, replace: true })

  return (
    <Page className="mam-orders">
      <PageContainer withBottomNav noInsetTop>
        <header className="mam-top">
          <button aria-label="Quay lại" onClick={() => navigate(-1)}>
            ‹
          </button>
          <b>Voucher của tôi</b>
        </header>

        <div className="mam-list">
          <nav className="mam-tabs">
            <button className={redeem ? '' : 'on'} onClick={() => go('mine')}>
              Của tôi
            </button>
            <button className={redeem ? 'on' : ''} onClick={() => go('redeem')}>
              Đổi điểm
            </button>
          </nav>

          <div className="mam-points">
            <span>{redeem ? 'Điểm của bạn' : 'Voucher đang có'}</span>
            <strong>{redeem ? `${points} điểm` : MINE.length}</strong>
            <small>Voucher chỉ áp dụng cho tiền hàng, không áp dụng cho phí giao.</small>
          </div>

          {redeem
            ? REWARDS.map((r) => (
                <Ticket
                  key={r.code}
                  code={r.code}
                  title={r.title}
                  note={points >= r.cost ? `${r.cost} điểm` : `${r.cost} điểm, còn thiếu ${r.cost - points}`}
                  action="Đổi"
                  disabled={points < r.cost}
                  onClick={() => {
                    setPoints((p) => p - r.cost)
                    openSnackbar({ text: `Đã đổi ${r.title} (thử nghiệm)`, type: 'success' })
                  }}
                />
              ))
            : MINE.map((v) => <Ticket key={v.code} {...v} action="Dùng" onClick={() => navigate(Routes.merchant.page())} />)}
        </div>
      </PageContainer>
    </Page>
  )
}