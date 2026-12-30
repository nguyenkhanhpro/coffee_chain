import React from 'react'
import { Page } from 'zmp-ui'

import { PageContainer } from '@/components'
import { MerchantLayout } from '@/components/merchant-layout'
import { ProfilePage } from './components/profile-page'

export default function MerchantInfoPage() {
  return (
    <MerchantLayout>
      <Page restoreScroll className="bg-background">
        <PageContainer withBottomNav noInsetTop>
          <ProfilePage />
        </PageContainer>
      </Page>
    </MerchantLayout>
  )
}
