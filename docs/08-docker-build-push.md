# 08 — Docker build and push

Docker workflows usually answer three questions:

1. What image should be built?
2. Which CPU architectures should it support?
3. Which registry tags should be pushed?

In this learning path, the shared workflow is at
[`../examples/shared-actions/.github/workflows/build-docker.yml`](../examples/shared-actions/.github/workflows/build-docker.yml).
A service repo should call it instead of copying build logic into every
repository.

## Single-architecture starter workflow

Use this when you are learning, building internal tools, or deploying only to
amd64 Kubernetes nodes.

```yaml
name: build-docker

on:
  push:
    branches: [main]
  pull_request:

permissions:
  contents: read
  packages: write

jobs:
  build:
    runs-on: ubuntu-latest
    timeout-minutes: 30
    steps:
      - uses: actions/checkout@v4

      - uses: docker/login-action@v3
        with:
          registry: ghcr.io
          username: ${{ github.actor }}
          password: ${{ secrets.GITHUB_TOKEN }}

      - uses: docker/setup-buildx-action@v3

      - uses: docker/build-push-action@v6
        with:
          context: .
          file: Dockerfile
          platforms: linux/amd64
          push: ${{ github.event_name != 'pull_request' }}
          tags: |
            ghcr.io/my-org/my-service:${{ github.sha }}
          cache-from: type=gha
          cache-to: type=gha,mode=max
```

The `push` expression prevents untrusted pull requests from publishing images.
The cache settings reuse Docker layers across workflow runs.

## Multi-architecture choices

Multi-arch images let the same tag run on `linux/amd64` and `linux/arm64`.
There are two common ways to build them.

| Approach | How it works | Pros | Cons | Pick it when |
|---|---|---|---|---|
| QEMU emulation | One runner emulates the other architecture. | Simple workflow, one job. | Slower, can hide architecture-specific bugs. | Images are small or builds are occasional. |
| Architecture-specific runners | amd64 build runs on amd64; arm64 build runs on arm64. | Faster, realistic binaries, better for large builds. | Needs runner pools and a merge job. | You build often or compile native dependencies. |

### QEMU multi-arch example

```yaml
name: qemu-multi-arch

on:
  push:
    branches: [main]

permissions:
  contents: read
  packages: write

jobs:
  build:
    runs-on: ubuntu-latest
    timeout-minutes: 45
    steps:
      - uses: actions/checkout@v4
      - uses: docker/setup-qemu-action@v3
      - uses: docker/setup-buildx-action@v3
      - uses: docker/login-action@v3
        with:
          registry: ghcr.io
          username: ${{ github.actor }}
          password: ${{ secrets.GITHUB_TOKEN }}
      - uses: docker/build-push-action@v6
        with:
          context: .
          platforms: linux/amd64,linux/arm64
          push: true
          tags: ghcr.io/my-org/my-service:${{ github.sha }}
          cache-from: type=gha
          cache-to: type=gha,mode=max
```

This is the easiest copy-pasteable version, but large Java or Node images may
take noticeably longer under emulation.

## Split builds plus manifest merge

The shared example uses a scalable pattern:

1. Build an amd64 image and push an arch-specific tag.
2. Build an arm64 image and push an arch-specific tag.
3. Create a manifest list that points the final tag at both images.

```yaml
name: split-multi-arch

on:
  push:
    branches: [main]

permissions:
  contents: read
  packages: write

env:
  IMAGE: ghcr.io/my-org/my-service
  SHA_TAG: ${{ github.sha }}

jobs:
  build-amd64:
    runs-on: [self-hosted, linux, x64, docker]
    timeout-minutes: 30
    steps:
      - uses: actions/checkout@v4
      - uses: docker/login-action@v3
        with:
          registry: ghcr.io
          username: ${{ github.actor }}
          password: ${{ secrets.GITHUB_TOKEN }}
      - uses: docker/build-push-action@v6
        with:
          context: .
          file: Dockerfile
          platforms: linux/amd64
          push: true
          tags: ${{ env.IMAGE }}:${{ env.SHA_TAG }}-amd64

  build-arm64:
    runs-on: [self-hosted, linux, arm64, docker]
    timeout-minutes: 30
    steps:
      - uses: actions/checkout@v4
      - uses: docker/login-action@v3
        with:
          registry: ghcr.io
          username: ${{ github.actor }}
          password: ${{ secrets.GITHUB_TOKEN }}
      - uses: docker/build-push-action@v6
        with:
          context: .
          file: Dockerfile
          platforms: linux/arm64
          push: true
          tags: ${{ env.IMAGE }}:${{ env.SHA_TAG }}-arm64

  manifest:
    runs-on: ubuntu-latest
    needs: [build-amd64, build-arm64]
    timeout-minutes: 10
    steps:
      - uses: docker/login-action@v3
        with:
          registry: ghcr.io
          username: ${{ github.actor }}
          password: ${{ secrets.GITHUB_TOKEN }}
      - name: Create and push multi-arch image index
        shell: bash
        run: |
          set -euo pipefail
          docker buildx imagetools create \
            -t "${IMAGE}:${SHA_TAG}" \
            "${IMAGE}:${SHA_TAG}-amd64" \
            "${IMAGE}:${SHA_TAG}-arm64"
```

