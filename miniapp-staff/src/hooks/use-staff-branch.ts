import { useStore } from 'zustand'

import { staffBranchStore, staffBranches } from '@/states/staff-branch.state'

export function useStaffBranch() {
  const branchId = useStore(staffBranchStore, (state) => state.branchId)
  return staffBranches.find((branch) => branch.id === branchId) ?? staffBranches[0]
}

export function useStaffBranchActions() {
  return useStore(staffBranchStore, (state) => state.actions)
}
