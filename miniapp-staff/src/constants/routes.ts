export const Routes = {
  staff: {
    orders: () => `/`,
    menu: () => `/menu`,
    promotions: () => `/promotions`,
    stats: () => `/stats`,
  },
  owner: {
    dashboard: () => `/owner`,
    branches: () => `/owner/branches`,
    marketing: () => `/owner/marketing`,
    stats: () => `/owner/stats`,
    customers: () => `/owner/customers`,
    segments: () => `/owner/segments`,
    staff: () => `/owner/staff`,
  },
  merchant: {
    page: () => `/`,
    cart: () => `/orders?tab=cart`,
    orders: () => `/orders?tab=orders`,
    info: () => `/info`,
  },
}