The final tag is architecture-neutral. Docker and Kubernetes pull the correct
image for the target node automatically. Prefer `docker buildx imagetools
create`; the older manifest command is deprecated and misses modern OCI
features and attestations.

## Registry authentication

### Generic registry

```yaml
- uses: docker/login-action@v3
  with:
    registry: <registry>
    username: ${{ secrets.REGISTRY_USERNAME }}
    password: ${{ secrets.REGISTRY_PASSWORD }}
```

Use repository or environment secrets for username/password registries.

### Amazon ECR with OIDC

```yaml
permissions:
  contents: read
  id-token: write

steps:
  - uses: aws-actions/configure-aws-credentials@v4
    with:
      role-to-assume: arn:aws:iam::<aws-account-id>:role/github-actions-ecr-push
      aws-region: <region>
  - uses: aws-actions/amazon-ecr-login@v2
```

OIDC avoids long-lived cloud keys. The cloud role should trust only the repos
and branches that need registry access.

### GHCR with `GITHUB_TOKEN`

```yaml
permissions:
  contents: read
  packages: write

steps:
  - uses: docker/login-action@v3
    with:
      registry: ghcr.io
      username: ${{ github.actor }}
      password: ${{ secrets.GITHUB_TOKEN }}
```

For GitHub Container Registry, `GITHUB_TOKEN` is enough when package
permissions allow writes.

## Tagging strategy

| Tag | Example | Mutable? | Purpose |
|---|---|---:|---|
| `${sha}` | `1a2b3c4...` | No | Immutable traceability for every build. |
| `master-${sha}` | `master-1a2b3c4` | No | Branch-specific immutable build. |
| `pr-<num>-${sha}` | `pr-42-1a2b3c4` | No | Preview image for a pull request. |
| `latest` | `latest` | Yes | Convenience tag for the default branch. |
| `release-*` | `release-2026-07-03` | Usually | Release branch or release train marker. |
| SemVer | `1.4.2`, `1.4`, `1` | Mixed | Human-friendly production releases. |

Always publish at least one immutable tag. Mutable tags are useful for humans
but weak for deployment audit trails.

## Base-image awareness

If your service has a shared base image, rebuild it only when its inputs
change. A common key includes the dependency file and Dockerfile.

```yaml
- name: Check if base image changed
  id: base-check
  env:
    HASH: ${{ hashFiles('Dockerfile.base') }}
    REGISTRY: <registry>
  run: |
    # Compare current source-hash-tagged digest against what's in registry
    LOCAL_TAG="base-${HASH:0:12}"
    if docker buildx imagetools inspect "$REGISTRY/my-service-base:$LOCAL_TAG" >/dev/null 2>&1; then
      echo "changed=false" >>"$GITHUB_OUTPUT"
    else
      echo "changed=true" >>"$GITHUB_OUTPUT"
    fi
    echo "tag=$LOCAL_TAG" >>"$GITHUB_OUTPUT"

- uses: docker/build-push-action@v6
  if: steps.base-check.outputs.changed == 'true'
  with:
    context: .
    file: Dockerfile.base
    push: true
    tags: <registry>/my-service-base:${{ steps.base-check.outputs.tag }}
```

Source hash → deterministic tag → registry lookup replaces persistent state.
The `vars` context is read-only at runtime; set variables through the UI or API,
not from a workflow. For Node projects, include `package-lock.json`; for Maven
projects, include `pom.xml`. Include every file that changes base-image
contents.

## BuildKit cache mounts

Dockerfile cache mounts speed up dependency downloads without baking caches
into the final image.

```dockerfile
# syntax=docker/dockerfile:1.7
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B dependency:go-offline
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B package

FROM eclipse-temurin:21-jre
COPY --from=build /workspace/target/my-service.jar /app/my-service.jar
ENTRYPOINT ["java", "-jar", "/app/my-service.jar"]
```

Pair Dockerfile cache mounts with workflow cache export/import:

```yaml
- uses: docker/build-push-action@v6
  with:
    context: .
    push: true
    tags: ghcr.io/my-org/my-service:${{ github.sha }}
    cache-from: type=gha
    cache-to: type=gha,mode=max
```

## Calling the shared workflow

```yaml
name: docker

on:
  push:
    branches: [main]
  pull_request:

permissions:
  contents: read
  packages: write

jobs:
  docker:
    uses: my-org/shared-actions/.github/workflows/build-docker.yml@v1
    with:
      imageName: ghcr.io/my-org/my-service
      dockerFile: Dockerfile
      context: .
      javaVersion: '21'
    secrets: inherit
```

The consumer file stays small while the shared repo owns registry login,
tagging, caching, and manifest creation.

## Try it yourself

Start with the single-architecture example and push an image to GHCR. Then
change it to the split multi-arch pattern and inspect the manifest with
`docker manifest inspect ghcr.io/my-org/my-service:<sha>`.
