# Coffee Chain Backend API

Tài liệu được đối chiếu từ các controller, request DTO và response DTO hiện có trong backend.

## 1. Thông tin chung

- Base URL local: `http://localhost:8080`
- Prefix API: `/api`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Upload ảnh trả về URL dạng `/uploads/...`.
- `Instant`: ISO-8601 UTC; `LocalDate`: `yyyy-MM-dd`; `LocalTime`: `HH:mm`.

Gửi JWT cho API cần đăng nhập:

```http
Authorization: Bearer <accessToken>
```

Response thành công:

```json
{"status":200,"success":true,"message":"Thành công","data":{},"errors":null}
```

Response lỗi:

```json
{"status":400,"success":false,"message":"...","data":null,"errors":{"field":"..."}}
```

Role: `CUSTOMER`, `STAFF`, `MANAGER`, `OWNER`.

- Public: login, GET chi nhánh/sản phẩm/category/option group/membership tier/menu và các API search tương ứng.
- Login: API `/me`, recommendation cá nhân, tạo đơn khách.
- STAFF+: quản lý đơn; sửa menu trong chi nhánh được phân công.
- MANAGER+: user, role, wallet/points của user, thống kê.
- OWNER: CRUD chi nhánh/sản phẩm/category/option group/membership tier/voucher và API admin.

API phân trang nhận `page` bắt đầu từ `0`, `size` mặc định `20`, tối đa `100`. Các search dùng filter trong JSON body, page/size trên query. `data` là `PagedModel` với `content` và metadata `page`.

## 2. Auth

| Method | Endpoint | Quyền | Body |
|---|---|---|---|
| POST | `/api/auth/login` | Public | `{ "phone": "0901234567", "password": "password123" }` |
| POST | `/api/auth/zalo-login` | Public | `{ "accessToken": "...", "phoneCode": "..." }` |
| PUT | `/api/auth/password` | Login | `{ "currentPassword": "...", "newPassword": "..." }` |

Login response `data`: `{accessToken, tokenType, expiresIn, user}`. `user` gồm `{id, phone, fullName, role, branchId, tier, active}`.

## 3. Chi nhánh và thực đơn

| Method | Endpoint | Quyền | Ghi chú |
|---|---|---|---|
| GET | `/api/branches` | Public | Pageable: `page,size,sort` |
| GET | `/api/branches/{id}` | Public | — |
| GET | `/api/branches/nearby?lat=10.77&lng=106.69&limit=5` | Public | limit 1–50 |
| POST | `/api/branches/search?page=0&size=20` | Public | body `BranchSearchRequest` |
| POST | `/api/branches` | OWNER | `multipart/form-data` |
| PUT | `/api/branches/{id}` | OWNER | multipart, thêm `removeImage` |
| DELETE | `/api/branches/{id}` | OWNER | — |
| GET | `/api/branches/{branchId}/menu` | Public | `includeUnavailable=false`; true cần quyền tại chi nhánh |
| PUT | `/api/branches/{branchId}/products/{productId}` | STAFF+ | body `BranchProductRequest` |

`BranchRequest` multipart: `name`, `address`, `phone`, `latitude`, `longitude`, `openTime`, `closeTime`, file `image` optional. `BranchSearchRequest`: `searchText`, `openAt`, `lat`, `lng`, `radiusKm`, `sortBy=id|name|createdAt`, `direction=asc|desc`.

```json
{"available":true,"soldOut":false,"priceOverride":45000}
```

Menu response: `branchId`, `branchName`, `categories[]`; category có `id,name,products[]`; product menu có `productId,name,description,imageUrl,basePrice,priceOverride,price,available,soldOut`.

## 4. Category, option group, product

### Category

