# E-Store backend API

All routes use the `/api/v1` prefix and JSON responses use the common `ApiResponse` envelope unless the route returns a PDF. Authenticated requests use `Authorization: Bearer <accessToken>`.

## Local configuration

Security is enabled by default. To use the deliberately permissive development configuration, activate the `local` profile and set `ESTORE_SECURITY_ENABLED=false` (the included `.env.example` is for local development only). This makes every route public, including admin routes, so bind development services to loopback and never deploy the `local` profile. The `prod` profile rejects startup if security is disabled.

Configure the PostgreSQL settings already used by `application.yml`, plus:

- `SPRING_PROFILES_ACTIVE=prod` for deployed instances; production database connection settings are mandatory and PostgreSQL TLS certificate/hostname verification defaults to `verify-full`.
- `ESTORE_SECURITY_ENABLED=true`; security defaults on, and `prod` fails startup if explicitly disabled.
- `KEYCLOAK_ISSUER_URI`: Keycloak realm issuer; defaults to `http://localhost:8180/realms/estore-realm`.
- `KEYCLOAK_API_AUDIENCE`: API audience, defaults to `estore-api`. Configure Keycloak to include this audience in E-Store API access tokens; `estore-mobile` is the OAuth client, not the API audience.
- `CORS_ALLOWED_ORIGINS`: comma-separated exact HTTPS origins for browser clients. Keep unset if no browser client is allowed; native Flutter requests do not require CORS.
- `JWT_SECRET`: still required by the retained legacy login implementation when security is enabled; Base64-encoded key of at least 32 bytes. Tokens issued by that legacy endpoint are not accepted by the Keycloak resource server.
- `JWT_EXPIRATION_SECONDS`: lifetime for tokens issued by the retained legacy login endpoint; defaults to `3600`.
- `PAYMENT_QR_CODE_URL`: optional merchant QR image/data URL. `BANK_QR` checkout is rejected until configured.

Flutter should register and log in with the Keycloak realm, then send the returned access token as `Authorization: Bearer <access-token>` to this API. Keycloak realm roles are mapped to Spring authorities (`USER` to `ROLE_USER`, `ADMIN` to `ROLE_ADMIN`); configure these roles on the realm and include them in the access token's `realm_access.roles` claim. Protected API routes require one of `USER`, `ADMIN`, `STAFF`, or `CASHIER`, while existing admin-only method checks continue to require `ADMIN`. The existing auth and registration API code is retained during migration; it is not the Flutter authentication flow.

Authenticated Keycloak users can initialize and manage their local E-Store profile through `POST /api/v1/users/me`, `GET /api/v1/users/me`, and `PATCH /api/v1/users/me`. Profile identity is linked by the verified token `sub` in `users.keycloak_id`; profile creation is idempotent and does not link existing records by email. New Keycloak-managed profiles have no local password and receive only the local `CUSTOMER` role association. `PATCH` accepts `phone` and `profileImage` only. Existing local registration and login endpoints remain during migration.

API access tokens must have the configured audience (default `estore-api`) as well as the correct issuer. Configure an audience mapper/client scope in Keycloak and verify the access-token `aud` claim; the `estore-mobile` client identifier alone does not identify the API audience.

## Database migrations

Flyway owns schema changes. `src/main/resources/db/migration/V1__initial_schema.sql` creates the initial schema on an empty database; later migrations add Keycloak profile linkage, purchase idempotency, and current order statuses. Hibernate is configured with `ddl-auto: validate` so it checks mappings without changing tables.

For a non-empty database without Flyway history, Flyway is configured to baseline it at version `1`; this records the existing schema as the initial version and does not run V1 against existing tables. The application then validates the schema against the entities. Back up existing databases before first startup and investigate any validation failure rather than changing the baseline version. New schema changes belong in new versioned files (for example, `V2__add_some_column.sql`); never edit a migration that has already run.

The legacy `POST /users/register` endpoint creates local customer records only; its users are not linked to Keycloak. For Keycloak accounts, manage roles in the realm and grant `ADMIN` to the required administrator there. The application does not expose a public role-assignment API for its separate local user table. To grant the local `ADMIN` role after the application has initialized the role rows:

```sql
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM users u
JOIN roles r ON r.name = 'ADMIN'
WHERE lower(u.email) = lower('admin@example.com')
ON CONFLICT DO NOTHING;
```

## Customer checkout and order tracking

1. Register an account in the Keycloak `estore-realm` and log in there to receive an access token.
2. Send that bearer token to `POST /users/me` to initialize the local E-Store profile. This must be done before using customer-owned business routes; the profile is linked by the verified JWT subject, not by an email supplied by the client.
3. `POST /addresses` to save a delivery address; `GET /addresses/me` lists the signed-in customer's addresses; `GET /addresses/me/{id}`, `PUT/PATCH /addresses/me/{id}`, and `DELETE /addresses/me/{id}` view, update, and remove owned addresses (addresses already used by orders cannot be deleted).
4. `POST /cart/items` with `{ "variantId": 1, "quantity": 2 }`; use `GET /cart/me`, `PATCH /cart/items/{variantId}?quantity=3`, `DELETE /cart/items/{variantId}`, and `DELETE /cart/me` to manage or clear the cart.
5. `POST /orders/checkout` with `{ "addressId": 1, "paymentMethod": "CASH_ON_DELIVERY" }` or `"BANK_QR"`. Optionally include `"promotionCode": "SAVE10"`. Checkout validates ownership and availability, locks inventory, applies the validated promotion discount, decrements stock transactionally, creates an order/payment/status-history record, and empties the cart.
6. `GET /orders/me?page=0&size=20`, `GET /orders/me/{orderId}`, and `POST /orders/me/{orderId}/cancel` provide tracking and cancellation. Order lists are paginated (maximum 100 per page). Cancellation is only allowed before shipment and restores stock.

