# 23 — Progressive delivery and rollback

Progressive delivery reduces deployment risk by adding health gates between
build, rollout, promotion, and rollback.

## Deployment strategies

| Strategy | How it works | Tradeoff |
|---|---|---|
| Rolling | Gradually replaces old pods with new pods. | Simple, but old and new versions overlap. |
| Blue-green | Runs two full environments and switches traffic. | Fast rollback, but higher capacity cost. |
| Canary | Sends a small percentage to the new version, then promotes. | Best signal for high-traffic services, but needs traffic control. |

## Health gates

Use multiple gates because each detects different failures:

- `kubectl rollout status` confirms Kubernetes made the desired deployment
  available before the timeout.
- Smoke tests call `/health` or a critical read-only endpoint through the same
  path users take.
- SLO probes watch latency, error rate, saturation, or business metrics after a
  bake period.
- Timeouts prevent a stuck rollout from waiting forever.

## Auto-rollback triggers

A Helm-based workflow can capture the previous revision, run `helm upgrade`, wait
for rollout, run smoke tests, and call `helm rollback` if any gate fails. A
GitOps controller pattern delegates rollback to tools such as Argo CD or Flux,
which reconcile desired state and can detect drift from the declared revision.

## GitHub Deployments API

Deployment statuses create a timeline in the pull request and environment UI.
A workflow can mark a deployment `in_progress`, then `success`, `failure`, or
`inactive`. GitHub environments add approval gates, protected secrets, and an
audit trail for promotions from dev to staging to prod.

## Progressive delivery controllers

Use Argo Rollouts or Flagger when you need weighted traffic, metric analysis,
automatic promotion, or rollback based on SLOs. A simple reusable workflow is a
good teaching pattern, but controllers are better once canary rules become
service-specific or metric-driven.

## `deploy-k8s.yml` inputs

The reusable `deploy-k8s.yml` workflow includes:

- `strategy`: `rolling` by default, or `canary` for a staged rollout.
- `canaryPercent`: initial canary replica or traffic weight hint.
- `canaryBakeSeconds`: time to wait before promotion.
- `smokeTestCommand`: optional command such as a `/health` probe.
- `deploymentName`: Kubernetes deployment used by `kubectl rollout status`.
- `timeout`: rollout and Helm wait timeout.
- `verifySignature`, `imageDigest`, and `signatureIdentityRegexp`: supply-chain
  verification before rollout.

## Decision matrix

| Situation | Recommended strategy | Why |
|---|---|---|
| Stateless API with normal traffic | Rolling | Lowest operational complexity. |
| High-traffic service with observable user paths | Canary | Limits blast radius and validates real traffic. |
| Risky dependency or platform change | Canary with longer bake | Gives metrics time to reveal regressions. |
| Schema or data migration requiring strict cutover | Blue-green | Keeps rollback path clear if traffic switch fails. |
| Batch worker with idempotent jobs | Rolling | Workers can drain and restart gradually. |
| Low-traffic internal tool | Rolling plus smoke test | Canary may not get enough signal. |
