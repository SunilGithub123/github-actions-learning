# Reusable workflows

## What a reusable workflow is

A reusable workflow is a workflow that another workflow calls as a job. It is
defined with `on: workflow_call` and can contain full jobs, runners,
permissions, matrices, services, and environments.

Use reusable workflows to standardize pipeline phases such as test, quality,
container build, deployment, or release.

## `workflow_call`

```yaml
on:
  workflow_call:
    inputs:
      java-version:
        type: string
        required: true
    secrets:
      SONAR_TOKEN:
        required: false
```

A caller invokes it with `uses` at the job level:

```yaml
jobs:
  test:
    uses: my-org/shared-actions/.github/workflows/test-java-mvn.yml@v1
    with:
      java-version: '21'
```

<a id="gotcha"></a>

## Gotcha: composite refs inside reusable workflows

A reusable workflow runs in the caller's workflow context. If a reusable
workflow contains `uses: ./action-xyz`, that relative path resolves against the
**caller's** checkout, not the shared repository that provided the workflow.

```yaml
# WRONG — will fail when called from another repo
- uses: ./action-setup-java

# RIGHT — cross-repo absolute reference
- uses: my-org/shared-actions/action-setup-java@v1
```

The alternative is to check out `my-org/shared-actions` into a subpath first,
then call the composite action from that subpath:

```yaml
- uses: actions/checkout@v4
  with:
    repository: my-org/shared-actions
    ref: v1
    path: .shared-actions

- uses: ./.shared-actions/action-setup-java
```

That works, but it adds an extra checkout, requires careful ref management, and
is easier to break when paths change. Prefer the absolute cross-repo reference
because it is explicit, shorter, and versioned in the same `uses:` line.

## Inputs

Reusable workflow inputs support these types:

- `string`
- `boolean`
- `number`
- `choice` for `workflow_dispatch` inputs; for reusable calls, model choices as
  strings and validate them in a step

```yaml
on:
  workflow_call:
    inputs:
      java-version:
        type: string
        default: '21'
      run-tests:
        type: boolean
        default: true
      timeout:
        type: number
        default: 20
      environment:
        type: string
        default: dev01
```

## Secrets

Declare named secrets when the shared workflow only needs specific values:

```yaml
on:
  workflow_call:
    secrets:
      REGISTRY_PASSWORD:
        required: true
```

Caller:

```yaml
jobs:
  build:
    uses: my-org/shared-actions/.github/workflows/build-docker.yml@v1
    secrets:
      REGISTRY_PASSWORD: ${{ secrets.REGISTRY_PASSWORD }}
```

Use `secrets: inherit` when the called workflow should receive all secrets
available to the caller:

```yaml
jobs:
  test:
    uses: my-org/shared-actions/.github/workflows/test-java-mvn.yml@v1
    secrets: inherit
```

Explicit secrets are safer and clearer. `secrets: inherit` is convenient for
internal platforms, but it broadens the secret surface of the called workflow.

## Outputs

Workflow outputs are mapped from job outputs.

```yaml
on:
  workflow_call:
    outputs:
      image-tag:
        description: Image tag created by the workflow
        value: ${{ jobs.build.outputs.image-tag }}

jobs:
  build:
    runs-on: ubuntu-latest
    outputs:
      image-tag: ${{ steps.meta.outputs.image-tag }}
    steps:
      - id: meta
        run: echo "image-tag=sha-${{ github.sha }}" >> "$GITHUB_OUTPUT"
```

Caller:

```yaml
jobs:
  build:
    uses: my-org/shared-actions/.github/workflows/build-docker.yml@v1
  deploy:
    needs: build
    runs-on: ubuntu-latest
    steps:
      - run: echo "Deploy ${{ needs.build.outputs.image-tag }}"
```

## Nesting limits

Reusable workflows can call other reusable workflows, but the call chain is
limited. GitHub currently allows a caller plus up to three nested reusable
workflow levels. Keep nesting shallow so readers can trace behavior.

A practical rule: a consumer workflow calls shared reusable workflows, and
those reusable workflows call composite actions for step details.

## Fully worked example

`.github/workflows/test-java-mvn.yml` in `shared-actions`:

```yaml
name: Reusable Java Maven test

on:
  workflow_call:
    inputs:
      runner:
        description: JSON array of runner labels
        type: string
        default: '["ubuntu-latest"]'
      java-version:
        description: JDK version
        type: string
        default: '21'
      working-directory:
        description: Directory containing the Maven project
        type: string
        default: .
      test-command:
        description: Command that runs tests
        type: string
        default: ./mvnw verify
    secrets:
      REGISTRY_PASSWORD:
        required: false
    outputs:
      test-result:
        description: Test result summary
        value: ${{ jobs.test.outputs.test-result }}

permissions:
  contents: read
  checks: write

jobs:
  test:
    runs-on: ${{ fromJson(inputs.runner) }}
    timeout-minutes: 30
    outputs:
      test-result: ${{ steps.summary.outputs.test-result }}
    defaults:
      run:
        shell: bash
        working-directory: ${{ inputs.working-directory }}
    steps:
      - uses: actions/checkout@v4

      - uses: my-org/shared-actions/action-setup-java@v1
        with:
          java-version: ${{ inputs.java-version }}
          npm-token: ${{ secrets.REGISTRY_PASSWORD }}

      - name: Run tests
        run: ${{ inputs.test-command }}

      - name: Upload test reports
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: test-reports
          path: |
            ${{ inputs.working-directory }}/target/surefire-reports/**
            ${{ inputs.working-directory }}/target/failsafe-reports/**
          if-no-files-found: ignore

      - id: summary
        if: always()
        run: echo "test-result=${{ job.status }}" >> "$GITHUB_OUTPUT"
```

Consumer:

```yaml
jobs:
  test:
    uses: my-org/shared-actions/.github/workflows/test-java-mvn.yml@v1
    with:
      java-version: '21'
      runner: '["self-hosted", "my-large-x64-docker"]'
    secrets:
      REGISTRY_PASSWORD: ${{ secrets.REGISTRY_PASSWORD }}
```

## Try it yourself

Create a reusable workflow that accepts a `message` input and exposes a
`length` output. Call it from a local workflow, then print the output in a
second job.
