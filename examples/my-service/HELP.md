# my-service operations runbook

## Local development quickstart

```bash
mvn -B clean package
mvn spring-boot:run
curl http://localhost:8080/hello
curl http://localhost:8080/actuator/health
```

Run the service and its dependencies with Docker Compose:

```bash
mvn -B clean package
docker compose up --build --wait
```

Stop local containers when finished:

```bash
docker compose down --remove-orphans
```

## Running the test suite

```bash
mvn -B test
```

For a full local verification before opening a pull request:

```bash
mvn -B clean verify
docker compose up --build --wait
```

## Opening a PR — what CI does

The pull request workflow keeps this repository thin and delegates common logic
to `my-org/shared-actions`:

1. `test` runs Maven tests and starts Docker Compose dependencies.
2. `sonar` publishes quality and coverage data.
3. `helm-validate` validates the Kubernetes chart.
4. `docker` builds the image and pushes only from trusted main-branch runs.

## PR-comment triggers

Maintainers can comment on a pull request to fan-out into per-environment or
per-artifact jobs. Each command is handled by a dedicated job in
`.github/workflows/comment.yml` that carries its own `if: contains(...)` guard
and delegates to the shared `docker-comment-triggers.yml` reusable. See
[docs/12-pr-comment-triggers.md](../../docs/12-pr-comment-triggers.md#fan-out-pattern)
for the design rationale.

| Command | What happens |
|---|---|
| `deploy dev01` .. `deploy dev04` | Build the PR image and deploy to the matching dev namespace |
| `deploy staging` | Build and deploy to `staging` (protected environment) |
| `deploy uat` | Build and deploy to `uat` (protected environment) |
| `deploy prod` | Build and deploy to `prod` (requires reviewer approval) |
| `docker push` | Build and push every artifact for this repo (fan-out: main app image, plus any migration / batch-script images if configured) |
| `mvn release` | Run the shared Maven release workflow |

Notes:
- Commands are matched with `contains()`, so `please deploy dev01` also matches.
  Use an authorization check job (org membership) before honouring the command —
  see the docs link above.
- Multiple commands in the same comment run in parallel (`deploy dev01`
  alongside `docker push` fires both fan-out branches).
- Each job posts progress on the trigger comment by editing the marker line
  (`:whale:` → `:white_check_mark:` / `:red_circle:`) rather than spamming new
  comments.

## Manual deploys via the Actions UI

Use the Actions tab when you need an explicit, auditable operation:

- `deploy.yml` deploys a selected image tag to `dev01` through `prod`.
- `restart.yml` restarts the release in one environment.
- `release.yml` cuts a Maven release when that workflow exists in the consumer.

For deploys, enter an `imageTag` such as a git SHA or release tag that already
exists in `<registry>/my-service`.

## Rolling back

1. Re-tag the previously known-good image in `<registry>/my-service` using your
   registry tooling.
2. Run `deploy.yml` with the restored tag, or run `restart.yml` if the runtime
   already resolves the prior tag.
3. Watch the deployment rollout and health endpoint.
4. Open a follow-up issue to fix the bad version before the next release.

## Required GitHub secrets

| Secret | Required when | Purpose |
|---|---|---|
| `SONAR_TOKEN` | Quality scanning is enabled | Authenticates the Sonar scan. |
| `REGISTRY_PASSWORD` | Not using GHCR built-in authentication | Pushes and pulls images from `<registry>`. |
| `NPM_TOKEN` | Private packages are used | Installs private JavaScript packages during builds. |
| `PULUMI_ACCESS_TOKEN` | Infrastructure as Code workflows are enabled | Authenticates Pulumi operations. |

## Required GitHub environments

| Environment | Recommended protection rules |
|---|---|
| `dev01` | Allow maintainer self-approval; no wait timer. |
| `dev02` | Allow maintainer self-approval; no wait timer. |
| `dev03` | Allow maintainer self-approval; no wait timer. |
| `dev04` | Allow maintainer self-approval; no wait timer. |
| `staging` | Require at least one reviewer and successful CI. |
| `prod` | Require two reviewers, successful CI, and a deployment window. |

## Contact / escalation

- Service owner: `my-org/my-service-maintainers`
- Primary channel: `<team-channel>`
- Escalation path: `<on-call-or-ticket-queue>`
