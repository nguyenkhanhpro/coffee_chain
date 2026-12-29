import { create, useStore } from 'zustand'

export type StaffBranch = {
  id: string
  name: string
  address: string
}

export const staffBranches: StaffBranch[] = [
  { id: 'tay-ho', name: 'Tây Hồ', address: '19 Địa chỉ 1' },
  { id: 'ba-dinh', name: 'Ba Đình', address: '28 Địa chỉ 2' },
]

type StaffBranchStore = {
  branchId: string
  actions: { setBranchId: (branchId: string) => void }
}

const staffBranchStore = create<StaffBranchStore>((set) => ({
  branchId: staffBranches[0].id,
  actions: { setBranchId: (branchId) => set({ branchId }) },
}))

export function useStaffBranch() {
  const branchId = useStore(staffBranchStore, (state) => state.branchId)
  return staffBranches.find((branch) => branch.id === branchId) ?? staffBranches[0]
}

export function useStaffBranchActions() {
  return useStore(staffBranchStore, (state) => state.actions)
}
