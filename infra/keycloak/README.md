# Keycloak

Identity server of the platform (OpenID Connect). The `sigl` realm is imported
at startup from this folder.

| File | Content | Imported in |
|---|---|---|
| `realm/sigl-realm.json` | Realm, the 8 roles of the glossary, the `sigl-frontend` client and the service account clients | Every environment |
| `demo-users/sigl-users-0.json` | One demo account per role (`demo-admin`, `demo-hr`, `demo-management`, `demo-project-manager`, `demo-apprentice`, `demo-master`, `demo-collaborator`, `demo-school`) | Local only: never staging or production |

## Realm settings

- Roles: `ADMIN`, `HR`, `MANAGEMENT`, `PROJECT_MANAGER`, `APPRENTICE`, `MASTER`,
  `COLLABORATOR`, `SCHOOL`. They reach the services in the `realm_access.roles`
  claim of the access token.
- Client `sigl-frontend`: public client, Authorization Code flow with PKCE (S256),
  no password grant. Its access tokens carry the `sigl-api` audience checked by the
  gateway.
- Client `sigl-apprentis`: confidential client, client credentials grant only (no
  browser flow, no password grant). Its service account holds `view-users` of
  `realm-management` and nothing else (no realm role, no write right), so it can read
  accounts but not change them. The Apprentis service uses it for
  `GET /api/employes?userIds=` (user names, #150) until its Employee table replicates
  the names.
- Password policy: 12 characters, one upper case, one lower case, one digit, not the
  user name or e-mail. Brute-force protection: temporary lockout after 5 failures.
- Self-registration is off: accounts are created by an administrator in the Keycloak
  admin console (stories A01 to A03).
- "Forgot password" is on (story U02): Keycloak e-mails a single-use reset link. The
  SMTP server comes from `SIGL_SMTP_HOST`, `SIGL_SMTP_PORT` and `SIGL_SMTP_FROM`
  (no authentication, no TLS). Locally they point at the Mailpit container;
  staging and production must set them to a real relay before the realm is imported.
- Local allowed origins include the Docker/Nginx frontend on port 8080 and the Vite dev server
  on port 5173. Keep the matching values in the gateway `SIGL_ALLOWED_ORIGINS` list. The
  staging deployment supplies its public HTTPS frontend/API URLs separately.
- Demo accounts also list `default-roles-sigl`: an imported user gets only the roles written in
  the file, and without that default role (`manage-account`, `view-profile`) the account console
  (`/realms/sigl/account`) fails with "Something went wrong". Accounts created in the admin console
  get it automatically.
- Demo accounts share one password and are for local development only. Staging and
  production accounts are created in the admin console, with their own passwords.
- Placeholders `${SIGL_FRONTEND_URL}`, `${SIGL_DEMO_USER_PASSWORD}` and
  `${SIGL_APPRENTIS_CLIENT_SECRET}` are replaced from environment variables at import
  time: no password or client secret is stored in the repository.

## Run locally

Copy `infra/.env.example` to `infra/.env`, set private values, then run from the repository root:

```
docker compose -f infra/docker-compose.yml --env-file infra/.env up -d
```

For frontend development with `npm run dev`, the origin is `http://localhost:5173`; the realm and
gateway defaults allow both that origin and the Docker frontend at `http://localhost:8080`.

- Admin console: http://localhost:8180/admin (bootstrap admin from `infra/.env`)
- Realm issuer: http://localhost:8180/realms/sigl
- Mail inbox (Mailpit): http://localhost:8025, every e-mail sent by Keycloak lands there

To check "forgot password" (acceptance test RT-32): on the login page, choose
"Mot de passe oublié ?", enter a demo account (for example `demo-apprentice`), open
the e-mail in Mailpit and follow the link. The link works once; a second use is refused.

If Keycloak stops at startup with `invalidPasswordMinLengthMessage` (or another
`invalidPassword...` message), `SIGL_DEMO_USER_PASSWORD` does not satisfy the realm
password policy above. Keep the example password placeholders policy-compliant (12+ characters,
upper- and lower-case letters, and a digit); the simple `change-me` value is rejected. Fix the value, then
reset the stack with `down -v` as below.

The realm is imported only when it does not exist yet. After changing the JSON
files, recreate it: `docker compose -f infra/docker-compose.yml down -v`.
