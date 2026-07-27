# 20 — Troubleshooting

Use this as a quick lookup when a workflow behaves differently than expected.

## Workflow was not found

Usually the `uses:` path or ref is wrong.

Check:

```yaml
uses: my-org/shared-actions/.github/workflows/test-java-mvn.yml@v1
```

The target workflow must exist at that path on the selected ref and must have
`on: workflow_call`.

## Resource not accessible by integration

The job token is missing permissions. Add the smallest required scope:

```yaml
permissions:
  contents: read
  pull-requests: write
```

Common missing scopes are `packages: write`, `issues: write`,
`pull-requests: write`, and `id-token: write`.

## Reusable workflow secret not visible

The reusable workflow must declare the secret:

```yaml
on:
  workflow_call:
    secrets:
      SONAR_TOKEN:
        required: true
```

The caller must pass it:

```yaml
secrets:
  SONAR_TOKEN: ${{ secrets.SONAR_TOKEN }}
```

Or use:

```yaml
secrets: inherit
```

Environment secrets are available only after the job enters the environment.

## `if:` expression always evaluates true

Do not wrap expressions in strings that become non-empty text:

```yaml
# Bad
if: "${{ github.event_name == 'pull_request' }}"

# Good
if: github.event_name == 'pull_request'
```

Also remember that `contains()` is substring-based; use stricter parsing when
commands need exact matches.

## Self-hosted runner does not pick up the job

Labels must match exactly, and `runs-on` should be an array for multiple
labels:

```yaml
runs-on: [self-hosted, linux, x64, docker]
```

When passing labels as reusable workflow input, parse JSON:

```yaml
on:
  workflow_call:
    inputs:
      runner:
        type: string
        default: '["ubuntu-latest"]'

jobs:
  test:
    runs-on: ${{ fromJson(inputs.runner) }}
```

Confirm the runner is online and assigned to the repository or organization.

## Docker says no space left on device

Self-hosted runners need cleanup. A safe scheduled maintenance job can prune
unused data:

```bash
docker system df
docker builder prune --force --filter "until=24h"
docker image prune --force
```

Do not prune while other jobs are building on the same machine. Prefer
ephemeral runners when possible.

## Cache never restores

The key may include files that always change.

Good:

```yaml
key: maven-${{ runner.os }}-${{ hashFiles('**/pom.xml') }}
```

Risky:

```yaml
key: maven-${{ runner.os }}-${{ github.run_id }}
```

Use restore keys for partial matches:

```yaml
restore-keys: |
  maven-${{ runner.os }}-
```

## `issue_comment` fires for issues

PR comments and issue comments share the same event. Guard PR-only jobs:

```yaml
if: github.event.issue.pull_request
```

Without this, commands like `deploy dev01` may be parsed on ordinary issues.

## Multi-arch manifest push fails

Common causes:

- One arch-specific image tag was not pushed.
- The manifest job ran before both build jobs completed.
- Registry login was missing in the manifest job.
- Tags were misspelled or constructed in a different order.

Use `needs`:

```yaml
needs: [build-amd64, build-arm64]
```

Then inspect the inputs:

```bash
docker manifest inspect ghcr.io/my-org/my-service:<sha>-amd64
docker manifest inspect ghcr.io/my-org/my-service:<sha>-arm64
```

## PR from fork cannot access secrets

This is expected. Forked PRs should not receive repository secrets.

Options:

- Skip secret-dependent jobs on forks.
- Run tests that do not need secrets.
- Require maintainer approval before running privileged jobs.
- Use `pull_request_target` only with extreme care, and never run untrusted PR
  code with secrets.

Example skip:

```yaml
if: github.event.pull_request.head.repo.fork == false
```

## Helm deploy hangs

Check rendered manifests and rollout status:

```bash
helm template my-service helm/ --values helm/values-dev01.yaml
kubectl -n my-service-dev01 rollout status deployment/my-service --timeout=5m
```

