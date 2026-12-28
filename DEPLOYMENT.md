# E-Store deployment guide

This repository provides a production-profile Spring Boot image and local-only PostgreSQL/Keycloak Compose services. It does not deploy or configure external Keycloak, managed PostgreSQL, DNS, TLS, secrets, or monitoring. Staging verification with real infrastructure is still required before any production review.

## Profiles and security

The default configuration enables API security. Use `SPRING_PROFILES_ACTIVE=prod` for a deployed instance; this profile disables Spring Boot Docker Compose auto-start, requires explicit database and Keycloak issuer settings, enables PostgreSQL TLS verification by default, suppresses SQL output, and exposes only health endpoints. Startup fails if `ESTORE_SECURITY_ENABLED=false`.

Activate `SPRING_PROFILES_ACTIVE=local` together with `ESTORE_SECURITY_ENABLED=false` to enable a permissive development-only filter chain (for example, run Gradle with `--args="--spring.profiles.active=local"`). Never use this profile outside a trusted local machine. The Compose file is for local development only; its PostgreSQL and Keycloak ports bind to loopback.

## Required deployment configuration

Inject values through the deployment platform's secret/configuration store. Do not bake secrets into an image, Compose file, shell history, or logs.

| Variable | Requirement |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | Set to `prod`. |
| `ESTORE_SECURITY_ENABLED` | Set to `true`; production startup rejects `false`. |
| `KEYCLOAK_ISSUER_URI` | Exact HTTPS issuer URI for the deployed realm. |
| `KEYCLOAK_API_AUDIENCE` | Expected API audience; defaults to `estore-api`. |
| `DB_HOST`, `DB_PORT`, `POSTGRES_DB` | Private/restricted PostgreSQL endpoint and database. |
| `POSTGRES_USER`, `POSTGRES_PASSWORD` | Least-privilege application credentials, supplied as secrets. |
| `DB_SSLMODE` | Defaults to `verify-full`; use a trusted certificate and matching database hostname. |
| `JWT_SECRET` | Base64-encoded random key of at least 32 bytes; still required by retained legacy-authentication beans. |
| `CORS_ALLOWED_ORIGINS` | Exact comma-separated HTTPS origins only if browser clients are supported. |
| `PORT` | Optional; defaults to `8080`. |
| `PAYMENT_QR_CODE_URL` | Optional merchant QR value; not a payment-provider integration. |

`.env.example` contains placeholders for local development and is not a deployment secrets file. Keep `.env` untracked and ignored. A previously committed `.env` included a database password and legacy JWT secret; rotate the database credential and replace the JWT signing secret if either value was used. Removing `.env` from the branch does not erase its Git history.

## Keycloak requirements

Keep the existing `estore-realm` and `estore-mobile` client configuration under the identity administrator's change control. The mobile client uses Authorization Code + PKCE. Configure an access-token audience mapper/client scope so tokens intended for this API include `estore-api` in `aud`; the API validates the issuer, signature, timestamps, and configured audience using Spring Resource Server/JWK discovery. Ensure the access token contains required realm roles in `realm_access.roles`. An ID token or token without the API audience is not an API credential.

Use the deployed realm's externally visible HTTPS issuer URI consistently. Verify discovery and JWK retrieval from the application network before rollout. Do not put Keycloak administrator credentials in the API environment.

## Render setup

