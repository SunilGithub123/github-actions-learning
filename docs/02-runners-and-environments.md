# Runners and environments

## GitHub-hosted runners

GitHub-hosted runners are managed virtual machines. You choose an image with
`runs-on`:

```yaml
runs-on: ubuntu-latest
```

Common choices:

```yaml
runs-on: ubuntu-latest
runs-on: windows-latest
runs-on: macos-latest
```

Hosted runners include many preinstalled tools: Git, common language runtimes,
Docker on Linux, package managers, and cloud CLIs. The exact tool versions can
change, so pin critical tool versions with setup actions.

Cost depends on account plan, operating system, runner size, and minutes used.
Linux is usually the cheapest hosted option; macOS is usually more expensive.

## Self-hosted runners

Self-hosted runners are machines you manage. Use them when you need:

- private network access
- larger CPU, memory, or disk
- specialized tools or hardware
- Docker-in-Docker or privileged builds under your own controls
- predictable runner images

Example labels:

```yaml
runs-on: [self-hosted, my-large-x64-docker]
```

Labels describe capabilities. Runner groups can restrict which repositories may
use a set of runners.

Security caveats:

- never run untrusted pull request code on sensitive self-hosted runners
- isolate runner pools by trust level
- keep runner machines patched
- rotate machines or use ephemeral runners for high-risk jobs
- avoid placing broad cloud credentials directly on runner hosts

Autoscaling runner controllers can create ephemeral runners on demand. They are
powerful for larger organizations, but start with hosted runners unless you
need private infrastructure access or custom capacity.

## Passing runner labels as JSON

Reusable workflows cannot accept an array input directly. A common pattern is
to pass labels as a JSON string and decode them with `fromJson`.

Caller:

```yaml
jobs:
  test:
    uses: my-org/shared-actions/.github/workflows/test-java-mvn.yml@v1
    with:
      runner: '["self-hosted", "my-large-x64-docker"]'
```

Reusable workflow:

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
    steps:
      - uses: actions/checkout@v4
      - run: ./mvnw test
```

This keeps the shared workflow flexible without duplicating jobs for each
runner pool.

## GitHub Environments

Environments model deployment targets such as `dev01`, `staging`, and `prod`.
Create them in repository settings under **Environments**.

Environment features include:

- required reviewers
- wait timers
- environment secrets
- environment variables
- deployment protection rules
- deployment history

Example:

```yaml
jobs:
  deploy:
    runs-on: ubuntu-latest
    environment: prod
    steps:
      - run: ./scripts/deploy.sh
```

A job that targets `prod` waits for environment rules before running protected
steps.

## Environment secrets

Environment secrets are only available to jobs using that environment.

```yaml
jobs:
  deploy:
    environment: staging
    steps:
      - run: ./deploy.sh
        env:
          REGISTRY_PASSWORD: ${{ secrets.REGISTRY_PASSWORD }}
```

Use repository secrets for values needed everywhere, and environment secrets
for values tied to a deployment target.

## Concurrency groups

Concurrency prevents stale runs from deploying or wasting compute.

```yaml
concurrency:
  group: ci-${{ github.event.pull_request.head.sha || github.sha }}
  cancel-in-progress: true
```

Keying by PR head SHA is useful when a workflow can be started by comments or
manual dispatch against a PR. It groups runs for the same revision.

For deployment jobs, key concurrency by the environment, not the branch:

```yaml
concurrency:
  # The environment IS the shared resource — serialize regardless of ref
  group: deploy-${{ inputs.environment }}
  cancel-in-progress: false
```

The environment is the shared resource. If two refs deploy to the same target,
they still must not overlap.

## Matrix strategy

A matrix expands one job definition into many jobs.

```yaml
strategy:
  fail-fast: false
  matrix:
    java: ['17', '21']
    os: [ubuntu-latest, windows-latest]
```

Use `include` to add special combinations:

```yaml
strategy:
  matrix:
    include:
      - os: ubuntu-latest
        java: '21'
        profile: coverage
      - os: ubuntu-latest
        java: '17'
        profile: compatibility
```

Use `exclude` to remove invalid combinations:

```yaml
strategy:
  fail-fast: false
  matrix:
    java: ['17', '21']
    database: [postgres, none]
    exclude:
      - java: '17'
        database: none
```

`fail-fast: true` cancels in-progress matrix children after one fails. Use
`false` when you want all combinations to report results.

## Try it yourself

Create a dispatch workflow with an input named `runner` whose default is
`["ubuntu-latest"]`. Use `fromJson(inputs.runner)` in `runs-on`, then run it
once on hosted runners and once with your own self-hosted labels if available.

## Actions Runner Controller (ARC) for scale

Use GitHub-hosted runners when you want zero fleet operations, elastic capacity,
standard images, and simple billing. Use self-hosted runners through Actions
Runner Controller (ARC) when the pipeline needs private network access, lower
container egress, specialized CPU or memory shapes, arm64 parity, GPUs, or
predictable high-volume cost controls. ARC is a Kubernetes operator maintained
upstream in `actions/actions-runner-controller`.

ARC usually works best with explicit labels instead of a broad catchall:

```yaml
runs-on: [self-hosted, my-org, arc-runners]
```

Core ARC concepts:

- `RunnerScaleSet` defines a pool of GitHub Actions runners in Kubernetes.
- `AutoscalingListener` watches the Actions queue and asks Kubernetes to scale
  runner pods up and down.
- Ephemeral runners process one job and are then destroyed, which reduces
  cross-job state leakage.
- HRA (`HorizontalRunnerAutoscaler`) is the older scaling model you may still
  see in existing installations; prefer scale sets for new fleets.

Sizing starts with min/max runner counts. A nonzero minimum creates a warm pool
for cold-start-sensitive jobs, but every idle runner still costs node capacity.
Set maximums per pool so a noisy repository cannot consume the whole cluster.
Container mode is convenient for Docker-heavy builds, while pod mode gives each
job a Kubernetes pod boundary and can simplify workload isolation.

Security defaults matter more on self-hosted runners. Prefer rootless Docker,
BuildKit, or kaniko for image builds; isolate namespaces and service accounts;
apply Kubernetes NetworkPolicies; scope secrets to environments and jobs; and do
not let arbitrary jobs land on a generic `runs-on: self-hosted` label. For
runner hardening, this resource uses `step-security/harden-runner` in audit mode
for learning. Production fleets should move to `egress-policy: block` with an
explicit `allowed-endpoints` list once expected network calls are known.
