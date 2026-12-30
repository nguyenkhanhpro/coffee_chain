import { create } from 'zustand'
import type { StaffBranch } from '@/types/staff'

export const staffBranches: StaffBranch[] = [
  { id: 'tay-ho', name: 'Tây Hồ', address: '19 Địa chỉ 1' },
  { id: 'ba-dinh', name: 'Ba Đình', address: '28 Địa chỉ 2' },
]

type StaffBranchStore = {
  branchId: string
  actions: { setBranchId: (branchId: string) => void }
}

export const staffBranchStore = create<StaffBranchStore>((set) => ({
  branchId: staffBranches[0].id,
  actions: { setBranchId: (branchId) => set({ branchId }) },
}))
