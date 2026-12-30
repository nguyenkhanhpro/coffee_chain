import React, { useState } from 'react'
import { Sheet } from 'zmp-ui'
import { create } from 'zustand'

import { Portal } from '@/components/portal'
import '@/modules/orders/components/mam-extra.css'

// Dữ liệu tạm, thay bằng GET /api/branches/nearby
const BRANCHES = [
  { id: 1, name: 'Tây Hồ', distance: '0,8 km', open: true },
  { id: 2, name: 'Ba Đình', distance: '2,4 km', open: true },
  { id: 3, name: 'Cầu Giấy', distance: '4,1 km', open: false },
]

export const useBranch = create<{ branchId: number; setBranch: (id: number) => void }>((set) => ({
  branchId: 1,
  setBranch: (branchId) => set({ branchId }),
}))

export function BranchPicker() {
  const { branchId, setBranch } = useBranch()
  const [open, setOpen] = useState(false)
  const current = BRANCHES.find((b) => b.id === branchId) ?? BRANCHES[0]

  return (
    <>
      <button className="mam-branch" onClick={() => setOpen(true)}>
        <b>Chi nhánh {current.name}</b>
        <span>Cách {current.distance}, đang mở cửa. Đổi chi nhánh</span>
      </button>
      <Portal>
        <Sheet autoHeight visible={open} onClose={() => setOpen(false)}>
          <div className="mam-list">
            <h3>Chọn chi nhánh</h3>
            {BRANCHES.map((b) => (
              <button
                key={b.id}
                disabled={!b.open}
                className={b.id === branchId ? 'mam-card on' : 'mam-card'}
                onClick={() => {
                  setBranch(b.id)
                  setOpen(false)
                }}
              >
                <b>{b.name}</b>
                <span>
                  {b.distance}, {b.open ? 'đang mở cửa' : 'đã đóng cửa'}
                </span>
              </button>
            ))}
          </div>
        </Sheet>
      </Portal>
    </>
  )
}