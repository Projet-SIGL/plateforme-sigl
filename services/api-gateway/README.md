# API Gateway

Single entry point of the React client (Spring Cloud Gateway, port 8080).

- Checks every `/api/**` call: the Keycloak access token must be signed by the
  realm, not expired, issued by the expected realm and intended for the
  `sigl-api` audience. Otherwise the answer is `401`.
- Routes by URL prefix to the microservices and forwards the token unchanged:
  each service checks it again against the access rights matrix (Part 2 §6).
- Enforces rule R7: a token whose only role is `SCHOOL` gets `403` on
  `/api/projets`, `/api/ressources`, `/api/reunions` and `/api/documents`. Roles come
  from `realm_access.roles`; a school contact who also holds another role keeps the
  access of that role. Finer rights stay in the services.
- Answers `503` (not `401`) when Keycloak is unreachable and no token can be checked,
  so the client does not send the user back to the login page during an outage.
- Never exposes the service-to-service routes `/internal/**` (`403`).
- Provides `GET /api/supervision` to ADMIN only, aggregating each service's private `/actuator/health` endpoint; a failed or timed-out probe appears as `DOWN` without hiding other services.
- Applies CORS for the React client origins (any request header, no credentials).
- Publishes the API documentation of every service (T05): one Swagger UI at
  `/swagger-ui.html`, with a drop-down per service. The gateway routes
  `/v3/api-docs/<service>` to the `/v3/api-docs` of that service, so the services stay
  private. Off by default (every documentation path answers `404`): set
  `SPRINGDOC_ENABLED=true` for local runs and staging, never in production. When on, the
  documentation is readable without a token; the API calls still need one.

| Prefix | Service | Default URL |
|---|---|---|
| `/api/apprentis`, `/api/ecoles`, `/api/employes` | Apprentis & alternance | `http://localhost:8081` |
| `/api/projets` | Projets | `http://localhost:8082` |
| `/api/ressources` | Ressources & architecture | `http://localhost:8083` |
| `/api/reunions`, `/api/documents` | Réunions & documents | `http://localhost:8084` |
| `/api/appreciations`, `/api/grilles`, `/api/syntheses` | Appréciations | `http://localhost:8085` |
| `/api/notifications` | Notifications | `http://localhost:8086` |

| Documentation | Service |
|---|---|
| `/v3/api-docs/apprentis` | Apprentis & alternance |
| `/v3/api-docs/projets` | Projets |
| `/v3/api-docs/ressources` | Ressources & architecture |
| `/v3/api-docs/reunions-documents` | Réunions & documents |
| `/v3/api-docs/appreciations` | Appréciations |
| `/v3/api-docs/notifications` | Notifications |

## Configuration (environment variables)

| Variable | Default | Purpose |
|---|---|---|
| `KEYCLOAK_ISSUER_URI` | `http://localhost:8180/realms/sigl` | Expected `iss` claim |
| `KEYCLOAK_JWK_SET_URI` | `${KEYCLOAK_ISSUER_URI}/protocol/openid-connect/certs` | Realm public keys; set it when the gateway reaches Keycloak through an internal host name |
| `SIGL_API_AUDIENCE` | `sigl-api` | Audience required in the token |
| `SIGL_ALLOWED_ORIGINS` | `http://localhost:5173` | CORS origins, comma-separated; must match the `sigl-frontend` web origins of the realm |
| `SPRINGDOC_ENABLED` | `false` | Swagger UI and service documents; `true` for local runs and staging only |
| `APPRENTIS_SERVICE_URL`, `PROJETS_SERVICE_URL`, `RESSOURCES_SERVICE_URL`, `REUNIONS_DOCUMENTS_SERVICE_URL`, `APPRECIATIONS_SERVICE_URL`, `NOTIFICATIONS_SERVICE_URL` | see the table above | Service base URLs |

## Run and test

```
# Keycloak first (see infra/keycloak/README.md)
SPRINGDOC_ENABLED=true mvn spring-boot:run   # then http://localhost:8080/swagger-ui.html
mvn verify   # unit and integration tests, no Docker needed
```