| Method | Endpoint | Quyền | Body/query |
|---|---|---|---|
| GET | `/api/categories` | Public | — |
| GET | `/api/categories/{id}` | Public | — |
| POST | `/api/categories/search?page=0&size=20` | Public | `searchText`, `sortBy=id|name|createdAt`, `direction` |
| POST/PUT/DELETE | `/api/categories[/\{id\}]` | OWNER | `{ "name": "Cà phê" }` cho POST/PUT |

### Option group

| Method | Endpoint | Quyền | Body/query |
|---|---|---|---|
| GET | `/api/option-groups` | Public | — |
| GET | `/api/option-groups/{id}` | Public | — |
| POST | `/api/option-groups/search?page=0&size=20` | Public | `searchText`, `required`, `sortBy=id|name`, `direction` |
| POST/PUT/DELETE | `/api/option-groups[/\{id\}]` | OWNER | `OptionGroupRequest` cho POST/PUT |

```json
{"name":"Size","required":true,"maxChoices":1,"options":[{"id":null,"name":"M","extraPrice":0},{"id":null,"name":"L","extraPrice":10000}]}
```

### Product

| Method | Endpoint | Quyền | Ghi chú |
|---|---|---|---|
| GET | `/api/products` | Public | Pageable |
| GET | `/api/products/{id}` | Public | — |
| POST | `/api/products/search?page=0&size=20` | Public | body: `searchText,categoryId,minPrice,maxPrice,sortBy=id|name|basePrice|createdAt,direction` |
| POST | `/api/products` | OWNER | multipart |
| PUT | `/api/products/{id}` | OWNER | multipart + `removeImage` |
| DELETE | `/api/products/{id}` | OWNER | — |

Product multipart fields: `name`, `categoryId`, `description`, `basePrice`, `optionGroupIds`, file `image` optional. Product list: `id,name,description,basePrice,imageUrl,categoryId,categoryName`; detail thêm `active,optionGroups:[{id,name}]`.

## 5. Địa chỉ, membership, điểm và ví

| Method | Endpoint | Quyền | Body/query |
|---|---|---|---|
| GET/POST | `/api/me/addresses` | Login | POST `AddressRequest` |
| GET/PUT/DELETE | `/api/me/addresses/{id}` | Login | PUT `AddressRequest` |
| PUT | `/api/me/addresses/{id}/default` | Login | — |
| GET | `/api/me/membership` | Login | — |
| GET | `/api/membership-tiers` | Public | — |
| GET | `/api/membership-tiers/{id}` | Public | — |
| POST/PUT/DELETE | `/api/membership-tiers[/\{id\}]` | OWNER | `MembershipTierRequest` |
| GET | `/api/me/points` | Login | — |
| POST | `/api/me/points/transactions/search?page=0&size=20` | Login | filter points |
| GET | `/api/me/wallet` | Login | — |
| POST | `/api/me/wallet/transactions/search?page=0&size=20&sort=createdAt,desc` | Login | filter wallet |
| GET | `/api/users/{userId}/wallet` | MANAGER+ | xem ví khách hàng |
| GET | `/api/users/{userId}/points` | MANAGER+ | xem điểm khách hàng |
| POST | `/api/users/{userId}/points/transactions/search?page=0&size=20` | MANAGER+ | filter points |
| GET | `/api/me/loyalty?limit=10` | Login | limit tối đa 50 |

```json
{"recipientName":"Nguyễn Văn A","phone":"0901234567","addressLine":"123 Nguyễn Huệ","latitude":10.77,"longitude":106.70,"makeDefault":true}
```

Point filter: `type=EARN|REDEEM|REVERT`, `fromDate`, `toDate`, `sortBy=id|createdAt|points`, `direction`. Wallet filter: `type` theo `WalletTransactionType`, `fromDate`, `toDate`.

## 6. Voucher

### Khách hàng

