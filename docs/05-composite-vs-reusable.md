# Composite actions vs reusable workflows

## Quick rule

If you need parallel jobs, permissions, environments, or a matrix, use a
reusable workflow. If you need to bundle repeated steps inside one job, use a
composite action.

## Comparison table

| Topic | Composite action | Reusable workflow |
|---|---|---|
| Scope | Steps inside an existing job | One or more jobs |
| Can start new job/runner | No | Yes |
| Secrets handling | Receives values passed as inputs or step env | Declares named secrets or uses `secrets: inherit` |
| Marketplace publishability | Yes, as an action | No, called as workflow file in a repo |
| Versioning | `uses: my-org/shared-actions/action-name@v1` | `uses: my-org/shared-actions/.github/workflows/name.yml@v1` |
| `permissions` block | Not available inside the action | Available at workflow and job level |
| `concurrency` | Not available inside the action | Available at workflow and job level |
| Matrix support | No | Yes, inside jobs |
| Can call other composites | Yes, from `runs.steps` | Yes, from job steps |
| Can call reusable workflows | No | Yes, at job level |
| Best for | Tool setup, metadata, repeated command groups | Test, build, deploy, release, quality gates |

## Decision tree

Ask these questions in order:

1. Do you need more than one job or parallel execution?
   - Yes → reusable workflow.
   - No → continue.
2. Do you need a different runner, environment, matrix, or permission set?
   - Yes → reusable workflow.
   - No → continue.
3. Are you only bundling setup commands and action calls inside one job?
   - Yes → composite action.
   - No → continue.
4. Do consumers need a status check for the whole phase?
   - Yes → reusable workflow.
   - No → composite action is usually enough.

Short version: if you need parallel jobs, use a reusable workflow; if you need
to bundle steps, use a composite action.

## Anti-patterns

### Whole pipeline in a composite

Avoid putting checkout, test, quality, Docker build, deploy, and notification
logic into one composite action. A composite cannot express job-level controls,
so you lose clear permissions, runner selection, environments, and parallelism.

Better:

```yaml
jobs:
  test:
    uses: my-org/shared-actions/.github/workflows/test-java-mvn.yml@v1
  build:
    needs: test
    uses: my-org/shared-actions/.github/workflows/build-docker.yml@v1
```

### Tiny reusable workflow for three shell steps

Avoid creating a reusable workflow just to group a few commands that always run
inside an existing job.

Better:

```yaml
steps:
  - uses: my-org/shared-actions/action-setup-java@v1
  - run: ./mvnw verify
```

### Hidden secret sprawl

Do not pass every secret everywhere by default. Prefer explicit secrets when a
workflow needs only one or two values.

```yaml
secrets:
  SONAR_TOKEN: ${{ secrets.SONAR_TOKEN }}
```

## Compose them together

The strongest pattern is a reusable workflow made of composite-action steps.

```yaml
jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: my-org/shared-actions/action-setup-java@v1
      - run: ./mvnw verify
```

The reusable workflow owns orchestration. The composite action owns repeated
step implementation.

## Try it yourself

Look at one repeated sequence in your workflows. If it is only setup steps,
make a composite action. If it needs its own runner, permissions, or job graph,
make a reusable workflow.
