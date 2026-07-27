# Consumer repo

## The thin `ci.yml` principle

A consumer repository should describe what is unique about the service and
call shared workflows for the common pipeline phases. The local workflow stays
short, reviewable, and easy to update.

The consumer owns values such as:

- service name
- Java version
- Dockerfile path
- Helm chart path
- test command
- deployment target list
- runner labels

The shared repository owns implementation.

> **Bootstrap shortcut:** Copy `examples/service-template/` when creating a new service.
> It contains the minimal CI, comment-trigger, deploy, Renovate, catalog, Dockerfile,
> and Maven placeholders needed to consume `my-org/shared-actions@v1`.

## Full annotated examples

`.github/workflows/ci.yml` in `my-service`:

```yaml
name: CI

on:
  pull_request:
    types: [opened, synchronize, reopened]
  push:
    branches: [master]

permissions:
  contents: read
  checks: write
  pull-requests: write

concurrency:
  group: ci-${{ github.event.pull_request.head.sha || github.sha }}
  cancel-in-progress: true

env:
  SERVICE_NAME: my-service

jobs:
  test:
    name: Test Java service
    uses: my-org/shared-actions/.github/workflows/test-java-mvn.yml@v1
    with:
      javaVersion: '21'
      workDir: .
      testCommand: ./mvnw verify
      runner: '["ubuntu-latest"]'
      outputFolder: target
      artifactName: maven-test-results

  sonar:
    name: Quality scan
    needs: test
    if: github.event_name == 'push' || !github.event.pull_request.head.repo.fork
    uses: my-org/shared-actions/.github/workflows/sonarqube-java-mvn.yml@v1
    with:
      javaVersion: '21'
      artifactName: maven-test-results
      workDir: .
      sonarHostUrl: https://sonarcloud.io
    secrets:
      SONAR_TOKEN: ${{ secrets.SONAR_TOKEN }}

  helm-validate:
    name: Validate Helm chart
    needs: test
    uses: my-org/shared-actions/.github/workflows/helm-validate.yml@v1

  docker-build:
    name: Build container image
    needs: [test, helm-validate]
    if: github.event_name == 'push' || !github.event.pull_request.head.repo.fork
    uses: my-org/shared-actions/.github/workflows/build-docker.yml@v1
    permissions:
      contents: read
      packages: read
      id-token: write
    with:
      sha: ${{ github.sha }}
      imageName: <registry>/my-service
      dockerFile: Dockerfile
      context: .
      buildCommand: ./mvnw -B package -DskipTests
      registry: <registry>
      javaVersion: '21'
    secrets:
      REGISTRY_PASSWORD: ${{ secrets.REGISTRY_PASSWORD }}
```

> **Never use `@main`/`@master` in consumers.** Use `@vMAJOR` (moving tag) or a
> pinned SHA.
>
> PR test/sonar jobs must not have `id-token: write` in scope; scope OIDC only
> to jobs that need it.

Why this works:

- local YAML names the service and paths
- each phase is a reusable workflow job
- secret access is limited to jobs that need it
- forked PRs skip jobs that require trusted secrets
- concurrency cancels stale runs for the same revision

`.github/workflows/comment.yml` for PR comment commands:

```yaml
name: PR Comment Triggers

on:
  issue_comment:
    types: [created]

permissions: {}

jobs:
  deploy-dev01:
    if: ${{ github.event.issue.pull_request && contains(github.event.comment.body, 'deploy dev01') }}
    uses: my-org/shared-actions/.github/workflows/docker-comment-triggers.yml@v1
    with:
      imageName: my-service
      dockerFile: ./Dockerfile
      context: .
      buildCommand: mvn -B -T1C -U clean install -DskipTests=true
      javaVersion: '21'
      environment: dev01
      timeout: '600'
      callerGuarded: true
    secrets: inherit

  docker-push-app:
    if: ${{ github.event.issue.pull_request && contains(github.event.comment.body, 'docker push') }}
    uses: my-org/shared-actions/.github/workflows/docker-comment-triggers.yml@v1
    with:
      imageName: my-service
      dockerFile: ./Dockerfile
      context: .
      buildCommand: mvn -B -T1C -U clean install -DskipTests=true
      javaVersion: '21'
      callerGuarded: true
    secrets: inherit
```

The fan-out pattern keeps each command/environment as its own visible job while
using the reusable's actual camelCase inputs.

`.github/workflows/deploy.yml` for manual deployments:

```yaml
name: Deploy

on:
  workflow_dispatch:
    inputs:
      environment:
        description: Target environment
        required: true
        type: choice
        options: [dev01, dev02, dev03, dev04, staging, uat, prod]
      imageTag:
        description: Image tag to deploy
        required: true
        type: string

permissions: {}

jobs:
  deploy:
    name: Deploy ${{ inputs.environment }}
    uses: my-org/shared-actions/.github/workflows/deploy-k8s.yml@v1
    permissions:
      contents: read
      deployments: write
      id-token: write
    with:
      awsAccountId: <aws-account-id>
      awsRegion: <region>
      roleName: my-service-deployer
      clusterName: my-cluster-${{ inputs.environment }}
      imageName: <registry>/my-service
      imageTag: ${{ inputs.imageTag }}
      namespace: my-service-${{ inputs.environment }}
      releaseName: my-service
      valuesFile: helm/values-${{ inputs.environment }}.yaml
    secrets: inherit
```

Only the deploy job receives OIDC because it assumes the cloud role.

## Local steps vs shared logic

Keep a step local when it is truly service-specific:

```yaml
jobs:
  generate-client:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - run: ./scripts/generate-client.sh
```

Move logic into `shared-actions` when:

- several repositories copy the same commands
- the logic encodes a standard
- permissions or secrets need central review
- failure handling should be consistent

## Local override pattern

Sometimes one service needs something unique. Add a local job around the shared
jobs rather than forking shared workflows immediately.

```yaml
jobs:
  precheck:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - run: ./scripts/service-specific-check.sh

  test:
    needs: precheck
    uses: my-org/shared-actions/.github/workflows/test-java-mvn.yml@v1
    with:
      javaVersion: '21'
```

If three services need the same override, promote it to the shared repository.

## Fork handling

Pull requests from forks do not receive most repository secrets. Gate secret
using jobs:

```yaml
if: github.event_name == 'push' || !github.event.pull_request.head.repo.fork
```

For `issue_comment`, the event shape is different. Check that the comment is on
a PR and that the actor is trusted before running privileged commands.

```yaml
if: github.event.issue.pull_request && startsWith(github.event.comment.body, 'deploy ')
```

## Push vs PR conditions

Use push for publishing and deployment. Use PR for validation.

```yaml
if: github.event_name == 'push' && github.ref == 'refs/heads/master'
```

Use PR metadata for preview tags:

```yaml
with:
  image-tag: pr-${{ github.event.pull_request.number }}-${{ github.event.pull_request.head.sha }}
```

Use SHA tags for immutable builds:

```yaml
with:
  image-tag: sha-${{ github.sha }}
```

## Try it yourself

Write a `ci.yml` for a service with three jobs: test, quality scan, and image
build. Keep only service names and paths in the consumer file, and push all
implementation details into reusable workflow calls.