| Method | Endpoint | Body/query |
|---|---|---|
| GET | `/api/me/vouchers/redeemable` | — |
| POST | `/api/me/vouchers/redeem` | `{ "voucherId": 1 }` |
| POST | `/api/me/vouchers/search?page=0&size=20` | `status=UNUSED|USED|EXPIRED`, `sortBy=id|issuedAt|usedAt`, `direction` |
| GET | `/api/me/vouchers/{id}` | — |
| POST | `/api/me/vouchers/{id}/preview` | `{ "orderAmount": 100000 }` |

### Quản trị

| Method | Endpoint | Quyền | Body/query |
|---|---|---|---|
| POST/PUT/DELETE | `/api/vouchers[/\{id\}]` | OWNER | `VoucherRequest` cho POST/PUT |
| POST | `/api/vouchers/{id}/issue` | OWNER | `{ "userIds": [1,2,3] }` |
| GET | `/api/vouchers/{id}` | MANAGER+ | — |
| POST | `/api/vouchers/search?page=0&size=20` | MANAGER+ | filter voucher |

`VoucherRequest`: `code`, `discountType=PERCENT|FIXED`, `discountValue`, `minOrderValue`, `maxDiscount`, `minTierId`, `redeemPoints`, `maxUses`, `startAt`, `endAt`, `active`. Response voucher có thêm `usedCount,remaining,state`.

## 7. Đơn hàng và thanh toán

| Method | Endpoint | Quyền | Body |
|---|---|---|---|
| POST | `/api/me/orders/quote` | Login | `CreateOrderRequest` |
| POST | `/api/me/orders` | Login | `CreateOrderRequest` |
| GET | `/api/me/orders/{id}` | Login | — |
| POST | `/api/me/orders/search?page=0&size=20` | Login | `MyOrderSearchRequest` |
| POST | `/api/me/orders/{id}/payment-info` | Login | — |
| POST | `/api/me/orders/{id}/cancel` | Login | — |
| POST | `/api/me/orders/{id}/reorder` | Login | — |
| POST | `/api/orders` | STAFF+ | `CreateOrderRequest` |
| GET | `/api/orders/{id}` | STAFF+ | — |
| POST | `/api/orders/search?page=0&size=20` | STAFF+ | `StaffOrderSearchRequest` |
| POST | `/api/orders/{id}/status` | STAFF+ | `{ "status": "CONFIRMED" }` |

`CreateOrderRequest`:

```json
{"branchId":1,"fulfillmentType":"PICKUP","addressId":null,"items":[{"productId":10,"quantity":2,"optionIds":[3,8],"note":"Ít đá"}],"userVoucherId":null,"useWallet":false,"customerPhone":null}
```

`fulfillmentType`: `PICKUP|DELIVERY`; DELIVERY cần `addressId`. Item: `productId`, `quantity` 1–99, `optionIds`, `note`.

Order status: `PENDING_PAYMENT|PLACED|CONFIRMED|PREPARING|READY|DELIVERING|COMPLETED|CANCELLED|UNFULFILLABLE`. Search của khách thêm `fromDate,toDate,sortBy=id|createdAt|subtotal,direction`; search staff thêm `branchId,userId,fulfillmentType`.

Order response: `id,userId,branchId,fulfillmentType,addressId,status,subtotal,shippingFee,voucherDiscount,walletUsed,payableAmount,userVoucherId,createdAt,paidAt,completedAt,cancelledAt,lines`. Line: `productId,productName,quantity,unitPrice,note,options,lineTotal`; option: `optionId,name,extraPrice`.

`POST /api/me/orders/{id}/payment-info` trả `{amount,desc,item,extradata,mac}` để tích hợp ZaloPay. Callback ZaloPay: `POST /api/payments/zalo/callback` (không dùng JWT).

## 8. Recommendation

| Method | Endpoint | Quyền | Query |
|---|---|---|---|
| GET | `/api/recommendations/for-you` | Login | `branchId`, `limit` mặc định 10 |
| GET | `/api/recommendations/together` | Public/login | `branchId`, `productIds`, `limit` mặc định 5 |

