# 19 — Best practices

These conventions keep shared workflows readable, safe, and easy to consume.

## Use verb-based names

Prefer workflow names that describe the action:

- `test-java-mvn.yml`
- `build-docker.yml`
- `deploy-k8s.yml`
- `restart-k8s.yml`
- `pulumi-plan.yml`
- `mvn-release.yml`

Consistent names make `uses:` lines predictable.

## Prefer small inputs

Good:

```yaml
with:
  javaVersion: "21"
  testCommand: "mvn -B verify"
  composeCommand: "docker compose up -d --wait"
```

Avoid passing a large JSON blob that hides meaning and bypasses validation.
Small inputs are easier to document and version.

## Explicit permissions and timeouts

Every workflow and job should declare permissions and timeouts:

```yaml
permissions: {}

jobs:
  test:
    runs-on: ubuntu-latest
    timeout-minutes: 30
    permissions:
      contents: read
      checks: write
```

Timeouts prevent stuck jobs from consuming runner capacity forever.

- **Top-level `permissions: {}`** — start every workflow with an empty
  top-level permissions map. Then each job adds only the scopes it needs from a
  zero-permission baseline.

  ```yaml
  permissions: {}

  jobs:
    test:
      permissions:
        contents: read
        checks: write
  ```

- **`timeout-minutes:` on every job** — use `30` minutes as the default and up
  to `60` minutes for Docker builds or other heavy packaging work. Runaway jobs
  are especially expensive on self-hosted runners because they can block scarce
  capacity until someone intervenes.

  ```yaml
  jobs:
    build:
      runs-on: ubuntu-latest
      timeout-minutes: 60
  ```

- **Mask dynamic secrets with `::add-mask::`** — if a shell step derives a
  token, mask it before any command can echo it.

  ```yaml
  - name: Derive token
    shell: bash
    run: |
      set -euo pipefail
      TOKEN="$(./scripts/create-token.sh)"
      echo "::add-mask::$TOKEN"
      ./scripts/use-token.sh "$TOKEN"
  ```

## Concurrency for PR builds

```yaml
concurrency:
  group: ci-${{ github.event.pull_request.number || github.ref }}
  cancel-in-progress: true
```

Cancel stale runs so required checks represent the latest commit.

## Idempotent steps

Steps should be safe to repeat. Prefer commands that converge:

```bash
helm upgrade --install my-service helm/ --namespace my-service-dev01 --create-namespace
```

Avoid hidden global state on self-hosted runners. Clean work directories,
prune old Docker data intentionally, and never rely on files left by a previous
job.

## Bash safety

Use strict mode for shell scripts:

```yaml
- name: Safe script
  shell: bash
  run: |
    set -euo pipefail
    mvn -B test
```

`-e` stops on errors, `-u` catches unset variables, and `pipefail` catches
failed commands in pipelines.

## Avoid long inline scripts

Short glue is fine. Long logic belongs in versioned scripts:

```yaml
- name: Run release checks
  shell: bash
  run: ./scripts/release-checks.sh
```

Checked-in scripts can be tested locally, reviewed properly, and reused outside
GitHub Actions.

## Composite vs reusable workflow

Use a composite action when you need a bundle of steps inside one job:

```yaml
steps:
  - uses: my-org/shared-actions/action-setup-java@v1
```

Use a reusable workflow when you need to standardize whole jobs:

```yaml
jobs:
  test:
    uses: my-org/shared-actions/.github/workflows/test-java-mvn.yml@v1
```

Reusable workflows own `runs-on`, `permissions`, `environment`, and job
outputs. Composite actions do not.

## Keep consumers thin

Aim for consumer `ci.yml` files under about 100 lines. They should describe
service-specific values and call shared workflows:

```yaml
jobs:
  test:
    uses: my-org/shared-actions/.github/workflows/test-java-mvn.yml@v1
    with:
      javaVersion: "21"

  docker:
    needs: [test]
    uses: my-org/shared-actions/.github/workflows/build-docker.yml@v1
    with:
      imageName: ghcr.io/my-org/my-service
```

If every service repeats the same 40 lines, move those lines to the shared
repo.

## Review checklist

- Workflow name is verb-based.
- Inputs are small and documented.
- Permissions are least-privilege.
- Every job has `timeout-minutes`.
- PR workflows use concurrency.
- Shell steps use `set -euo pipefail`.
- Secrets are passed deliberately.
- Third-party actions are pinned according to policy.
