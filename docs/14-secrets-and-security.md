# 14 — Secrets and security

CI/CD systems handle source code, credentials, artifacts, and deployment
authority. Secure defaults matter more than clever workflows.

## Never inline user inputs into `run:` / `script:` blocks

Do not place attacker-influenced expressions directly inside shell or script
bodies. An attacker who can influence values such as `${{ inputs.* }}`,
`${{ github.event.comment.body }}`, issue or pull-request titles/bodies, or
`${{ github.head_ref }}` can add shell metacharacters and run arbitrary commands
with any secrets available to that step, including credentials obtained through
OIDC.

Bad `run:` example:

```yaml
- run: echo "Deploying ${{ inputs.imageTag }}"
```

Good `run:` example:

```yaml
- env:
    IMAGE_TAG: ${{ inputs.imageTag }}
  run: echo "Deploying $IMAGE_TAG"
```

Bad `script:` example:

```yaml
- uses: actions/github-script@v7
  with:
    script: |
      const body = `${{ github.event.comment.body }}`;
```

Good `script:` example:

```yaml
- uses: actions/github-script@v7
  env:
    COMMENT_BODY: ${{ github.event.comment.body }}
  with:
    script: |
      const body = process.env.COMMENT_BODY;
```

`actionlint` flags this class of bug as a shell command in a `run:` block using
an expression variable. Expressions in `if:`, `with:`, and `uses:` are safe
zones because they are not interpreted as shell or JavaScript source by the
step.

## `GITHUB_TOKEN`

GitHub creates a `GITHUB_TOKEN` for each workflow run. It can read repository
contents by default and can be granted additional scopes such as packages,
pull requests, issues, deployments, and id-token.

Set permissions explicitly at the workflow level:

```yaml
permissions:
  contents: read
  pull-requests: write
```

Override them per job when only one job needs more authority:

```yaml
permissions:
  contents: read

jobs:
  test:
    permissions:
      contents: read
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

  publish:
    permissions:
      contents: read
      packages: write
    runs-on: ubuntu-latest
    steps:
      - run: echo "Publish package"
```

Least privilege makes accidental token misuse less damaging.

## Secret scopes

| Scope | Use when | Notes |
|---|---|---|
| Repository secrets | One repo needs the value. | Simple and local. |
| Environment secrets | Value is tied to `dev01`, `staging`, or `prod`. | Can be protected by reviewers. |
| Organization secrets | Many repos need the same value. | Restrict selected repositories. |

Prefer environment secrets for deploy credentials because GitHub can delay
access until approvals complete.

## Secrets in reusable workflows

A reusable workflow must declare secrets it expects:

```yaml
on:
  workflow_call:
    secrets:
      SONAR_TOKEN:
        required: true
```

The consumer can map secrets explicitly:

```yaml
jobs:
  sonar:
    uses: my-org/shared-actions/.github/workflows/sonarqube-java-mvn.yml@v1
    secrets:
      SONAR_TOKEN: ${{ secrets.SONAR_TOKEN }}
```

Or inherit all available secrets:

```yaml
jobs:
  deploy:
    uses: my-org/shared-actions/.github/workflows/deploy-k8s.yml@v1
    secrets: inherit
```

Explicit mapping is more auditable. `secrets: inherit` is convenient when a
shared workflow needs several environment-specific secrets.

## OIDC to cloud providers

OIDC replaces long-lived cloud keys with short-lived credentials. For AWS:

```yaml
name: deploy

on:
  push:
    branches: [main]

permissions:
  contents: read
  id-token: write

jobs:
  deploy:
    runs-on: ubuntu-latest
    environment: prod
    timeout-minutes: 30
    steps:
      - uses: actions/checkout@v4
      - uses: aws-actions/configure-aws-credentials@v4
        with:
          role-to-assume: arn:aws:iam::<aws-account-id>:role/github-actions-prod-deploy
          aws-region: <region>
      - name: Verify caller
        shell: bash
        run: |
          set -euo pipefail
          aws sts get-caller-identity
```

The cloud role trust policy should restrict `sub` claims to your organization,
repository, branch, and environment. GCP and Azure have equivalent workload
identity federation patterns.

## Pin third-party actions

Tags can move. Full commit SHAs are immutable:

```yaml
# actions/checkout@v4.2.2
- uses: actions/checkout@11bd71901bbe5b1630ceea73d27597364c9af683
```

The comment preserves readability while the SHA provides auditability.

## Fork safety

Pull requests from forks do not receive repository secrets by default. This is
expected and protective.

Be careful with `pull_request_target`: it runs in the base repository security
context. Do not check out and execute untrusted PR code in a job that has
secrets or write permissions.

Safer pattern:

```yaml
on:
  pull_request:

jobs:
  test:
    if: github.event.pull_request.head.repo.fork == false
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - run: mvn -B test
```

Skip secret-dependent jobs for forks or require maintainer approval before
running them.

## Auditing tools

| Tool | Purpose |
|---|---|
| `actionlint` | Static checks for workflow syntax and expressions. |
| `zizmor` | Security analysis for GitHub Actions workflows. |
| `pinact` | Helps pin action references to immutable SHAs. |

Wire these into the shared actions repo so reusable patterns are checked
before consumers adopt them.

```yaml
name: lint-workflows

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
      - uses: reviewdog/action-actionlint@v1
```

## Signed commits and provenance

Use branch protection to require signed commits when your organization needs
strong author identity. For artifacts, consider SLSA provenance and GitHub
artifact attestations:

```yaml
permissions:
  contents: read
  id-token: write
  attestations: write

steps:
  - uses: actions/attest-build-provenance@v2
    with:
      subject-path: target/my-service.jar
```