Ví dụ: `/api/recommendations/together?branchId=1&productIds=10&productIds=12&limit=5`. Response: `{strategy,items:[{productId,name,categoryId,basePrice,price,score,reason}]}`.

## 9. User và role

| Method | Endpoint | Quyền | Body/query |
|---|---|---|---|
| GET/PUT | `/api/users/me` | Login | PUT `{fullName,phone}` |
| POST | `/api/users/search?page=0&size=20` | MANAGER+ | `searchText,role,branchId,active,sortBy=id|fullName|createdAt,direction` |
| GET/PUT/DELETE | `/api/users/{id}` | MANAGER+ | PUT `UpdateUserRequest` |
| POST | `/api/users` | MANAGER+ | `phone,password,fullName,role=STAFF|MANAGER|OWNER,branchId` |
| POST | `/api/users/{id}/restore` | MANAGER+ | — |
| GET | `/api/roles` | MANAGER+ | — |

User response: `{id,phone,fullName,role,branchId,tier,active}`.

## 10. Admin dashboard, audit, segmentation, campaign

| Method | Endpoint | Quyền | Query/body |
|---|---|---|---|
| GET | `/api/admin/stats/revenue` | MANAGER+ | bắt buộc `from,to`; tùy chọn `branchId,groupBy` |
| GET | `/api/admin/stats/top-products` | MANAGER+ | `from,to,branchId,limit,sortBy` |
| GET | `/api/admin/stats/voucher-effectiveness` | OWNER | `from,to` |
| GET | `/api/admin/audit-logs` | OWNER | `entityType,entityId,actorId,action,from,to,page,size` |
| GET | `/api/admin/segments` | OWNER | `runId` optional |
| POST | `/api/admin/segments/run` | OWNER | — |
| GET | `/api/admin/segments/{groupId}/customers` | OWNER | `runId,page,size` |
| POST | `/api/admin/campaigns` | OWNER | `{name,segmentGroupId,voucherId,runId}` |
| GET | `/api/admin/campaigns` | OWNER | — |

Revenue response gồm `from,to,groupBy,branchId,totals,series,byBranch`; money là số nguyên VND. Top product: `{productId,name,quantity,revenue}`. Campaign response gồm audience/issued hoặc issued/used tùy endpoint.

## 11. API dev/mock

Chỉ có khi `app.zalo.mock-enabled=true`; không gọi từ FE production.

| Method | Endpoint | Quyền | Mục đích |
|---|---|---|---|
| POST | `/api/dev/orders/expire-pending?olderThanMinutes=0` | OWNER | expire đơn pending |
| POST | `/api/dev/orders/{id}/simulate-payment` | OWNER | `{success,transId}` |
| POST | `/api/dev/orders/{id}/backdate-payment?minutes=4` | OWNER | test timeout |
| POST | `/api/dev/orders/{id}/backdate-completion?days=40` | OWNER | test loyalty/report |

## 12. Enum chính

```text
Role: CUSTOMER, STAFF, MANAGER, OWNER
FulfillmentType: PICKUP, DELIVERY
OrderStatus: PENDING_PAYMENT, PLACED, CONFIRMED, PREPARING, READY, DELIVERING, COMPLETED, CANCELLED, UNFULFILLABLE
DiscountType: PERCENT, FIXED
VoucherState: UPCOMING, RUNNING, ENDED
UserVoucherStatus: UNUSED, USED, EXPIRED
PointTransactionType: EARN, REDEEM, REVERT
```

## 13. Mã lỗi FE cần xử lý

- `401`: thiếu/sai/hết hạn token.
- `403`: không đủ role hoặc sai chi nhánh.
- `404`: không tìm thấy tài nguyên.
- `409`: xung đột nghiệp vụ, ví dụ mã voucher/số điện thoại trùng.
- `400`: validation hoặc nghiệp vụ không hợp lệ; ưu tiên hiển thị `errors[field]`, nếu không có dùng `message`.
