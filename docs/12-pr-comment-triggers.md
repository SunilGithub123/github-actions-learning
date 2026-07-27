# 12 — PR comment triggers

Comment triggers let maintainers type commands like `deploy dev01`,
`docker push`, `mvn release`, or `restart prod` on a pull request. The workflow
listens to `issue_comment` because GitHub PRs are also issues.

## The trigger

```yaml
name: comment-commands

on:
  issue_comment:
    types: [created]

permissions:
  contents: read
  pull-requests: read
  issues: write

jobs:
  guard:
    if: github.event.issue.pull_request
    runs-on: ubuntu-latest
    timeout-minutes: 10
    steps:
      - run: echo "This comment belongs to a pull request."
```

Do not grant the write permission for Actions when parsing comments. That scope
can cancel or rerun any workflow in the repository, which is far too broad for
this trigger.

The `if:` guard is essential. Without it, the workflow also runs on ordinary
issue comments.

## Get the PR head SHA

The `issue_comment` payload does not include the PR head SHA. Fetch the pull
request with `actions/github-script`.

```yaml
jobs:
  context:
    if: github.event.issue.pull_request
    runs-on: ubuntu-latest
    timeout-minutes: 10
    outputs:
      head-sha: ${{ steps.pr.outputs.head_sha }}
      head-ref: ${{ steps.pr.outputs.head_ref }}
    steps:
      - id: pr
        uses: actions/github-script@v7
        with:
          script: |
            const pr = await github.rest.pulls.get({
              owner: context.repo.owner,
              repo: context.repo.repo,
              pull_number: context.issue.number
            });
            core.setOutput("head_sha", pr.data.head.sha);
            core.setOutput("head_ref", pr.data.head.ref);
```

Use the SHA when checking out code so the command acts on the reviewed commit,
not whatever the branch points to later.

## Parse comment commands with `contains()`

Simple commands can use job-level `if:` guards.

```yaml
jobs:
  docker-push:
    if: github.event.issue.pull_request && contains(github.event.comment.body, 'docker push')
    runs-on: ubuntu-latest
    timeout-minutes: 30
    steps:
      - run: echo "Build and push Docker image"

  deploy-dev01:
    if: github.event.issue.pull_request && contains(github.event.comment.body, 'deploy dev01')
    runs-on: ubuntu-latest
    timeout-minutes: 30
    steps:
      - run: echo "Deploy to dev01"

  restart-prod:
    if: github.event.issue.pull_request && contains(github.event.comment.body, 'restart prod')
    environment: prod
    runs-on: ubuntu-latest
    timeout-minutes: 20
    steps:
      - run: echo "Restart prod"
```

For stricter parsing, use a script and validate the whole command instead of a
substring.

## Checkout the PR head

```yaml
jobs:
  docker-push:
    needs: [context]
    if: github.event.issue.pull_request && contains(github.event.comment.body, 'docker push')
    runs-on: ubuntu-latest
    timeout-minutes: 30
    steps:
      - uses: actions/checkout@v4
        with:
          ref: ${{ needs.context.outputs.head-sha }}
      - run: docker build .
```

This avoids accidentally building the base branch.

## Update the triggering comment

Use reactions or edit the comment body to show progress.

```yaml
- name: Mark command accepted
  uses: actions/github-script@v7
  with:
    script: |
      const body = `${context.payload.comment.body}\n\n🐋 Docker build started in run ${context.runId}.`;
      await github.rest.issues.updateComment({
        owner: context.repo.owner,
        repo: context.repo.repo,
        comment_id: context.payload.comment.id,
        body
      });

- name: Mark success
  if: success()
  uses: actions/github-script@v7
  with:
    script: |
      await github.rest.issues.createComment({
        owner: context.repo.owner,
        repo: context.repo.repo,
        issue_number: context.issue.number,
        body: "✅ Command completed successfully."
      });

- name: Mark failure
  if: failure()
  uses: actions/github-script@v7
  with:
    script: |
      await github.rest.issues.createComment({
        owner: context.repo.owner,
        repo: context.repo.repo,
        issue_number: context.issue.number,
        body: "❌ Command failed. Check the workflow logs."
      });
```

Editing the original comment keeps context together; adding a new comment makes
completion more visible.

## Access control by organization membership

Only trusted users should trigger deployments or releases.

```yaml
jobs:
  authorize:
    if: github.event.issue.pull_request
    runs-on: ubuntu-latest
    timeout-minutes: 10
    outputs:
      allowed: ${{ steps.check.outputs.allowed }}
    steps:
      - id: check
        uses: actions/github-script@v7
        with:
          script: |
            try {
              await github.rest.orgs.checkMembershipForUser({
                org: "my-org",
                username: context.payload.comment.user.login
              });
              core.setOutput("allowed", "true");
            } catch (error) {
              core.setOutput("allowed", "false");
            }

  deploy-dev01:
    needs: [authorize]
    if: needs.authorize.outputs.allowed == 'true' && contains(github.event.comment.body, 'deploy dev01')
    runs-on: ubuntu-latest
    timeout-minutes: 30
    steps:
      - run: echo "Authorized deploy"
```

For production, combine membership checks with GitHub environments and required
reviewers.

## Full command router example

