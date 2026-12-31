# Run the platform locally

Starts the containerized platform with Docker Compose: the React client, the API gateway, the
Apprentis and Projets services, Keycloak and their databases. Only Git and Docker Desktop are
needed, not Java, Maven or Node.

Run every command from the repository root. They work in the Windows terminal (cmd or
PowerShell), macOS and Linux, except where noted.

## First start

1. Install [Git](https://git-scm.com/downloads) and
   [Docker Desktop](https://www.docker.com/products/docker-desktop/), then start Docker Desktop
   and wait until it is running.

2. Get the latest version of `main`:

   ```
   git clone https://github.com/Projet-SIGL/plateforme-sigl.git
   cd plateforme-sigl
   ```

   If you already have the project, use `git switch main` then `git pull`.

3. Create your configuration file. It must be named exactly `.env` and sit in `infra/`:

   ```
   copy infra\.env.example infra\.env
   ```

   On macOS and Linux: `cp infra/.env.example infra/.env`.

   The example values work as they are on your own machine. To choose your own passwords, edit
   `infra/.env` before the first start; `SIGL_DEMO_USER_PASSWORD` needs at least 12 characters
   with an upper case letter, a lower case letter and a digit. Git ignores this file: never commit
   it, and never reuse its passwords on staging or production.

4. Only if you already ran an older version of the stack, reset it. **This deletes all local data
   of the platform**:

   ```
   docker compose -f infra/docker-compose.yml down -v
   ```

5. Build and start everything. The first build downloads the dependencies and can take several
   minutes:

   ```
   docker compose -f infra/docker-compose.yml up -d --build
   ```

6. Check the containers. All of them must end up `healthy`:

   ```
   docker compose -f infra/docker-compose.yml ps
   ```

## Sign in

Open http://localhost:8080 and sign in with one of the demo accounts. They all share the password
set in `SIGL_DEMO_USER_PASSWORD` in your `infra/.env`.

| Account | Role |
|---|---|
| `demo-admin` | `ADMIN` |
| `demo-hr` | `HR` |
| `demo-management` | `MANAGEMENT` |
| `demo-project-manager` | `PROJECT_MANAGER` |
| `demo-apprentice` | `APPRENTICE` |
| `demo-master` | `MASTER` |
| `demo-collaborator` | `COLLABORATOR` |
| `demo-school` | `SCHOOL` |

| Address | What it is |
|---|---|
| http://localhost:8080 | Application |
| http://localhost:8081 | API gateway |
| http://localhost:8180/admin | Keycloak console (`KEYCLOAK_ADMIN_USER` and `KEYCLOAK_ADMIN_PASSWORD` in `infra/.env`) |

The other services are not in the Compose file yet, so the pages that depend on them cannot load
their data.

## Daily use

| Goal | Command |
|---|---|
| Stop, keeping the data | `docker compose -f infra/docker-compose.yml down` |
| Start again | `docker compose -f infra/docker-compose.yml up -d` |
| Update after a `git pull` | `docker compose -f infra/docker-compose.yml up -d --build` |
| Read the logs of one service | `docker compose -f infra/docker-compose.yml logs --tail=80 apprentis` |
| Start over, **deleting all local data** | `docker compose -f infra/docker-compose.yml down -v`, then `up -d --build` |

## Troubleshooting

| Symptom | Cause and fix |
|---|---|
| `set ... in infra/.env` | `infra/.env` is missing, misnamed (`.env.txt`) or older than `infra/.env.example`. List the files with `dir /a infra` (cmd), `dir -Force infra` (PowerShell) or `ls -a infra`, then add the missing variables. |
| `Cannot connect to the Docker daemon`, or an error mentioning `docker_engine` | Docker Desktop is not running. |
| `port is already allocated` | Another program uses port 8080, 8081 or 8180. Stop it, then run `up -d` again. |
| Keycloak stops with an `invalidPassword...` message | `SIGL_DEMO_USER_PASSWORD` is too weak. Fix it, then start over with `down -v`. |
| Keycloak shows `Invalid parameter: redirect_uri`, or a password changed in `infra/.env` is refused | The realm and the databases read these settings only when they are created. Start over with `down -v`. |

If it still fails, share the error and the logs with the team after checking that they contain no
password.

See also [`keycloak/README.md`](keycloak/README.md) for the realm settings and
[`../frontend/README.md`](../frontend/README.md) to develop the client with `npm run dev`.
