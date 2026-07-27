# 09 — Testing and quality

Tests are the first reusable workflow most teams standardize. The shared Java
Maven test workflow is represented by
[`../examples/shared-actions/.github/workflows/test-java-mvn.yml`](../examples/shared-actions/.github/workflows/test-java-mvn.yml).

## Reusable test workflow pattern

Put the common test job in the shared repo:

```yaml
name: test-java-mvn

on:
  workflow_call:
    inputs:
      java-version:
        type: string
        default: "21"
      test-command:
        type: string
        default: "mvn -B test"
      compose-file:
        type: string
        default: ""
      runner:
        type: string
        default: '["ubuntu-latest"]'

permissions:
  contents: read
  checks: write

jobs:
  test:
    runs-on: ${{ fromJson(inputs.runner) }}
    timeout-minutes: 30
    steps:
      - uses: actions/checkout@v4

      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: ${{ inputs.java-version }}
          cache: maven

      - name: Start integration dependencies
        if: inputs.compose-file != ''
        shell: bash
        run: |
          set -euo pipefail
          docker compose -f "${{ inputs.compose-file }}" up -d --wait --quiet-pull

      - name: Run tests
        shell: bash
        run: |
          set -euo pipefail
          ${{ inputs.test-command }}

      - name: Upload surefire reports
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: surefire-reports
          path: |
            **/target/surefire-reports/**
            **/target/failsafe-reports/**
          if-no-files-found: ignore

      - name: Upload compose logs
        if: always() && inputs.compose-file != ''
        shell: bash
        run: |
          set -euo pipefail
          mkdir -p build/service-logs
          docker compose -f "${{ inputs.compose-file }}" logs --no-color > build/service-logs/compose.log

      - name: Publish service logs
        if: always() && inputs.compose-file != ''
        uses: actions/upload-artifact@v4
        with:
          name: service-logs
          path: build/service-logs/**
          if-no-files-found: ignore
```

The workflow accepts a runner as JSON so consumers can pass either
`["ubuntu-latest"]` or self-hosted labels.

## Thin consumer workflow

```yaml
name: ci

on:
  pull_request:
  push:
    branches: [main]

permissions:
  contents: read
  checks: write

concurrency:
  group: ci-${{ github.event.pull_request.number || github.sha }}
  cancel-in-progress: true

jobs:
  test:
    uses: my-org/shared-actions/.github/workflows/test-java-mvn.yml@v1
    with:
      java-version: "21"
      test-command: "mvn -B verify"
      compose-file: "compose.yml"
    secrets: inherit
```

The service repo describes what is different; the shared repo defines how to
run tests consistently.

## Docker Compose for integration tests

`docker compose up -d --wait --quiet-pull` is useful in CI:

- `--wait` blocks until services with health checks are ready.
- `--quiet-pull` keeps logs readable.
- `-d` lets your test command run in the foreground.

```yaml
- name: Start dependencies
  shell: bash
  run: |
    set -euo pipefail
    docker compose -f compose.yml up -d --wait --quiet-pull
```

Add health checks to `compose.yml`; otherwise `--wait` cannot know when a
dependency is ready.

## Upload reports and logs

Artifacts make failed CI runs diagnosable after runners disappear.

```yaml
- name: Upload test artifacts
  if: always()
  uses: actions/upload-artifact@v4
  with:
    name: test-artifacts
    path: |
      **/target/surefire-reports/**
      **/target/failsafe-reports/**
      build/service-logs/**
    if-no-files-found: ignore
```

Use `if: always()` so the upload happens after test failures.

## JaCoCo to SonarQube

The quality workflow can call
[`../examples/shared-actions/.github/workflows/sonarqube-java-mvn.yml`](../examples/shared-actions/.github/workflows/sonarqube-java-mvn.yml)
after tests generate coverage.

```yaml
name: quality

on:
  pull_request:
  push:
    branches: [main]

permissions:
  contents: read

jobs:
  sonar:
    uses: my-org/shared-actions/.github/workflows/sonarqube-java-mvn.yml@v1
    with:
      java-version: "21"
      test-command: "mvn -B verify jacoco:report"
      coverage-path: "target/site/jacoco/jacoco.xml"
    secrets:
      SONAR_TOKEN: ${{ secrets.SONAR_TOKEN }}
```

Keep test execution and quality upload close together so the coverage file
matches the exact commit being analyzed.

## PR checks and required status checks

PR checks are workflow jobs that report success, failure, or neutral status.
Required status checks are repository branch-protection rules that prevent
merging until selected checks pass.

Recommended required checks:

| Check | Why require it? |
|---|---|
| `test` | Blocks broken code. |
| `helm-validate` | Blocks invalid deployment manifests. |
| `sonar` | Blocks quality gate failures when your organization uses them. |
| `selftest` in the shared repo | Prevents breaking reusable workflows for consumers. |

Rename jobs carefully. Branch protection matches the displayed job name.

## Test result annotations

GitHub can show failures inline when test results are converted to annotations.
One common approach is a report action:

```yaml
- name: Publish test report
  if: always()
  uses: dorny/test-reporter@v1
  with:
    name: Maven tests
    path: "**/target/surefire-reports/*.xml"
    reporter: java-junit
```

If your organization pins third-party actions, replace `@v1` with a full
commit SHA and a comment documenting the source tag.

## Try it yourself

Add a failing unit test, push a PR, and confirm the artifact contains the XML
report. Then fix the test and confirm the same required check turns green.
