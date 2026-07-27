# Overview

## Why CI/CD

CI/CD turns delivery into a repeatable system. Instead of remembering manual
steps, every build, test, package, scan, and deploy action is described in
versioned files next to the code.

That gives a team:

- faster feedback on every pull request
- fewer hidden release steps
- repeatable deployments
- audit history in commits and workflow runs
- one place to improve quality and security controls

## Everything as code

The mindset is simple: if humans do it repeatedly, write it down as code.
Workflow files define the pipeline. Action files define reusable steps.
Environment rules define approval gates. Permission blocks define access.

This makes CI/CD reviewable in pull requests:

```yaml
name: CI
on:
  pull_request:
  push:
    branches: [master]

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - run: ./mvnw test
```

The file is small, but it already says when the pipeline runs, where it runs,
and which commands are trusted.

## Mental model

GitHub Actions has a few core objects:

- **Workflow**: a YAML file in `.github/workflows/`.
- **Event**: something that starts a workflow, such as `push` or `pull_request`.
- **Job**: a unit of work that runs on one runner.
- **Step**: one command or action inside a job.
- **Runner**: the machine that executes the job.
- **Action**: reusable step logic, either from a repository or local folder.

Think of it as:

```text
event -> workflow -> job -> step -> command/action
```

A workflow can have many jobs. Jobs can run in parallel by default, or in order
when you connect them with `needs`.

## What GitHub Actions gives you

Out of the box, GitHub gives you:

- workflow execution on hosted Linux, macOS, and Windows runners
- secrets and environment secrets
- logs, annotations, artifacts, and checks
- reusable marketplace actions
- `GITHUB_TOKEN` for repository automation
- concurrency controls
- matrix builds
- manual dispatch and reusable workflow calls
- OpenID Connect tokens for cloud federation

## What you build

You still design the delivery system:

- which checks are required before merge
- how to build and tag artifacts
- how secrets flow into jobs
- how environments are protected
- how teams reuse common workflow logic
- how failures are reported and retried
- how shared workflows are versioned

That is where a central actions repository helps.

## Two-repo topology preview

This learning path uses two generic repositories:

- `my-org/shared-actions`: shared reusable workflows and composite actions
- `my-org/my-service`: a consumer service with thin local workflows

The consumer keeps only service-specific configuration. The shared repository
holds standards for test, quality, packaging, deployment, and automation.

```mermaid
flowchart LR
  A[my-service<br/>.github/workflows/ci.yml] -->|uses| B[shared-actions<br/>.github/workflows/test-java-mvn.yml]
  B -->|uses| C[shared-actions<br/>action-setup-java/action.yml]
  C --> D[setup JDK]
  C --> E[configure Maven]
  C --> F[configure NPM auth]
```

The same idea in ASCII:

```text
my-service/.github/workflows/ci.yml
  calls -> my-org/shared-actions/.github/workflows/test-java-mvn.yml@v1
    uses -> my-org/shared-actions/action-setup-java@v1
      runs -> shell steps and setup actions
```

## Where to go next

Read [01-fundamentals.md](01-fundamentals.md) for workflow anatomy, then
continue through runners, composite actions, reusable workflows, and the
central/consumer repository design. Later chapters cover supply-chain security
([22-supply-chain-security.md](22-supply-chain-security.md)) and progressive
delivery ([23-progressive-delivery-and-rollback.md](23-progressive-delivery-and-rollback.md)), monorepo scale ([24-monorepo-and-scale.md](24-monorepo-and-scale.md)), and organization platform operations ([25-org-platform-operations.md](25-org-platform-operations.md)).
