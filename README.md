# pleased-identity (PoC)

Identity Service for the Integration Service proof of concept ([I1-54](https://pleased.atlassian.net/browse/I1-54)).
Issues and validates **client-application credentials**: API keys, and OAuth client credentials that get JWT access tokens.
Throwaway PoC code. Data lives in a local MySQL 8 (`docker-compose.yml`, port 33063) with Flyway migrations.

```mermaid
flowchart LR
    T[Tenant / workspace_id] --> A[Client application<br/>e.g. zapier] --> K[Credentials<br/>API_KEY today]
    GW[Gateway authorizer] -->|POST /credentials/validate| ID[pleased-identity :9000]
```

## Run

```bash
docker compose up -d --wait                 # MySQL on 127.0.0.1:33063 (test credentials, see application.yml)
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
mvn spring-boot:run | tee target/identity.log
./scripts/smoke.sh                          # in another terminal
./scripts/smoke-signin.sh                   # sign-in flow; needs local pleased-core (see Sign-in)
./scripts/restart-check.sh issue            # restart the service, then:
./scripts/restart-check.sh verify
```

Flyway creates the schema on start (`src/main/resources/db/migration`); Hibernate only validates it. Point at another
database with `IDENTITY_DB_URL`, `IDENTITY_DB_USER`, `IDENTITY_DB_PASSWORD`. Wipe local data:
`docker compose down -v`.

On start it seeds the demo client application `zapier` for tenant `pleased-tech-team` and logs its id.

## Swagger

Open <http://localhost:9000/swagger-ui.html>, click **Authorize** and enter the `X-Internal-Key` value. The docs pages
are open; every API call still needs the key. Raw spec: `/v3/api-docs`.

## Logs

Every request, then the decision for the credential endpoints. Keys, headers and bodies are never logged.

```
IdentityController   : validate: active=true credentialId=11ae… workspaceId=pleased-tech-team type=API_KEY
RequestLoggingFilter : POST /api/v1/i/credentials/validate -> 200 in 3 ms
```

A gateway call through the authorizer shows up here as one `validate` line plus one request line.

## Endpoints

All under `/api/v1/i`, all require header `X-Internal-Key` (test value in `application.yml`, override with
`IDENTITY_INTERNAL_KEY`).

| Method | Path | Body | Returns |
|---|---|---|---|
| POST | `/client-applications` | `{workspaceId, name}` | the application with its `id` |
| POST | `/client-applications/{id}/credentials` | `{type?, scopes}` (`API_KEY` default, or `OAUTH_CLIENT_SECRET`) | `credential` (shown **once**), `credentialId`, scopes |
| POST | `/credentials/validate` | `{credential}` | `{active, workspaceId, clientApplicationId, credentialId, type, scopes}`; `active:false` for unknown, tampered or revoked |
| DELETE | `/credentials/{credentialId}` | — | 204, or 404 |

API key format: `plsk_<credentialId>_<secret>`. Only a SHA-256 hash of the secret is stored; comparison is constant time.

## OAuth client credentials (JWT access tokens)

Spring Authorization Server, client-credentials grant only. An OAuth client is a credential of type
`OAUTH_CLIENT_SECRET` on a client application (`client_id` = `credentialId`, secret shown once, SHA-256 hash stored).

```bash
# issue (admin, internal):  POST /api/v1/i/client-applications/{id}/credentials {"type":"OAUTH_CLIENT_SECRET","scopes":[...]}
curl -u "$CLIENT_ID:$CLIENT_SECRET" -d grant_type=client_credentials -d 'scope=ticket.read' \
  http://localhost:9000/oauth2/token
```

| Path | Who calls it | Notes |
|---|---|---|
| `POST /oauth2/token` | Clients, **only through the gateway** | Request the scopes you need; unknown scope → `invalid_scope`, bad secret → 401 `invalid_client` |
| `GET /oauth2/jwks` | The gateway authorizer (private) | Public keys to verify tokens |

Access token: JWT, RS256, `iss` = `identity.oauth.issuer`, `aud` = `identity.oauth.audience`, claims `workspace_id`,
`client_application_id`, `scope`, lifetime `IDENTITY_ACCESS_TOKEN_TTL` (default `PT5M`). Revoking the client
(`DELETE /credentials/{id}`) stops new tokens; issued tokens live until `exp`. The signing key is generated at startup,
so a restart rotates it. A client secret is never accepted as an API key or by `/credentials/validate`.

## Sign-in: "Connect with Pleased" (authorization code + PKCE)

A partner app (Zapier; locally Postman) sends a workspace admin to sign in and approve; the app gets a JWT for the
admin's workspace plus a rotating refresh token. Same JWT shape as above, so the gateway needs no change.

| Piece | Where | Notes |
|---|---|---|
| Partner clients | `identity.partner.clients` in `application.yml` | `postman`: callback `https://oauth.pstmn.io/v1/callback`, PKCE required, consent required |
| Users | pleased-core (`identity.pleased-core` in `application.yml`, default `http://localhost:8080`) | Identity calls the existing `POST /api/v1/auth/login` (and `/login/verify` for a one-time code), reads `IS_ADMIN` from `/api/v1/support/users/privileges`, then logs the borrowed session out. Admins may approve, everyone else gets `access_denied`. Every user gets `workspace_id` = `identity.pleased-core.workspace-id` |
| Pages | `/login`, `/login/code`, `/oauth2/authorize` (consent) on :9000 | Login and code: Pleased-styled Thymeleaf pages (`templates/`, shared `static/assets/sign-in.css`, assets from fe-pleased). The code page appears only when pleased-core asks for one (2FA on). Consent: Spring's default page. The browser talks to Identity directly |
| Codes, tokens, consents | MySQL (`V2__oauth2_authorization.sql`) | Refresh tokens survive a restart; `IDENTITY_REFRESH_TOKEN_TTL` (default `P30D`), rotated on each use |

Token claims for a signed-in admin: `sub` = pleased-core user id (never the email), `workspace_id` = the admin's workspace,
`client_application_id` = partner client id, `scope` = what was approved. Reusing a code revokes the tokens issued from it.

Run local pleased-core first, from pleased-coordinator: `make dev-core-all`, then `./scripts/seed-local-db.sh`
(test users `local.admin@local.dev` and `local.agent@local.dev`). Each sign-in writes an agent login log entry in
pleased-core, as a console login does.

```bash
./scripts/smoke-signin.sh     # N1-N11: login, consent, PKCE, refresh rotation, agent denied, bad requests, code step
OTP_ADMIN_EMAIL=local.admin@local.dev ./scripts/smoke-signin.sh   # with 2FA switched on in local pleased-core
```

## Adding a credential type

Add a value to `CredentialType` and a `CredentialHandler` implementation (`recognizes`, `issue`, `resolve`).
`CredentialService` picks it up automatically; endpoints and the validate response don't change.

## Not in this PoC

Internal credential check in pleased-core (the agent login stands in), connected-apps screen to revoke consent,
persisted signing keys, tenant registry, key expiry, rate
limiting on validate, credential check against pleased-core users.
