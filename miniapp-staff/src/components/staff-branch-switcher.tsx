import React, { useState } from 'react'

import { staffBranches, useStaffBranch, useStaffBranchActions } from '@/modules/staff/use-staff-branch'

export function StaffBranchSwitcher({ inHeader = true }: { inHeader?: boolean }) {
  const [open, setOpen] = useState(false)
  const branch = useStaffBranch()
  const { setBranchId } = useStaffBranchActions()

  return (
    <div className="relative">
      <button
        type="button"
        className={`text-left appearance-none border-0 shadow-none rounded-none p-0 m-0 bg-transparent ${inHeader ? 'text-white' : 'text-primary w-full'}`}
        onClick={() => setOpen((value) => !value)}
        aria-expanded={open}
        aria-label="Chọn chi nhánh đang làm việc"
      >
        <div className={`text-xs ${inHeader ? 'text-white/75' : 'text-text-secondary'}`}>Chi nhánh đang trực</div>
        <div className={`${inHeader ? 'text-2xl' : 'text-base'} font-bold mt-1 flex items-center gap-2`}>
          <span>Đơn tại {branch.name}</span><span className="text-base">⌄</span>
        </div>
      </button>
      {open && (
        <div className="absolute z-20 left-0 right-0 mt-3 coffee-card p-2 bg-white shadow-xl min-w-[220px]">
          <div className="px-3 py-2 text-xs text-text-secondary">Chuyển chi nhánh</div>
          {staffBranches.map((item) => (
            <button
              type="button"
              key={item.id}
              className="w-full text-left px-3 py-3 rounded-xl flex items-center justify-between bg-transparent border-0 shadow-none"
              onClick={() => { setBranchId(item.id); setOpen(false) }}
            >
              <span><span className="block font-semibold">{item.name}</span><span className="block text-xs text-text-secondary mt-1">{item.address}</span></span>
              {item.id === branch.id && <span className="text-primary font-bold">✓</span>}
            </button>
          ))}
        </div>
      )}
    </div>
  )
}
