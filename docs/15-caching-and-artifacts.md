# 15 — Caching and artifacts

Fast CI is easier to trust and cheaper to run. Optimize the slowest jobs first:
dependency restore, Docker builds, and long test suites.

## `actions/cache` keys

A cache has a primary key and optional restore keys:

```yaml
- uses: actions/cache@v4
  with:
    path: ~/.m2/repository
    key: maven-${{ runner.os }}-${{ hashFiles('**/pom.xml') }}
    restore-keys: |
      maven-${{ runner.os }}-
```

The primary key is exact. Restore keys allow partial matches when dependency
files changed.

## Good key inputs

Use files that describe dependencies:

```yaml
key: node-${{ runner.os }}-${{ hashFiles('**/package-lock.json') }}
```

```yaml
key: gradle-${{ runner.os }}-${{ hashFiles('**/*.gradle*', '**/gradle-wrapper.properties') }}
```

```yaml
key: maven-${{ runner.os }}-${{ hashFiles('**/pom.xml') }}
```

Avoid files that change every run, such as generated reports or timestamps.

## Split restore and save

The cache action combines restore and save. For advanced flows, split them:

```yaml
- name: Restore Maven cache
  id: restore-maven
  uses: actions/cache/restore@v4
  with:
    path: ~/.m2/repository
    key: maven-${{ runner.os }}-${{ hashFiles('**/pom.xml') }}
    restore-keys: |
      maven-${{ runner.os }}-

- name: Build
  run: mvn -B test

- name: Save Maven cache
  if: always() && steps.restore-maven.outputs.cache-hit != 'true'
  uses: actions/cache/save@v4
  with:
    path: ~/.m2/repository
    key: maven-${{ runner.os }}-${{ hashFiles('**/pom.xml') }}
```

This is useful when you want to save after a partial restore or after a custom
retry step.

## Retry flaky restores

Network operations occasionally fail. Wrap cache restore in a small retry
pattern when your environment is flaky:

```yaml
- name: Restore cache with retry
  shell: bash
  run: |
    set -euo pipefail
    for attempt in 1 2 3; do
      if gh cache list --limit 1 >/dev/null 2>&1; then
        echo "Cache service reachable"
        exit 0
      fi
      echo "Cache check failed; retry ${attempt}"
      sleep $((attempt * 5))
    done
    echo "Cache service still unavailable; continuing without cache"
```

Do not hide build failures. Only retry operations that are safe to repeat.

## BuildKit cache and Docker layers

Use Docker layer caching with BuildKit:

```yaml
- uses: docker/setup-buildx-action@v3

- uses: docker/build-push-action@v6
  with:
    context: .
    push: false
    tags: ghcr.io/my-org/my-service:${{ github.sha }}
    cache-from: type=gha
    cache-to: type=gha,mode=max
```

Inside Dockerfiles, cache dependency directories:

```dockerfile
# syntax=docker/dockerfile:1.7
RUN --mount=type=cache,target=/root/.m2 mvn -B dependency:go-offline
```

Layer order matters. Copy dependency manifests before application source so
dependency layers are reused more often.


## 10 GB cache cap + eviction

GitHub Actions caches are limited to 10 GB per repository. With cache service
v4, cache matching is scoped by key, version, and branch visibility, so a hot
feature branch can still churn through its own cache entries quickly.

Eviction is least-recently-used when the repository cache is full. Any cache
that has not been accessed for 7 days is also eligible for eviction. In a
monorepo, `N services × M jobs × multiple dependency managers` can exhaust the
cap long before individual teams notice.

Mitigations:

- Use repo-scoped cache keys, such as `my-service-maven-${{ runner.os }}-${{ hashFiles('my-service/**/pom.xml') }}`, so one service does not restore another service's dependencies.
- Keep an aggressive restore-key hierarchy: exact lockfile, then service, then
  language/runtime, then operating system.
- Split caches by concern: dependencies, compiled outputs, and test-result data
  should not all share one key.
- Prefer remote BuildKit registry cache for large Docker builds:
  `type=registry,ref=<registry>/cache:my-service-build`.

## BuildKit remote cache

For Docker builds that create large layer graphs, store the BuildKit cache in a
container registry rather than the GitHub Actions cache service:

```bash
docker buildx build   --cache-from type=registry,ref=<registry>/my-service:buildcache   --cache-to type=registry,ref=<registry>/my-service:buildcache,mode=max   --tag <registry>/my-service:${GITHUB_SHA}   .
```

A registry cache scales better for big Docker builds because it is colocated
with image storage, can be shared across runner pools, and avoids pushing large
layer metadata through the repository cache quota. It also works well with
self-hosted runners where image pulls already go through registry mirrors or
private networking.

## Matrix parallelism

Use a matrix to test independent combinations:

```yaml
jobs:
  test:
    runs-on: ubuntu-latest
    timeout-minutes: 20
    strategy:
      fail-fast: false
      matrix:
        java: ["17", "21"]
        module: ["api", "worker"]
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: ${{ matrix.java }}
      - run: mvn -B -pl ${{ matrix.module }} test
```

Set `fail-fast: false` when you want all failures reported in one run.

## Sharding tests

For large suites, split by module or shard number:

```yaml
strategy:
  matrix:
    shard: [1, 2, 3, 4]

steps:
  - run: ./scripts/run-tests-shard.sh ${{ matrix.shard }} 4
```

Keep sharding deterministic so reruns execute the same test set.

## Runner sizing and architecture

| Runner | Strength | Considerations |
|---|---|---|
| GitHub-hosted amd64 | Simple default. | May be slower for large Docker builds. |
| GitHub-hosted arm64 | Useful for arm builds and cost experiments. | Check tool availability. |
| Self-hosted amd64 | More CPU, local dependency mirrors, Docker layer reuse. | Must maintain disk and security hygiene. |
| Self-hosted arm64 | Native arm images without emulation. | Requires separate labels and capacity planning. |

Choose architecture based on the artifact you produce. Native builds are
usually faster and more reliable than emulation.

## Concurrency to avoid wasted work

```yaml
concurrency:
  group: pr-${{ github.event.pull_request.number || github.ref }}
  cancel-in-progress: true
```

Canceling stale PR runs saves minutes and keeps required checks focused on the
latest commit.

## Try it yourself

Measure one workflow before and after adding dependency and Docker caches.
Then split the slowest test job into two matrix entries and compare wall-clock
time with total billed minutes.

## Buildkit remote registry cache

Large Docker builds often outgrow the GitHub Actions cache model. BuildKit can
store cache layers in a registry so every runner, repository, and workflow run
can share them:

```yaml
- uses: docker/build-push-action@263435318d21b8e681c14492fe198d362a7d2c83 # v6.18.0
  with:
    cache-from: type=registry,ref=<registry>/my-service:buildcache
    cache-to: type=registry,ref=<registry>/my-service:buildcache,mode=max
```

Registry cache scales better for large images because it is not constrained by
the 10 GB GitHub cache limit, can be reused across self-hosted runner nodes, and
can be shared across repositories. `mode=max` stores intermediate layers instead
of only the final build result, which improves cache hits for multi-stage builds.

Use a separate cache image per long-lived branch when branches frequently change
Docker layers. For GitHub-hosted runners, `type=gha` with `scope=<branch>` is a
simple branch-aware option. Prefer registry cache for self-hosted fleets,
cross-repository sharing, and very large images.
