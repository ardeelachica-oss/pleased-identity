# pleased-identity (PoC)

Identity Service for the Integration Service proof of concept ([I1-54](https://pleased.atlassian.net/browse/I1-54)).
Issues and validates **client-application credentials**: API keys first, other credential types later.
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
| POST | `/client-applications/{id}/credentials` | `{type?, scopes}` (type defaults to `API_KEY`) | `credential` (shown **once**), `credentialId`, scopes |
| POST | `/credentials/validate` | `{credential}` | `{active, workspaceId, clientApplicationId, credentialId, type, scopes}`; `active:false` for unknown, tampered or revoked |
| DELETE | `/credentials/{credentialId}` | — | 204, or 404 |

API key format: `plsk_<credentialId>_<secret>`. Only a SHA-256 hash of the secret is stored; comparison is constant time.

## Adding a credential type

Add a value to `CredentialType` and a `CredentialHandler` implementation (`recognizes`, `issue`, `resolve`).
`CredentialService` picks it up automatically; endpoints and the validate response don't change.

## Not in this PoC

OAuth "Connect with Pleased" (RFC: Identity & Access phase 1), tenant registry, key expiry, rate
limiting on validate, credential check against pleased-core users.
