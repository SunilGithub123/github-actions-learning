# GitHub Actions CI/CD — End‑to‑End Learning Path

A hands‑on, progressive learning resource for designing and building a
production‑grade CI/CD system on GitHub Actions, including a **shared
"central actions" repository** (reusable workflows + composite actions)
that any service repo can consume.

Everything here is **generic and self‑contained** — no company, product,
account, or hostname specifics. Replace tokens like `my-org`,
`my-service`, `<registry>`, `<aws-account-id>` with your own values.

---

## Who this is for

- Engineers new to GitHub Actions who want a solid mental model.
- Engineers who already write workflows and now need to design a
  **central actions repo** that scales across many service repos.
- Platform / DevEx teams standardizing CI/CD across an organization.

## What you'll learn

By the end you will be able to:

1. Explain the anatomy of a workflow, job, step, action, runner,
   environment, and concurrency group.
2. Choose between a **composite action** and a **reusable workflow**
   for a given problem.
3. Design a two‑repo topology: a *central* actions repo (`shared-actions`)
   and *thin* consumer repos (`my-service`) whose `ci.yml` is ~50 lines.
4. Build multi‑arch (amd64/arm64) Docker images, push to a registry, and
   tag by branch / PR / SHA.
5. Deploy to Kubernetes via Helm, split per environment (dev / staging /
   prod), and expose one‑click "restart" and "deploy" dispatch workflows.
6. Wire PR‑comment triggers (`deploy dev01`, `docker push`, …) that
   reply to the comment with status.
7. Manage IaC with Pulumi (`plan` / `apply` / `refresh` / `cancel`).
8. Harden with least‑privilege `permissions:`, OIDC to AWS, SHA pinning,
   `secrets: inherit`.
9. Version, test, and release the central actions repo itself.

---

## Layout

```
github-actions-learning/
├── docs/            ← read these in order
├── examples/
│   ├── shared-actions/   ← the generic "central" repo
│   └── my-service/       ← the generic "consumer" repo
└── cheatsheets/
```

## Recommended reading order

| # | Doc | What it covers |
|---|---|---|
| 00 | [Overview](docs/00-overview.md) | Why CI/CD, big picture, mental model |
| 01 | [Fundamentals](docs/01-fundamentals.md) | Workflow anatomy, triggers, jobs, steps, expressions, contexts |
| 02 | [Runners & environments](docs/02-runners-and-environments.md) | Hosted vs self‑hosted, environments, concurrency, matrix |
| 03 | [Composite actions](docs/03-composite-actions.md) | `action.yml`, inputs/outputs, `using: composite` |
| 04 | [Reusable workflows](docs/04-reusable-workflows.md) | `on: workflow_call`, `secrets: inherit`, outputs |
| 05 | [Composite vs reusable](docs/05-composite-vs-reusable.md) | Decision guide + comparison table |
| 06 | [Central actions repo](docs/06-central-actions-repo.md) | Folder layout, versioning, publishing |
| 07 | [Consumer repo](docs/07-consumer-repo.md) | Thin `ci.yml`, calling shared workflows |
| 08 | [Docker build & push](docs/08-docker-build-push.md) | Multi‑arch (amd64/arm64), registry auth, tagging |
| 09 | [Testing & quality](docs/09-testing-and-quality.md) | Test job pattern, caching, artifacts, SonarQube |
| 10 | [Deploy to Kubernetes (Helm)](docs/10-deploy-kubernetes-helm.md) | `helm-validate`, `deploy-k8s`, per‑env dispatch |
| 11 | [IaC with Pulumi](docs/11-iac-pulumi.md) | `plan` / `apply` / `refresh` / `cancel` / `init-stacks` |
| 12 | [PR‑comment triggers](docs/12-pr-comment-triggers.md) | `issue_comment` event, parsing, replying |
| 13 | [Releases & versioning](docs/13-release-versioning.md) | `mvn-release`, tags, changelog, branch strategy |
| 14 | [Secrets & security](docs/14-secrets-and-security.md) | `GITHUB_TOKEN`, OIDC, `secrets: inherit`, SHA pinning |
| 15 | [Caching & performance](docs/15-caching-and-performance.md) | `actions/cache`, retry, matrix parallelism |
| 16 | [Observability & debugging](docs/16-observability-and-debug.md) | Artifacts, logs, re‑runs, `act`, `actionlint` |
| 17 | [Versioning shared actions](docs/17-versioning-shared-actions.md) | `@master` vs `@vX` vs `@sha`, Renovate |
| 18 | [Testing the actions repo](docs/18-testing-the-actions-repo.md) | `selftest.yml`, fixtures, CI‑for‑CI |
| 19 | [Best practices](docs/19-best-practices.md) | Naming, DRY, permissions, timeouts, cancel‑in‑progress |
| 20 | [Troubleshooting](docs/20-troubleshooting.md) | Common errors and recipes |
| 21 | [Operations runbook](docs/21-operations-runbook.md) | Day-2 ops: release, roll back, breaking changes |
| 22 | [Supply-chain security](docs/22-supply-chain-security.md) | SLSA, keyless signing, SBOMs, provenance, and Trivy gates |
| 23 | [Progressive delivery and rollback](docs/23-progressive-delivery-and-rollback.md) | Rollout gates, canaries, deployments API, and rollback decisions |
| 24 | [Monorepo and scale patterns](docs/24-monorepo-and-scale.md) | Change routing, sharding, merge queues, and image promotion |
| 25 | [Organization platform operations](docs/25-org-platform-operations.md) | ARC fleets, DORA metrics, drift, updates, cost, and enforcement |

### Cheatsheets

- [Expressions & contexts](cheatsheets/expressions-and-contexts.md)
- [Triggers](cheatsheets/triggers.md)
- [Permissions](cheatsheets/permissions.md)
- [Glossary](cheatsheets/glossary.md)

### Runnable examples

- [`examples/shared-actions/`](examples/shared-actions/README.md) — the
  central repo, containing every composite action and reusable workflow
  referenced in the docs.
- [`examples/my-service/`](examples/my-service/README.md) — a minimal
  Java + Maven service whose `.github/workflows/ci.yml` is a thin file
  that calls the shared workflows.

---

## How to use this material

1. Read `docs/00-overview.md` → `docs/05-composite-vs-reusable.md`
   straight through — it takes ~45 minutes and gives you the mental
   model.
2. Open both example folders side by side. Trace one input from the
   consumer's `ci.yml` → into the shared reusable workflow → into a
   composite action → into a shell step.
3. Push the two examples to two GitHub repos of your own. Change the
   `uses:` refs to point at your fork of `shared-actions`. Open a PR
   on `my-service` and watch the pipeline run.
4. Work through the pattern docs (08–13) whenever you need that
   pattern in real life.

## Conventions used in every example

| Placeholder | Meaning |
|---|---|
| `my-org` | Your GitHub organization |
| `my-service` | A consumer repo |
| `shared-actions` | The central actions repo |
| `<registry>` | Your container registry, e.g. `ghcr.io/my-org` or `<aws-account-id>.dkr.ecr.<region>.amazonaws.com` |
| `<aws-account-id>` | Your AWS account ID (12 digits) |
| `<region>` | Your cloud region, e.g. `us-east-1` |
| `REGISTRY_PASSWORD` | Secret holding registry push credentials |
| `SONAR_TOKEN` | Secret holding a SonarQube auth token |

Never commit real values for any of these placeholders — always inject
them via GitHub **secrets** or **environments**.


git config user.name "SunilGithub123"

git push https://SunilGithub123:<PAT>@github.com/SunilGithub123/github-actions-learning.git main