The legacy `/users/register` and `/auth/login` endpoints remain available for local accounts, but are not part of the Keycloak registration or customer checkout flow.

The current order lifecycle is `PENDING -> CONFIRMED -> PREPARING -> SHIPPING -> DELIVERED`; administrators may cancel before shipment. Existing `PROCESSING` and `SHIPPED` values remain readable and valid for legacy in-progress orders, and `PROCESSING` can continue to `SHIPPED` or move to `SHIPPING`. Bank QR payments need external settlement verification; an administrator records the verified transaction with `PATCH /admin/payments/{orderId}/confirm` and `{ "transactionId": "..." }` before confirming that order. This endpoint is a manual confirmation, not a payment-provider webhook.

Prices and reports currently use USD. QR checkout only returns the configured merchant QR URL; there is no bank/provider API integration, automatic exchange-rate conversion, or automatic payment callback yet.

## Returns, warranties, and notifications

- Customers create return requests with `POST /returns`, e.g. `{ "orderId": 1, "reason": "Damaged", "items": [{ "orderItemId": 3, "quantity": 1 }] }`. Requests are limited to delivered orders and remaining quantities. Track them at `GET /returns/me`; staff (`ADMIN`, `STAFF`, or `CASHIER`) review them through `GET /returns` and `PATCH /returns/{id}/decision?approve=true|false`.
- An approved return is not automatically paid. Staff manually record the refund with `PATCH /returns/{id}/refund-paid`; there is no payment-gateway refund integration. The API records the refund amount, reviewer notes, status, and paid timestamp.
- A warranty unit record is created per sold unit for each order item (including a serial assignment slot). Warranty coverage activates when an order is marked delivered. Customers can view `GET /warranties/me`, look up their serial with `GET /warranties/me/serial/{serial}`, and submit eligible claims with `POST /warranties/me/{id}/claim`. Staff assign the manufacturer serial via `PATCH /warranties/admin/{id}/serial` and review claims through `PATCH /warranties/admin/{id}/claim-decision?approve=true|false`.
- In-app notifications are stored in the database: `GET /notifications/me` and `PATCH /notifications/me/{id}/read`. Customers only see their own notifications; there is no email or push provider.

## Promotions, users, and audit history

- Promotions can be browsed with `GET /promotions/active`, checked with `GET /promotions/validate?code=SAVE10&subtotal=100.00`, and managed by administrators with `GET/POST /promotions`, `GET/PUT/DELETE /promotions/{id}`, and `PATCH /promotions/{id}/active?active=true|false`. Configure percentage (`PERCENTAGE`) or fixed (`FIXED`) discounts, minimum spend, optional discount cap, usage limit, and start/end times. Promotion usage is incremented only when a checkout succeeds. Used promotions cannot be deleted; deactivate them instead.
- Customer self-registration remains customer-only. Administrators manage accounts at `GET/POST /users/admin`, `GET /users/admin/{id}`, and `PATCH /users/admin/{id}`. Managed account creation accepts a nested `user` registration object and role names (`ADMIN`, `STAFF`, `CASHIER`, `CUSTOMER`); role changes and account status updates are administrator-only.
- Selected business actions (orders, payment confirmations, purchase receipts, return/warranty workflows, promotions, and managed users) create database audit entries attributed to the resolved local user's email. Administrators can review the paginated history at `GET /admin/audit-logs`.

## Admin inventory and reporting

All of these routes require `ADMIN`.

- Inventory: `GET /inventory`, `GET /inventory/low-stock`, `GET /inventory/variants/{variantId}`, `PATCH /inventory/variants/{variantId}/threshold`, `GET /inventory/adjustments`, and `POST /inventory/adjustments`.
- Adjustment body: `{ "variantId": 1, "quantity": 5, "type": "INCREASE", "reason": "Cycle count" }`. Types are `INCREASE`, `DECREASE`, and `SET` (SET accepts zero).
- Suppliers: `GET/POST /suppliers`, `GET/PATCH/DELETE /suppliers/{id}`. Delete deactivates the supplier.
- Receiving stock: `POST /purchases/receive` with an `Idempotency-Key` header and `{ "supplierId": 1, "items": [{ "variantId": 1, "quantity": 10, "costPrice": 300.00 }] }`. Identical retries return the original receipt without updating stock again; reusing a key for a different payload returns a conflict. Purchase creation and stock receipt are one transaction.
- Purchases: `GET /purchases`.
- Orders: paginated `GET /orders/admin?page=0&size=20`, `PATCH /orders/admin/{orderId}/status` with `{ "status": "PREPARING", "note": "..." }` or `{ "status": "SHIPPING", "note": "..." }`. Legacy `PROCESSING`/`SHIPPED` transitions remain supported for compatibility.
- Dashboard and reports: `GET /admin/reports/dashboard`, `GET /admin/reports/sales?from=YYYY-MM-DD&to=YYYY-MM-DD`, `GET /admin/reports/inventory`, and `GET /admin/reports/sales/pdf`.

Sales reports count delivered orders and report gross profit using the product cost snapshot saved when each order is placed. Inventory valuation uses each product's current cost price; purchase receipts update that cost price.