Provenance links an artifact back to the workflow, commit, and build identity.

## Required secrets per reusable workflow

Use this as a consumer setup checklist. Required secrets must be present in the
caller repository or environment and passed explicitly, unless the caller uses
`secrets: inherit`.

| Workflow | Required secrets | Optional secrets |
|---|---|---|
| `test-java-mvn` | None | `ghToken` for private packages |
| `test-node` | None | `NPM_TOKEN` for private packages |
| `sonarqube-java-mvn` | `SONAR_TOKEN` | `SONAR_HOST_URL` if not supplied as an input default |
| `sonarqube-node` | `SONAR_TOKEN` | `SONAR_HOST_URL`, `NPM_TOKEN` |
| `build-docker` | Registry password when pushing to a private registry | Registry user, `NPM_TOKEN` |
| `docker-comment-triggers` | Registry password when building or deploying from comments | Registry user |
| `deploy-k8s` | None when using OIDC | Kubeconfig or cloud token only for non-OIDC clusters |
| `restart-k8s` | None when using OIDC | Kubeconfig or cloud token only for non-OIDC clusters |
| `deploy-region` | None when using OIDC | Kubeconfig or cloud token only for non-OIDC clusters |
| `mvn-release` | None | `ghToken` when the default token cannot push release commits or tags |
| `pulumi-plan` | `PULUMI_ACCESS_TOKEN` | `NPM_TOKEN` |
| `pulumi-apply` | `PULUMI_ACCESS_TOKEN` | `NPM_TOKEN` |
| `pulumi-refresh` | `PULUMI_ACCESS_TOKEN` | `NPM_TOKEN` |
| `pulumi-cancel` | `PULUMI_ACCESS_TOKEN` | None |
| `pulumi-init-stacks` | `PULUMI_ACCESS_TOKEN` | `NPM_TOKEN` |
| `image-mirror` | Source and target registry credentials when either registry is private | None for public-to-public copies |

Document the same list near each reusable workflow's `workflow_call` block so
consumers can discover missing setup before the first run.

## SHA-pinning third-party actions (with pinact)

Pin third-party actions to full commit SHAs and keep the human-readable version
as a comment. This avoids silently accepting a moved tag while preserving review
clarity.

```yaml
# Before
- uses: actions/checkout@v4

# After (pinned by SHA, comment retains version for readability)
- uses: actions/checkout@11bd71901bbe5b1630ceea73d27597364c9af683 # v4.2.2
```

Automate this with
[`pinact`](https://github.com/suzuki-shunsuke/pinact) or
[`ratchet`](https://github.com/sethvargo/ratchet), and run the tool in the
shared actions repo so consumers inherit pinned references.

## OIDC trust policy templates

Use OIDC trust conditions that bind a cloud role to one repository and one
protected environment. Avoid wildcards in `sub`; broad patterns let unrelated
workflows request production credentials.

> Least privilege: make `sub` as narrow as possible, usually
> `repo:my-org/my-service:environment:prod`, and pair it with the expected
> audience for that cloud provider.

### AWS IAM role trust policy

```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Principal": {
        "Federated": "arn:aws:iam::<aws-account-id>:oidc-provider/token.actions.githubusercontent.com"
      },
      "Action": "sts:AssumeRoleWithWebIdentity",
      "Condition": {
        "StringEquals": {
          "token.actions.githubusercontent.com:aud": "sts.amazonaws.com",
          "token.actions.githubusercontent.com:sub": "repo:my-org/my-service:environment:prod"
        }
      }
    }
  ]
}
```

### GCP Workload Identity Federation

Provider mapping and condition:

```yaml
attributeMapping:
  google.subject: assertion.sub
  attribute.repository: assertion.repository
  attribute.environment: assertion.environment
attributeCondition: >-
  assertion.aud == "https://iam.googleapis.com/projects/<project-number>/locations/global/workloadIdentityPools/github/providers/github" &&
  assertion.sub == "repo:my-org/my-service:environment:prod"
```

Service account IAM binding:

```yaml
role: roles/iam.workloadIdentityUser
members:
  - principal://iam.googleapis.com/projects/<project-number>/locations/global/workloadIdentityPools/github/subject/repo:my-org/my-service:environment:prod
```

### Azure federated credential

```json
{
  "name": "my-service-prod",
  "issuer": "https://token.actions.githubusercontent.com",
  "subject": "repo:my-org/my-service:environment:prod",
  "audiences": [
    "api://AzureADTokenExchange"
  ]
}
```

## pull_request_target and fork PR safety

`pull_request_target` runs in the base repository context. That means it can
receive write-scoped tokens and secrets. The common attack is checking out a fork
PR's code in that privileged job and then running scripts from the fork.

Rules:

- Never use `actions/checkout` to check out the fork ref in a
  `pull_request_target` workflow.
- If you need to run code from the PR, use `pull_request`, which does not expose
  repository secrets to forks.
- If a privileged workflow must inspect a diff, use `pull_request_target` without
  checking out the fork ref. Fetch metadata through the GitHub API and treat it
  as untrusted data.

Safe pattern: run lint without secrets on `pull_request`, upload a text artifact,
and let a separate low-privilege step or bot comment with the result.

```yaml
on:
  pull_request:

permissions:
  contents: read

jobs:
  lint:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Run lint
        run: ./scripts/lint.sh | tee lint-results.txt
      - uses: actions/upload-artifact@v4
        with:
          name: lint-results
          path: lint-results.txt
```

If you need a comment, prefer a workflow that uses only the default token and the
lint artifact. Do not add cloud credentials or production secrets to fork PR
validation.
