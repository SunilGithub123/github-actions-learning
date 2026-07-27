# 16 — Observability and debugging

Good workflows leave evidence. When a run fails, you should know which command
failed, what inputs it used, and where to find reports.

## Reading workflow logs

Start from the failed job, then expand the failed step. Use log groups to make
long scripts easier to scan:

```yaml
- name: Build with grouped logs
  shell: bash
  run: |
    set -euo pipefail
    echo "::group::Maven version"
    mvn --version
    echo "::endgroup::"
    echo "::group::Run tests"
    mvn -B test
    echo "::endgroup::"
```

Avoid printing secrets or full environment dumps.

## Debug logging

Create repository or organization variables:

- `ACTIONS_STEP_DEBUG` = `true`
- `ACTIONS_RUNNER_DEBUG` = `true`

These values are not sensitive, so variables are a better fit than secrets.
Authorized maintainers can toggle debugging without secret-rotation ceremony.
Use these only while diagnosing because logs become much noisier.

## Upload artifacts

Artifacts preserve files after the runner is gone:

```yaml
- name: Upload diagnostics
  if: always()
  uses: actions/upload-artifact@v4
  with:
    name: diagnostics
    path: |
      **/target/surefire-reports/**
      build/service-logs/**
      screenshots/**
    if-no-files-found: ignore
    retention-days: 7
```

Common artifacts include test XML, service logs, browser screenshots, rendered
Kubernetes YAML, and coverage reports.

## Job summaries

Write Markdown to `$GITHUB_STEP_SUMMARY`:

```yaml
- name: Summarize deployment
  shell: bash
  run: |
    set -euo pipefail
    {
      echo "## Deployment"
      echo ""
      echo "- Environment: dev01"
      echo "- Image: ghcr.io/my-org/my-service:${GITHUB_SHA}"
      echo "- Status: success"
    } >> "$GITHUB_STEP_SUMMARY"
```

Summaries are easier to read than digging through raw logs.

## Re-running failures

GitHub supports:

- Re-run all jobs.
- Re-run failed jobs.
- Re-run with debug logging.

Prefer re-running failed jobs when the failure is likely flaky. Re-run all jobs
when earlier jobs produced artifacts or outputs consumed by later jobs.

## Local runs with `act`

Install:

```bash
brew install act
```

Run a workflow locally:

```bash
act pull_request -W .github/workflows/ci.yml
```

Pass secrets from a local file:

```bash
act -s SONAR_TOKEN=example pull_request -W .github/workflows/quality.yml
```

Gotchas:

- `secrets: inherit` is a GitHub feature; model needed secrets explicitly.
- Self-hosted runner labels need mapping, for example `-P self-hosted=ubuntu-latest`.
- Service containers and Docker-in-Docker may behave differently locally.
- OIDC cloud authentication usually needs a separate local credential path.

Use `act` for quick syntax and script checks, not as a perfect GitHub-hosted
runner emulator.

## Lint with `actionlint`

Install:

```bash
brew install actionlint
```

Run:

```bash
actionlint
```

Wire it into the shared repo CI:

```yaml
name: workflow-lint

on:
  pull_request:
  push:
    branches: [main]

permissions:
  contents: read

jobs:
  actionlint:
    runs-on: ubuntu-latest
    timeout-minutes: 10
    steps:
      - uses: actions/checkout@v4
      - name: Install actionlint
        shell: bash
        run: |
          set -euo pipefail
          bash <(curl -sSL https://raw.githubusercontent.com/rhysd/actionlint/main/scripts/download-actionlint.bash)
          echo "$PWD" >> "$GITHUB_PATH"
      - run: actionlint
```

Add this to the shared actions repo so reusable workflows are checked before
they are versioned.

## Debug checklist

| Symptom | First place to look |
|---|---|
| Step skipped unexpectedly | The rendered `if:` expression and event payload. |
| Secret appears empty | Secret scope and environment approval state. |
| Reusable workflow not found | `uses:` owner, repo, path, and ref. |
| Docker build slow | Cache hit logs and Dockerfile layer order. |
| Deploy hung | Helm `--wait` output and Kubernetes rollout status. |

## Try it yourself

Add a job summary to a test workflow and upload surefire reports on failure.
Then run `act` against a simple workflow and note which GitHub features need
local substitutes.