Use the Render Blueprint in `render.yaml` to create the Docker Web Service from the `longchhor` branch. Before deploying, create a Render PostgreSQL database in the same workspace and region. Enter its **internal** hostname, port, database name, username, and password in the Blueprint's prompted environment variables (`DB_HOST`, `DB_PORT`, `POSTGRES_DB`, `POSTGRES_USER`, and `POSTGRES_PASSWORD`). Do not use the external database URL from the deployed service. `DB_SSLMODE=disable` is set for Render's private internal connection. See [Render's Postgres connection guide](https://render.com/tutorials/postgres-on-render/connection-strings).

When prompted, set `KEYCLOAK_ISSUER_URI` to the realm's public HTTPS issuer and provide a fresh Base64-encoded `JWT_SECRET` of at least 32 bytes. Keep both values private. The Blueprint activates the `prod` profile, enables security, uses audience `estore-api`, and configures `/actuator/health` as the health check. Render supplies `PORT`; both Spring Boot and the container health check use it. Keep `CORS_ALLOWED_ORIGINS` empty for native Flutter; for Flutter Web, set the exact HTTPS web origin in the Render service environment. `PAYMENT_QR_CODE_URL` is optional.

Render PostgreSQL does not provide Keycloak. Before Flutter can authenticate against the deployed backend, separately host/configure Keycloak with `estore-realm`, the public `estore-mobile` PKCE client, the `estore-api` audience mapper, and `USER`/`ADMIN` realm roles. Never deploy with a localhost issuer. This repository has not been connected to a Render account or deployed.

## Build and run the image

Build the image from the repository root:

```sh
docker build -t estore-api:<version> .
```

The `.dockerignore` excludes local environment files, Git metadata, build output, IDE files, and logs from the build context. Publish the image only to a private registry. Run it with the `prod` profile, a read-only/private network path to PostgreSQL and Keycloak, a non-root container user, resource limits, and a TLS-terminating ingress/reverse proxy. Do not publish PostgreSQL or Keycloak administration ports publicly. Do not use `docker-compose.yml` as a production deployment.

The image health check calls `/actuator/health`; production readiness also includes the database, and liveness/readiness endpoints expose status only. Configure the orchestrator's probes and alerting separately. The app honors forwarded headers; allow forwarded-header injection only from a trusted TLS-terminating proxy that replaces client-supplied forwarding headers.

## Database migration and recovery

The application uses Flyway with Hibernate `ddl-auto: validate`. On an empty database, V1 creates the schema, V2 links users to Keycloak, V3 adds purchase idempotency fields, and V4 aligns the order-status constraint with the application enum. For an existing database with no Flyway history, `baseline-on-migrate=true` at version 1 means V1 is skipped and later migrations run; this is not proof that the existing schema is compatible. The H2 integration tests target V3 because H2 generates a different automatic constraint name; they do not verify V4 or PostgreSQL compatibility. Run all migrations and Hibernate validation on a disposable PostgreSQL instance before connecting any retained database. Do not change a baseline or run migrations on production without a reviewed backup and approval.

Before a migration, take an encrypted, access-restricted custom-format backup using credentials supplied interactively or through a secret manager (never as command-line arguments):

```sh
pg_dump --format=custom --no-owner --host "$DB_HOST" --port "$DB_PORT" \
  --username "$POSTGRES_USER" --file "$BACKUP_FILE" "$POSTGRES_DB"
```

Test restoration into a new, empty, isolated database; do not use `--clean` against a live database:

```sh
createdb --host "$RESTORE_HOST" --port "$RESTORE_PORT" --username "$RESTORE_USER" "$RESTORE_DB"
pg_restore --no-owner --host "$RESTORE_HOST" --port "$RESTORE_PORT" \
  --username "$RESTORE_USER" --dbname "$RESTORE_DB" "$BACKUP_FILE"
```

Verify restored row counts, constraints, Flyway state, and application schema validation before relying on a backup. Store backups separately from the database with retention and encryption policies.

## Staging verification gate

Before production review:

1. Rotate any possibly exposed historical credentials and provision distinct staging secrets.
2. Build and scan a versioned image; confirm `.env` is absent from its build context and image.
3. Start against staging-grade HTTPS Keycloak and PostgreSQL with `prod` and security enabled.
4. Register through Keycloak, authenticate through Authorization Code + PKCE, and use a real access token to call `POST /api/v1/users/me` and `GET /api/v1/users/me`.
5. Verify the stored `keycloak_id` equals token `sub`; verify wrong issuer/audience, expired token, missing token, USER/ADMIN authorization, and cross-user ownership failures.
6. Verify Flyway history and Hibernate validation on staging; test backup restore and restart behavior.
7. Capture sanitized HTTP statuses, health state, migration state, test results, and logs without tokens or credentials.

Synthetic JWT tests are not evidence of live Keycloak/JWK or PostgreSQL staging verification. Production deployment additionally requires written owner approval, a rollback plan, confirmed restore, monitoring, and restricted network/TLS configuration.

## Rollback

Keep the previously deployed image available and record its immutable digest. If application health or critical flows fail, stop rollout and restore the previous image/configuration. Database rollback is not automatic: assess whether the applied migration is backward-compatible; if recovery requires data restoration, obtain explicit approval and restore only from a verified backup using a reviewed runbook. Do not rewrite migration history or run destructive SQL as an ad hoc rollback.