If `helm upgrade --wait` times out, inspect pod events and readiness probes.

## OIDC assume role fails

Check:

- Workflow has `permissions: id-token: write`.
- Role ARN and region are correct.
- Trust policy matches repo, ref, and environment.
- The job has entered the expected GitHub environment.

Print caller identity after authentication, but never print credentials.

## Required check disappeared

Branch protection tracks job names. If you rename `test` to `unit-test`, update
the required status checks in repository settings.

## "could not find action ./action-xyz"

A reusable workflow is trying to call a composite action with a relative
`uses: ./action-xyz` path. In a cross-repo call, that path resolves to the
consumer checkout, not the shared repo. Use an absolute reference such as
`my-org/shared-actions/action-xyz@v1`; see
[Reusable workflows](04-reusable-workflows.md#gotcha).

## "invalid input to reusable workflow: push"

The caller passed an input that the callee did not declare under
`on.workflow_call.inputs`. Align the names on both sides: either add the input
to the reusable workflow contract or remove it from the consumer call.

## "secret 'SONAR_TOKEN' not provided"

The reusable workflow declared `SONAR_TOKEN`, but the caller did not pass it.
Map it explicitly or inherit available secrets:

```yaml
secrets:
  SONAR_TOKEN: ${{ secrets.SONAR_TOKEN }}
```

```yaml
secrets: inherit
```

## "latest tag never appears"

The image tagging logic may only check one default branch, such as
`refs/heads/master`, while the repository publishes from `main`. Match both
`refs/heads/main` and `refs/heads/master`, and keep branch-specific tags for
non-default release flows.

## PR comment gets spammed

The comment-trigger workflow is creating a new status comment on every state
change. Update the trigger comment instead, using the comment id from the event
payload and replacing a known marker line.

## `~/.m2/settings.xml` leaked in logs

A token was written to Maven settings without masking or restrictive file
permissions. Mask derived values before use and lock the file down:

```bash
echo "::add-mask::$TOKEN"
chmod 600 ~/.m2/settings.xml
```

Delete generated settings at the end of the job when possible.

## arm64 job is actually amd64

`ubuntu-latest` currently selects an amd64 hosted runner. For real arm64 builds,
use a hosted arm label such as `ubuntu-24.04-arm`, or route the job to a
self-hosted runner label that represents arm64 hardware.

## Quick diagnostic commands

```bash
gh run list --limit 10
gh run view <run-id> --log-failed
gh workflow view ci.yml
```

The GitHub CLI is often faster than clicking through several pages.

## Two comment-trigger design patterns

There are two valid ways to wire PR-comment triggers, and mixing them causes
confusing failures.

**Pattern A — internal detect (single caller job).** The caller has one job
that always runs and delegates all "which comment did we see?" logic to a
regex step inside the reusable. Best when you have one artifact and one target.

**Pattern B — fan-out (one caller job per combo).** The caller has one job
per `(comment-phrase × environment × artifact)` combination, each with its own
`if: contains(...)` guard, all calling the same reusable with different
inputs and `callerGuarded: true`. Best when you have multiple artifacts or
several deploy environments — see
[`docs/12-pr-comment-triggers.md`](12-pr-comment-triggers.md#fan-out-pattern).

Common mistakes:

- **Fan-out job runs but wrong environment picked up.** You set an `if:` guard
  for `deploy staging` but forgot `callerGuarded: true`, so the reusable's
  regex sees `deploy dev01` earlier in the same comment and picks that env
  instead. Always pass `callerGuarded: true` in fan-out mode.
- **Job runs twice for the same comment.** You have both an internal-detect
  job and a fan-out job for the same phrase. Pick one pattern per
  `(phrase × artifact)` combo.
- **`docker push` only builds one image in a multi-artifact repo.** You used
  pattern A. Migrate to pattern B and add one job per artifact — see the
  commented `docker-push-migration` and `docker-push-bi` jobs in the example
  `comment.yml`.

