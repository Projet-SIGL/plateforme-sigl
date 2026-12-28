# SIGL platform — React client

Single-page application of the SIGL platform: React 18, TypeScript (strict), Vite and MUI.
Folder organization follows Part 2 §3 of the specification document; contribution rules are in
`../CONTRIBUTING.md` and `../.claude/rules/frontend.md`.

## Requirements

Node.js 24 (see `.nvmrc`; `nvm use` picks it up). The development server always runs on port 5173.

## Configuration

Copy `.env.example` to `.env.local` (ignored by Git) before `npm run dev`: the application stops at
startup if a variable is missing. The defaults target the local stack of `infra/` (Keycloak on port
8180, API gateway on port 8081, realm `sigl`, public client `sigl-frontend`). For the Vite dev
server, use `http://localhost:5173` in Keycloak and include it in the gateway CORS allowlist;
`infra/docker-compose.yml` defaults already allow both Vite (5173) and the Docker frontend (8080).
Nginx retains a same-origin `/api/` proxy for builds configured with a relative API URL; the
standard container build uses its configured gateway URL. Staging continues to inject its HTTPS
`VITE_API_BASE_URL` at build time. Vite development uses the direct gateway URL from this file. These values are public; never put a secret in a
`VITE_` variable, since Vite copies them into the bundle.

## Authentication

- `KeycloakProvider` checks for an existing single sign-on session (Authorization Code + PKCE).
  Read the session with `useAuth()`. The access token is refreshed only before an API call, never in
  the background: a refresh counts as activity for Keycloak, so an idle tab is still signed out after
  the realm's idle timeout (30 min). If Keycloak cannot be reached, protected pages say so instead of
  redirecting to a browser error page.
- Wrap each page in `<ProtectedRoute allowedRoles={[...]}>` with the roles of the navigation tree
  (Part 1 §6). Anonymous users go to the Keycloak login page; users without an allowed role see
  "Accès refusé". The gateway and the services check rights again: this is only the interface.
- API calls go through `useApiClient()` inside TanStack Query hooks: it targets the gateway and adds
  the `Authorization: Bearer` header. A failed call throws an `ApiError` whose `body` holds the
  service's ProblemDetail (`detail` and extra fields) for the error message. A 401 from the gateway
  sends the user back to the login page, unless the previous forced login was less than a minute
  ago (`sessionStorage` key `sigl.auth.forcedLoginAt`): the gateway then rejects fresh tokens
  (issuer or audience misconfigured) and protected pages show an error instead of looping.

## Commands

| Command | Purpose |
| --- | --- |
| `npm install` | Install dependencies |
| `npm run dev` | Start the development server |
| `npm run build` | Type-check and build for production |
| `npm run lint` | Run ESLint |
| `npm test` | Run component tests (Vitest + React Testing Library) |
| `npm run test:coverage` | Run tests with coverage (`coverage/lcov.info` for SonarQube) |
| `npm run check:contrast` | Check that every theme colour pair meets WCAG 2.1 AA |

## Theme

`src/theme/theme.ts` holds the MUI theme (light and dark colour schemes, visibility levels,
calendar event colours). Run `npm run check:contrast` after changing any colour value.
