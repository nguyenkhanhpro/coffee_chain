import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import React, { Suspense } from 'react'
import { Route } from 'react-router-dom'
import { AnimationRoutes, App, SnackbarProvider, ZMPRouter } from 'zmp-ui'

import { RootProvider } from './components'
import { MerchantTabs } from './modules/merchants/components'
import StaffMenuPage from './pages/staff-menu'
import StaffOrdersPage from './pages/staff-orders'
import StaffPromotionsPage from './pages/staff-promotions'
import StaffStatsPage from './pages/staff-stats'
import StaffProfilePage from './pages/staff-profile'
import OwnerDashboardPage from './pages/owner-dashboard'
import OwnerBranchesPage from './pages/owner-branches'
import OwnerMarketingPage from './pages/owner-marketing'
import OwnerStatsPage from './pages/owner-stats'
import OwnerProfilePage from './pages/owner-profile'
import OwnerCustomersPage from './pages/owner-customers'
import OwnerSegmentsPage from './pages/owner-segments'
import OwnerStaffPage from './pages/owner-staff'

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: 2,
    },
  },
})

const MyApp = () => {
  return (
    <App>
      <Suspense>
        <QueryClientProvider client={queryClient}>
          <SnackbarProvider>
            <RootProvider>
              <ZMPRouter>
                <AnimationRoutes>
                  <Route path="/" element={<StaffOrdersPage />} />
                  <Route path="/menu" element={<StaffMenuPage />} />
                  <Route path="/promotions" element={<StaffPromotionsPage />} />
                  <Route path="/stats" element={<StaffStatsPage />} />
                  <Route path="/profile" element={<StaffProfilePage />} />
                  <Route path="/owner" element={<OwnerDashboardPage />} />
                  <Route path="/owner/branches" element={<OwnerBranchesPage />} />
                  <Route path="/owner/marketing" element={<OwnerMarketingPage />} />
                  <Route path="/owner/stats" element={<OwnerStatsPage />} />
                  <Route path="/owner/profile" element={<OwnerProfilePage />} />
                  <Route path="/owner/customers" element={<OwnerCustomersPage />} />
                  <Route path="/owner/segments" element={<OwnerSegmentsPage />} />
                  <Route path="/owner/staff" element={<OwnerStaffPage />} />
                </AnimationRoutes>
                <MerchantTabs activeTab="orders" />
              </ZMPRouter>
            </RootProvider>
          </SnackbarProvider>
        </QueryClientProvider>
      </Suspense>
    </App>
  )
}
export default MyApp
