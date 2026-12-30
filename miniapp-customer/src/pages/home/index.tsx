import React from 'react'
import { Page } from 'zmp-ui'

import { PageContainer } from '@/components'
import { MerchantLayout } from '@/components/merchant-layout'
import { HomePage } from './components/home-page'

export default function MerchantRootPage() {
  return (
    <MerchantLayout>
      <Page restoreScroll>
       <PageContainer withBottomNav noInsetTop>
        <HomePage />
      </PageContainer>
      </Page>
    </MerchantLayout>
  )
}