```yaml
name: comment-commands

on:
  issue_comment:
    types: [created]

permissions:
  contents: read
  pull-requests: read
  issues: write
  packages: write
  id-token: write

jobs:
  pr-context:
    if: github.event.issue.pull_request
    runs-on: ubuntu-latest
    timeout-minutes: 10
    outputs:
      head-sha: ${{ steps.pr.outputs.head_sha }}
      allowed: ${{ steps.auth.outputs.allowed }}
    steps:
      - id: pr
        uses: actions/github-script@v7
        with:
          script: |
            const pr = await github.rest.pulls.get({
              owner: context.repo.owner,
              repo: context.repo.repo,
              pull_number: context.issue.number
            });
            core.setOutput("head_sha", pr.data.head.sha);
      - id: auth
        uses: actions/github-script@v7
        with:
          script: |
            try {
              await github.rest.orgs.checkMembershipForUser({
                org: "my-org",
                username: context.payload.comment.user.login
              });
              core.setOutput("allowed", "true");
            } catch {
              core.setOutput("allowed", "false");
            }

  docker-push:
    needs: [pr-context]
    if: needs.pr-context.outputs.allowed == 'true' && contains(github.event.comment.body, 'docker push')
    uses: my-org/shared-actions/.github/workflows/build-docker.yml@v1
    with:
      checkout-ref: ${{ needs.pr-context.outputs.head-sha }}
      image: ghcr.io/my-org/my-service
    secrets: inherit
```

This keeps command parsing in the consumer repo and heavy work in the shared
workflow.

## Fan-out pattern

The design above uses a **single job** in the caller with a `contains()` guard,
and delegates the "what does this comment mean" decision either to that job's
`if:` or to the reusable's internal detect step. That works well for repos with
one artifact and one target.

Real repos usually need to fan out into **multiple parallel jobs**, one per
`(comment-phrase × environment × artifact)` combination. For example, a
service repo that ships a main image, a database-migration image, and a batch-
script image wants a single `docker push` comment to build all three in
parallel — and wants `deploy staging`, `deploy uat`, `deploy prod` to each
have their own environment protection.

### Structure

```yaml
name: PR Comment Triggers

on:
  issue_comment:
    types: [created]

permissions: {}

jobs:
  # ---- deploy <env> commands ----
  deploy-dev01:
    if: ${{ github.event.issue.pull_request && contains(github.event.comment.body, 'deploy dev01') }}
    uses: my-org/shared-actions/.github/workflows/docker-comment-triggers.yml@v1
    with:
      imageName: 'my-service'
      dockerFile: './Dockerfile'
      context: '.'
      buildCommand: 'mvn -B -T1C -U clean install -DskipTests=true'
      javaVersion: '21'
      environment: 'dev01'
      timeout: '600'
      callerGuarded: true   # skip the reusable's internal regex, trust our env
    secrets: inherit

  deploy-staging:
    if: ${{ github.event.issue.pull_request && contains(github.event.comment.body, 'deploy staging') }}
    uses: my-org/shared-actions/.github/workflows/docker-comment-triggers.yml@v1
    with:
      imageName: 'my-service'
      dockerFile: './Dockerfile'
      context: '.'
      buildCommand: 'mvn -B -T1C -U clean install -DskipTests=true'
      javaVersion: '21'
      environment: 'staging'
      timeout: '900'
      callerGuarded: true
    secrets: inherit

  # ---- docker push (multi-artifact fan-out) ----
  docker-push-app:
    if: ${{ github.event.issue.pull_request && contains(github.event.comment.body, 'docker push') }}
    uses: my-org/shared-actions/.github/workflows/docker-comment-triggers.yml@v1
    with:
      imageName: 'my-service'
      dockerFile: './Dockerfile'
      context: '.'
      buildCommand: 'mvn -B -T1C -U clean install -DskipTests=true'
      javaVersion: '21'
      callerGuarded: true
    secrets: inherit

  docker-push-migration:
    if: ${{ github.event.issue.pull_request && contains(github.event.comment.body, 'docker push') }}
    uses: my-org/shared-actions/.github/workflows/docker-comment-triggers.yml@v1
    with:
      imageName: 'my-service-migration'
      dockerFile: './migration/Dockerfile'
      context: './migration'
      buildCommand: 'mvn package -pl migration -DskipTests=true'
      javaVersion: '21'
      callerGuarded: true
    secrets: inherit
```

The full runnable example lives at
[`../examples/my-service/.github/workflows/comment.yml`](../examples/my-service/.github/workflows/comment.yml).

### Internal-detect vs fan-out — decision rule

| Signal | Prefer internal-detect (single job) | Prefer fan-out (one job per combo) |
|---|---|---|
| Repo has 1 image, 1 target | ✔ | |
| Repo builds 2+ artifacts | | ✔ |
| More than one deploy environment reachable from PR comments | | ✔ |
| You want parallel builds when a single comment matches multiple patterns | | ✔ |
| You want each environment's job to be individually visible in the checks UI | | ✔ |
| You want the reusable to grow support for new commands without consumer changes | ✔ | |

Rule of thumb: **start with internal-detect, migrate to fan-out the moment you
add a second artifact or a third environment.** Both patterns share the same
reusable — the `callerGuarded: true` input toggles the behavior.

### Why `callerGuarded: true`

When the caller has already `if:`-guarded on a specific phrase, running the
reusable's regex detect step again is redundant and can confuse the deploy
environment resolution (e.g. `deploy dev01` matches, but the caller wanted to
deploy to `staging` for its own reasons). Setting `callerGuarded: true`:

- Skips the internal regex match
- Treats the caller's `environment` input as authoritative
- Always builds and (optionally) deploys — the caller's `if:` already vouched
  for the intent

## Try it yourself

Open a pull request and comment `docker push`. Confirm the workflow ignores
the same comment on a normal issue, then add an authorization check and test it
with a non-member account.
