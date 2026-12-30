import React from 'react'
import { Page } from 'zmp-ui'

import { PageContainer } from '@/components'
import { MerchantLayout, MerchantMenuPage } from '@/modules/merchants/components'

export default function MerchantRootPage() {
  return (
    <MerchantLayout>
      <Page restoreScroll>
       <PageContainer withBottomNav noInsetTop>
        <MerchantMenuPage />
      </PageContainer>
      </Page>
    </MerchantLayout>
  )
}
