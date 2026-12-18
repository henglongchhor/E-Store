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
5. `POST /orders/checkout` with `{ "addressId": 1, "paymentMethod": "CASH_ON_DELIVERY" }` or `"BANK_QR"`. Checkout validates ownership and availability, locks inventory, decrements stock transactionally, creates an order/payment/status-history record, and empties the cart.
6. `GET /orders/me?page=0&size=20`, `GET /orders/me/{orderId}`, and `POST /orders/me/{orderId}/cancel` provide tracking and cancellation. Order lists are paginated (maximum 100 per page). Cancellation is only allowed before shipment and restores stock.

Orders move through `PENDING -> CONFIRMED -> PROCESSING -> SHIPPED -> DELIVERED`; administrators may cancel before delivery. Bank QR payments need external settlement verification; an administrator records the verified transaction with `PATCH /admin/payments/{orderId}/confirm` and `{ "transactionId": "..." }` before confirming that order. This endpoint is a manual confirmation, not a payment-provider webhook.

Prices and reports currently use USD. QR checkout only returns the configured merchant QR URL; there is no bank/provider API integration, automatic exchange-rate conversion, or automatic payment callback yet.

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
