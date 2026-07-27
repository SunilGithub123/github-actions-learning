# 10 — Deploy to Kubernetes with Helm

The deployment pattern has three layers:

1. Validate Helm output on pull requests.
2. Deploy on merge or manual dispatch.
3. Provide tiny per-environment workflows that call the shared deploy workflow.

Related examples:

- [`../examples/shared-actions/.github/workflows/helm-validate.yml`](../examples/shared-actions/.github/workflows/helm-validate.yml)
- [`../examples/shared-actions/.github/workflows/deploy-k8s.yml`](../examples/shared-actions/.github/workflows/deploy-k8s.yml)
- [`../examples/shared-actions/.github/workflows/restart-k8s.yml`](../examples/shared-actions/.github/workflows/restart-k8s.yml)

## Helm chart layout

A service chart should be predictable:

```text
helm/
  Chart.yaml
  values.yaml
  values-dev01.yaml
  values-dev02.yaml
  values-dev03.yaml
  values-dev04.yaml
  values-staging.yaml
  values-prod.yaml
  templates/
    deployment.yaml
    service.yaml
    ingress.yaml
```

Keep environment-specific values in separate files. Keep secrets out of values
files; inject them through Kubernetes secrets or an external secret operator.

## PR-time validation

`helm-validate.yml` should lint, render templates, and perform a server-side
dry run when a cluster is available.

```yaml
name: helm-validate

on:
  workflow_call:
    inputs:
      chart-path:
        type: string
        default: helm
      release-name:
        type: string
        required: true
      namespace:
        type: string
        default: dev01
      values-file:
        type: string
        default: helm/values-dev01.yaml

permissions:
  contents: read
  id-token: write

jobs:
  validate:
    runs-on: ubuntu-latest
    timeout-minutes: 20
    steps:
      - uses: actions/checkout@v4
      - uses: azure/setup-helm@v4

      - name: Helm lint
        shell: bash
        run: |
          set -euo pipefail
          helm lint "${{ inputs.chart-path }}" --values "${{ inputs.values-file }}"

      - name: Render templates
        shell: bash
        run: |
          set -euo pipefail
          helm template "${{ inputs.release-name }}" "${{ inputs.chart-path }}" \
            --namespace "${{ inputs.namespace }}" \
            --values "${{ inputs.values-file }}" \
            > rendered.yaml

      - name: Server-side dry run
        shell: bash
        run: |
          set -euo pipefail
          kubectl apply --dry-run=server -f rendered.yaml
```

Dry runs catch invalid Kubernetes fields that pure Helm rendering cannot.

## Merge-time and on-demand deployment

`deploy-k8s.yml` should be callable from a service workflow, a dispatch
workflow, or a comment-trigger workflow.

```yaml
name: deploy-k8s

on:
  workflow_call:
    inputs:
      environment:
        type: string
        required: true
      namespace:
        type: string
        required: true
      image:
        type: string
        required: true
      image-tag:
        type: string
        required: true
      chart-path:
        type: string
        default: helm

permissions:
  contents: read
  id-token: write

jobs:
  deploy:
    environment: ${{ inputs.environment }}
    runs-on: ubuntu-latest
    timeout-minutes: 30
    steps:
      - uses: actions/checkout@v4
      - uses: azure/setup-helm@v4
      - name: Configure cloud credentials
        uses: aws-actions/configure-aws-credentials@v4
        with:
          role-to-assume: arn:aws:iam::<aws-account-id>:role/github-actions-deploy
          aws-region: <region>
      - name: Deploy
        shell: bash
        run: |
          set -euo pipefail
          helm upgrade --install my-service "${{ inputs.chart-path }}" \
            --namespace "${{ inputs.namespace }}" \
            --create-namespace \
            --set image.repository="${{ inputs.image }}" \
            --set image.tag="${{ inputs.image-tag }}" \
            --values "${{ inputs.chart-path }}/values-${{ inputs.environment }}.yaml" \
            --wait --timeout 10m
```

The job uses `environment:` so GitHub environment rules can protect sensitive
targets.

## One dispatch workflow with an environment choice

Use one manual dispatch workflow with a `choice` input for the target
environment. It calls the same `deploy-k8s.yml` reusable workflow for every
standard environment.

```yaml
name: Deploy

permissions: {}

on:
  workflow_dispatch:
    inputs:
      environment:
        description: Target environment
        required: true
        type: choice
        options:
          - dev01
          - dev02
          - dev03
          - dev04
          - staging
          - prod
      imageTag:
        description: Image tag to deploy, usually a git SHA or release tag
        required: true
        type: string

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

A per-environment workflow split is still useful when environments have
structurally different inputs, such as different clusters or cloud providers.
It is not the default for a uniform deployment shape.

## Gating production

In repository settings, create environments:

| Environment | Suggested controls |
|---|---|
| `dev01`..`dev04` | No approval or lightweight team approval. |
| `staging` | Optional approval and deployment branch restriction. |
| `prod` | Required reviewers, protected branches, wait timer if needed. |

The workflow code remains the same; GitHub pauses the job before protected
environment secrets are exposed.

## Restart workflow

For a quick rollout restart without changing the image:

```yaml
name: restart-k8s

on:
  workflow_call:
    inputs:
      environment:
        type: string
        required: true
      namespace:
        type: string
        required: true
      deployment:
        type: string
        required: true

permissions:
  contents: read
  id-token: write

jobs:
  restart:
    environment: ${{ inputs.environment }}
    runs-on: ubuntu-latest
    timeout-minutes: 15
    steps:
      - uses: aws-actions/configure-aws-credentials@v4
        with:
          role-to-assume: arn:aws:iam::<aws-account-id>:role/github-actions-deploy
          aws-region: <region>
      - name: Restart deployment
        shell: bash
        run: |
          set -euo pipefail
          kubectl -n "${{ inputs.namespace }}" rollout restart deployment/${{ inputs.deployment }}
          kubectl -n "${{ inputs.namespace }}" rollout status deployment/${{ inputs.deployment }} --timeout=5m
```

This is helpful after secret rotation or config reloads.

## Rolling out only to selected dev namespaces

Use an input with allowed choices:

```yaml
on:
  workflow_dispatch:
    inputs:
      target:
        type: choice
        options: [dev01, dev02, dev03, dev04]
        required: true
```

Then derive namespace names from the selected target. Avoid free-form namespace
inputs for production workflows.

## Blue/green and canary

Plain Helm upgrades are usually rolling deployments. For progressive delivery,
use a controller such as Argo Rollouts and have Helm render `Rollout` resources
instead of basic `Deployment` resources. Keep the GitHub workflow responsible
for triggering the rollout, and keep traffic-shifting policy in Kubernetes.

## Try it yourself

Create `values-dev01.yaml` and deploy a harmless image to a dev namespace.
Then add a protected `prod` environment and confirm GitHub pauses before the
deployment job starts.
