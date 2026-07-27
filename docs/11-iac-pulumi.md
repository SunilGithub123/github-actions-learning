# 11 — Infrastructure as Code with Pulumi

Pulumi workflows manage cloud resources with the same review and audit trail as
application code. The shared examples are named `pulumi-plan.yml`,
`pulumi-apply.yml`, `pulumi-refresh.yml`, `pulumi-cancel.yml`, and
`pulumi-init-stacks.yml`.

## Same repo or separate repo?

| Model | Benefits | Trade-offs |
|---|---|---|
| IaC in the service repo | App and infrastructure changes are reviewed together; easy ownership. | More secrets and permissions in the service repo. |
| IaC in a separate platform repo | Central governance; easier reuse across services. | Requires cross-repo coordination and clear release process. |

For service-owned queues, buckets, and alarms, same-repo IaC is often simpler.
For shared clusters and networks, a separate repo is usually cleaner.

## `pulumi-plan.yml` for pull requests

The plan workflow previews changes and comments on the PR.

```yaml
name: pulumi-plan

on:
  workflow_call:
    inputs:
      stack:
        type: string
        required: true
      work-dir:
        type: string
        default: infra
    secrets:
      PULUMI_ACCESS_TOKEN:
        required: true

permissions:
  contents: read
  pull-requests: write
  id-token: write

jobs:
  plan:
    runs-on: ubuntu-latest
    timeout-minutes: 30
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with:
          node-version: "22"
          cache: npm
          cache-dependency-path: infra/package-lock.json
      - uses: aws-actions/configure-aws-credentials@v4
        with:
          role-to-assume: arn:aws:iam::<aws-account-id>:role/github-actions-pulumi-plan
          aws-region: <region>
      - name: Install dependencies
        working-directory: ${{ inputs.work-dir }}
        run: npm ci
      - name: Preview
        id: preview
        working-directory: ${{ inputs.work-dir }}
        env:
          PULUMI_ACCESS_TOKEN: ${{ secrets.PULUMI_ACCESS_TOKEN }}
        shell: bash
        run: |
          set -euo pipefail
          pulumi stack select "${{ inputs.stack }}"
          pulumi preview --diff --non-interactive | tee pulumi-preview.txt
      - name: Comment preview
        uses: actions/github-script@v7
        with:
          script: |
            const fs = require("fs");
            const body = "### Pulumi preview\n\n```text\n" +
              fs.readFileSync("${{ inputs.work-dir }}/pulumi-preview.txt", "utf8").slice(-60000) +
              "\n```";
            await github.rest.issues.createComment({
              owner: context.repo.owner,
              repo: context.repo.repo,
              issue_number: context.issue.number,
              body
            });
```

The comment gives reviewers the infrastructure diff without requiring them to
open logs.

## `pulumi-apply.yml` for merge and dispatch

Apply should run only from trusted refs or manual dispatch, and should use a
stronger cloud role than preview.

```yaml
name: pulumi-apply

on:
  workflow_call:
    inputs:
      stack:
        type: string
        required: true
      environment:
        type: string
        required: true
      work-dir:
        type: string
        default: infra
    secrets:
      PULUMI_ACCESS_TOKEN:
        required: true

permissions:
  contents: read
  id-token: write

jobs:
  apply:
    environment: ${{ inputs.environment }}
    runs-on: ubuntu-latest
    timeout-minutes: 45
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with:
          node-version: "22"
      - uses: aws-actions/configure-aws-credentials@v4
        with:
          role-to-assume: arn:aws:iam::<aws-account-id>:role/github-actions-pulumi-apply
          aws-region: <region>
      - run: npm ci
        working-directory: ${{ inputs.work-dir }}
      - name: Apply
        working-directory: ${{ inputs.work-dir }}
        env:
          PULUMI_ACCESS_TOKEN: ${{ secrets.PULUMI_ACCESS_TOKEN }}
        shell: bash
        run: |
          set -euo pipefail
          pulumi stack select "${{ inputs.stack }}"
          pulumi up --yes --non-interactive
```

Use GitHub environments to require reviewers before production applies.

## `pulumi-refresh.yml`

Refresh reconciles state with real cloud resources.

```yaml
name: pulumi-refresh

on:
  workflow_dispatch:
    inputs:
      stack:
        type: string
        required: true

permissions:
  contents: read
  id-token: write

jobs:
  refresh:
    runs-on: ubuntu-latest
    timeout-minutes: 30
    steps:
      - uses: actions/checkout@v4
      - uses: aws-actions/configure-aws-credentials@v4
        with:
          role-to-assume: arn:aws:iam::<aws-account-id>:role/github-actions-pulumi-apply
          aws-region: <region>
      - run: pulumi refresh --stack "${{ inputs.stack }}" --yes --non-interactive
        working-directory: infra
        env:
          PULUMI_ACCESS_TOKEN: ${{ secrets.PULUMI_ACCESS_TOKEN }}
```

Run refresh after emergency manual changes or provider drift.

## `pulumi-cancel.yml`

If a run is interrupted, a stack lock can remain.

```yaml
name: pulumi-cancel

on:
  workflow_dispatch:
    inputs:
      stack:
        type: string
        required: true

permissions:
  contents: read

jobs:
  cancel:
    runs-on: ubuntu-latest
    timeout-minutes: 10
    steps:
      - uses: actions/checkout@v4
      - run: pulumi cancel --stack "${{ inputs.stack }}" --yes
        working-directory: infra
        env:
          PULUMI_ACCESS_TOKEN: ${{ secrets.PULUMI_ACCESS_TOKEN }}
```

Restrict who can run this workflow; canceling an active update is disruptive.

## `pulumi-init-stacks.yml`

Initialize stacks explicitly instead of relying on first-run side effects.

```yaml
name: pulumi-init-stacks

on:
  workflow_dispatch:
    inputs:
      stacks:
        type: string
        required: true
        description: JSON array, for example ["dev01","staging","prod"]

permissions:
  contents: read

jobs:
  init:
    runs-on: ubuntu-latest
    timeout-minutes: 20
    strategy:
      matrix:
        stack: ${{ fromJson(inputs.stacks) }}
    steps:
      - uses: actions/checkout@v4
      - run: pulumi stack init "${{ matrix.stack }}" || true
        working-directory: infra
        env:
          PULUMI_ACCESS_TOKEN: ${{ secrets.PULUMI_ACCESS_TOKEN }}
```

Make stack creation an intentional operation with clear logs.

## State management

Pulumi Cloud is the easiest backend: it handles locking, history, and the web
UI. An S3 backend can work for organizations that need account-local state, but
you must configure encryption, access control, and locking expectations.

Never store state files in Git. State can contain resource IDs and sensitive
outputs.

## OIDC to AWS

Use `id-token: write` and assume a role with web identity:

```yaml
permissions:
  contents: read
  id-token: write

steps:
  - uses: aws-actions/configure-aws-credentials@v4
    with:
      role-to-assume: arn:aws:iam::<aws-account-id>:role/github-actions-pulumi-apply
      aws-region: <region>
```

The trust policy should restrict organization, repository, branch, and
environment as tightly as possible.

## Try it yourself

Create a Pulumi stack that manages one harmless resource, then open a PR and
inspect the plan comment. After merge, run apply through a protected
environment and confirm the state history records the update.
