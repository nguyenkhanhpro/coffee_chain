import React from 'react'
import { Page } from 'zmp-ui'

import { PageContainer } from '@/components'
import { MerchantLayout } from '@/components/merchant-layout'
import { OrdersPage } from '@/modules/orders/components'

export default function MerchantOrdersPage() {
  return (
    <MerchantLayout>
      <Page restoreScroll >
        <PageContainer withBottomNav noInsetTop>
          <OrdersPage />
        </PageContainer>
      </Page>
    </MerchantLayout>
  )
}
