# Fundamentals

## Workflow file anatomy

Workflows live in `.github/workflows/*.yml` or `.yaml`.

```yaml
name: CI

on:
  push:
    branches: [master]
  pull_request:
  workflow_dispatch:

permissions:
  contents: read

concurrency:
  group: ci-${{ github.workflow }}-${{ github.ref }}
  cancel-in-progress: true

env:
  JAVA_VERSION: '21'

defaults:
  run:
    shell: bash
    working-directory: .

jobs:
  test:
    runs-on: ubuntu-latest
    timeout-minutes: 20
    steps:
      - uses: actions/checkout@v4
      - name: Run tests
        run: ./mvnw test
```

The top level describes when the workflow runs and what global defaults apply.
The `jobs` section describes the executable work.

## Top-level keys

### `name`

Displayed in the Actions UI and status checks.

```yaml
name: Pull Request CI
```

### `on`

Declares events that trigger the workflow.

```yaml
on:
  pull_request:
  push:
    branches: [master]
```

### `permissions`

Sets default `GITHUB_TOKEN` scopes for all jobs. Prefer least privilege.

```yaml
permissions:
  contents: read
  pull-requests: write
```

### `concurrency`

Prevents duplicate runs from competing.

```yaml
concurrency:
  group: ci-${{ github.event.pull_request.head.sha || github.sha }}
  cancel-in-progress: true
```

### `env`

Defines environment variables available to jobs and steps.

```yaml
env:
  SERVICE_NAME: my-service
```

### `defaults`

Sets defaults for `run` steps.

```yaml
defaults:
  run:
    shell: bash
    working-directory: services/api
```

### `jobs`

Contains one or more jobs.

```yaml
jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - run: echo "hello"
```

## Job keys

### `runs-on`

Selects the runner.

```yaml
runs-on: ubuntu-latest
```

For self-hosted labels:

```yaml
runs-on: [self-hosted, my-large-x64-docker]
```

### `needs`

Creates job dependencies.

```yaml
jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - run: ./mvnw test
  build:
    needs: test
    runs-on: ubuntu-latest
    steps:
      - run: docker build .
```

### `if`

Skips a job unless the expression is true.

```yaml
if: github.event_name == 'push'
```

### `strategy` and `matrix`

Runs a job multiple times with different values.

```yaml
strategy:
  fail-fast: false
  matrix:
    java: ['17', '21']
    os: [ubuntu-latest, windows-latest]
```

### `timeout-minutes`

Stops stuck jobs.

```yaml
timeout-minutes: 30
```

### `env`

Job-scoped variables.

```yaml
env:
  MAVEN_OPTS: -Dstyle.color=always
```

### `permissions`

Job-specific token scopes override workflow defaults for that job.

```yaml
permissions:
  contents: read
  id-token: write
```

### `outputs`

Expose values from steps to downstream jobs.

```yaml
outputs:
  image-tag: ${{ steps.meta.outputs.image-tag }}
```

### `steps`

The ordered list of commands and actions.

```yaml
steps:
  - uses: actions/checkout@v4
  - run: ./mvnw verify
```

## Step keys

### `name`

Human-readable label.

```yaml
- name: Run unit tests
  run: ./mvnw test
```

### `id`

Identifier used for outputs.

```yaml
- id: version
  run: echo "value=1.2.3" >> "$GITHUB_OUTPUT"
```

### `uses`

Calls an action.

```yaml
- uses: actions/setup-java@v4
  with:
    distribution: temurin
    java-version: '21'
```

### `run`

Runs shell commands.

```yaml
- run: |
    echo "Build"
    ./mvnw package
```

### `with`

Passes action inputs.

```yaml
with:
  cache: maven
```

### `env`

Step-scoped variables.

```yaml
env:
  SONAR_TOKEN: ${{ secrets.SONAR_TOKEN }}
```

### `if`

Skips a step conditionally.

```yaml
if: startsWith(github.ref, 'refs/tags/')
```

### `shell`

Selects the shell for a `run` step.

```yaml
shell: bash
```

### `working-directory`

Runs a command in a subdirectory.

```yaml
working-directory: service
```

### `continue-on-error`

Allows a step to fail without failing the job.

```yaml
continue-on-error: true
```

Use it sparingly, often for optional diagnostics.

## Event triggers

### `push`

```yaml
on:
  push:
    branches: [master]
```

### `pull_request`

```yaml
on:
  pull_request:
    types: [opened, synchronize, reopened]
```

### `workflow_dispatch`

```yaml
on:
  workflow_dispatch:
    inputs:
      environment:
        type: choice
        options: [dev01, dev02, staging]
        required: true
```

### `workflow_call`

```yaml
on:
  workflow_call:
    inputs:
      java-version:
        type: string
        required: true
```

### `schedule`

```yaml
on:
  schedule:
    - cron: '15 2 * * 1-5'
```

### `issue_comment`

```yaml
on:
  issue_comment:
    types: [created]
```

Use this for PR comment commands after checking that the issue is a pull
request.

### `release`

```yaml
on:
  release:
    types: [published]
```

## Expressions and contexts

Expressions use `${{ ... }}` and are evaluated by GitHub before the shell runs.

```yaml
if: github.event_name == 'pull_request'
```

Common contexts:

```yaml
${{ github.repository }}
${{ github.ref }}
${{ github.sha }}
${{ env.SERVICE_NAME }}
${{ inputs.java-version }}
${{ secrets.SONAR_TOKEN }}
${{ steps.version.outputs.value }}
${{ needs.build.outputs.image-tag }}
```

Common functions:

```yaml
${{ hashFiles('**/pom.xml') }}
${{ fromJson(inputs.runner) }}
${{ toJson(github.event) }}
${{ contains(github.event.comment.body, 'deploy') }}
${{ startsWith(github.ref, 'refs/heads/release-') }}
${{ always() }}
${{ success() }}
${{ failure() }}
${{ cancelled() }}
```

## `${{ }}` vs shell variables

`${{ }}` is evaluated by GitHub Actions before the step starts. `$VAR` is
evaluated by the shell while the command runs.

```yaml
- name: Compare evaluation layers
  env:
    REF_FROM_EXPRESSION: ${{ github.ref }}
  run: |
    echo "Expression value was injected before shell execution"
    echo "Shell reads it as $REF_FROM_EXPRESSION"
```

Use expressions for workflow decisions and contexts. Use shell variables for
command logic inside `run`.

## Setting outputs, env, and PATH

### Step outputs with `$GITHUB_OUTPUT`

```yaml
- id: meta
  run: echo "image-tag=pr-${{ github.event.number }}-${{ github.sha }}" >> "$GITHUB_OUTPUT"
```

Downstream steps read it with `${{ steps.meta.outputs.image-tag }}`.

### Environment variables with `$GITHUB_ENV`

```yaml
- run: echo "BUILD_MODE=ci" >> "$GITHUB_ENV"
- run: echo "mode is $BUILD_MODE"
```

### PATH entries with `$GITHUB_PATH`

```yaml
- run: echo "$HOME/.local/bin" >> "$GITHUB_PATH"
```

## Try it yourself

Create a workflow with `workflow_dispatch`, one `test` job, and one `summary`
job that depends on it. Set a step output in `test`, pass it through a job
output, and print it from `summary`.
