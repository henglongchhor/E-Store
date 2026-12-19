# E-Store backend API

All routes use the `/api/v1` prefix and JSON responses use the common `ApiResponse` envelope unless the route returns a PDF. Authenticated requests use `Authorization: Bearer <accessToken>`.

## Local configuration

Authentication is disabled by default for local development (`ESTORE_SECURITY_ENABLED=false`). In this mode, **all API routes are public**, including admin routes; use only on a trusted local machine and never expose this instance to a network or deploy it. Customer-specific cart, address, and order routes still need an authenticated user identity, so those workflows are unavailable until authentication is enabled.

Configure the PostgreSQL settings already used by `application.yml`, plus:

- `ESTORE_SECURITY_ENABLED=true` to enable JWT authentication and ADMIN role checks.
- `JWT_SECRET`: required only when security is enabled; Base64-encoded random key of at least 32 bytes.
- `JWT_EXPIRATION_SECONDS`: token lifetime; defaults to `3600`.
- `PAYMENT_QR_CODE_URL`: optional merchant QR image/data URL. `BANK_QR` checkout is rejected until configured.

Registration creates customers only. After registering the first administrator, grant the `ADMIN` role out-of-band; the application does not expose a public role-assignment API. For example, after the application has initialized the role rows:

```sql
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM users u
JOIN roles r ON r.name = 'ADMIN'
WHERE lower(u.email) = lower('admin@example.com')
ON CONFLICT DO NOTHING;
```

## Customer checkout and order tracking

1. `POST /users/register` with `fullName`, `email`, `password` and optional `phone`.
2. `POST /auth/login` with `email` and `password`; use the returned bearer token.
3. `POST /addresses` to save a delivery address; `GET /addresses/me` lists the signed-in customer's addresses.
4. `POST /cart/items` with `{ "variantId": 1, "quantity": 2 }`; use `GET /cart/me`, `PATCH /cart/items/{variantId}?quantity=3`, and `DELETE /cart/items/{variantId}` to manage the cart.
5. `POST /orders/checkout` with `{ "addressId": 1, "paymentMethod": "CASH_ON_DELIVERY" }` or `"BANK_QR"`. Optionally include `"promotionCode": "SAVE10"`. Checkout validates ownership and availability, locks inventory, applies the validated promotion discount, decrements stock transactionally, creates an order/payment/status-history record, and empties the cart.
6. `GET /orders/me?page=0&size=20`, `GET /orders/me/{orderId}`, and `POST /orders/me/{orderId}/cancel` provide tracking and cancellation. Order lists are paginated (maximum 100 per page). Cancellation is only allowed before shipment and restores stock.

Orders move through `PENDING -> CONFIRMED -> PROCESSING -> SHIPPED -> DELIVERED`; administrators may cancel before delivery. Bank QR payments need external settlement verification; an administrator records the verified transaction with `PATCH /admin/payments/{orderId}/confirm` and `{ "transactionId": "..." }` before confirming that order. This endpoint is a manual confirmation, not a payment-provider webhook.

Prices and reports currently use USD. QR checkout only returns the configured merchant QR URL; there is no bank/provider API integration, automatic exchange-rate conversion, or automatic payment callback yet.

## Returns, warranties, and notifications

- Customers create return requests with `POST /returns`, e.g. `{ "orderId": 1, "reason": "Damaged", "items": [{ "orderItemId": 3, "quantity": 1 }] }`. Requests are limited to delivered orders and remaining quantities. Track them at `GET /returns/me`; staff (`ADMIN`, `STAFF`, or `CASHIER`) review them through `GET /returns` and `PATCH /returns/{id}/decision?approve=true|false`.
- An approved return is not automatically paid. Staff manually record the refund with `PATCH /returns/{id}/refund-paid`; there is no payment-gateway refund integration. The API records the refund amount, reviewer notes, status, and paid timestamp.
- A warranty unit record is created per sold unit for each order item (including a serial assignment slot). Warranty coverage activates when an order is marked delivered. Customers can view `GET /warranties/me`, look up their serial with `GET /warranties/me/serial/{serial}`, and submit eligible claims with `POST /warranties/me/{id}/claim`. Staff assign the manufacturer serial via `PATCH /warranties/admin/{id}/serial` and review claims through `PATCH /warranties/admin/{id}/claim-decision?approve=true|false`.
- In-app notifications are stored in the database: `GET /notifications/me` and `PATCH /notifications/me/{id}/read`. Customers only see their own notifications; there is no email or push provider.

## Promotions, users, and audit history

- Promotions can be browsed with `GET /promotions/active`, checked with `GET /promotions/validate?code=SAVE10&subtotal=100.00`, and managed by administrators with `GET/POST /promotions`, `GET/PUT/DELETE /promotions/{id}`, and `PATCH /promotions/{id}/active?active=true|false`. Configure percentage (`PERCENTAGE`) or fixed (`FIXED`) discounts, minimum spend, optional discount cap, usage limit, and start/end times. Promotion usage is incremented only when a checkout succeeds. Used promotions cannot be deleted; deactivate them instead.
- Customer self-registration remains customer-only. Administrators manage accounts at `GET/POST /users/admin`, `GET /users/admin/{id}`, and `PATCH /users/admin/{id}`. Managed account creation accepts a nested `user` registration object and role names (`ADMIN`, `STAFF`, `CASHIER`, `CUSTOMER`); role changes and account status updates are administrator-only.
- Selected business actions (orders, return/warranty workflows, promotions, and managed users) create database audit entries. Administrators can review the paginated history at `GET /admin/audit-logs`.

## Admin inventory and reporting

All of these routes require `ADMIN`.

- Inventory: `GET /inventory`, `GET /inventory/low-stock`, `GET /inventory/variants/{variantId}`, `PATCH /inventory/variants/{variantId}/threshold`, `GET /inventory/adjustments`, and `POST /inventory/adjustments`.
- Adjustment body: `{ "variantId": 1, "quantity": 5, "type": "INCREASE", "reason": "Cycle count" }`. Types are `INCREASE`, `DECREASE`, and `SET` (SET accepts zero).
- Suppliers: `GET/POST /suppliers`, `GET/PATCH/DELETE /suppliers/{id}`. Delete deactivates the supplier.
- Receiving stock: `POST /purchases/receive` with `{ "supplierId": 1, "items": [{ "variantId": 1, "quantity": 10, "costPrice": 300.00 }] }`. Purchase creation and stock receipt are one transaction.
- Purchases: `GET /purchases`.
- Orders: paginated `GET /orders/admin?page=0&size=20`, `PATCH /orders/admin/{orderId}/status` with `{ "status": "PROCESSING", "note": "..." }`.
- Dashboard and reports: `GET /admin/reports/dashboard`, `GET /admin/reports/sales?from=YYYY-MM-DD&to=YYYY-MM-DD`, `GET /admin/reports/inventory`, and `GET /admin/reports/sales/pdf`.

Sales reports count delivered orders and report gross profit using the product cost snapshot saved when each order is placed. Inventory valuation uses each product's current cost price; purchase receipts update that cost price. The existing JPA `ddl-auto: update` setting adds the order-item cost snapshot column for development; use managed database migrations before production deployment.
