# 13 — Release versioning

Release workflows turn a tested commit into a named artifact. For Maven
services, the shared pattern is a `mvn-release.yml` workflow that prepares the
release, tags it, and performs the publish step.

## Maven release pattern

> ⚠️ **GITHUB_TOKEN limitation:** Actions taken with `GITHUB_TOKEN` do
> **not** trigger downstream `on: push` / `on: release` workflows. If
> your release workflow tags a commit and you expect a downstream
> "publish to registry" workflow to fire on the new tag, use a
> **GitHub App installation token** (recommended) or a fine-scoped PAT.
> See `docs/14-secrets-and-security.md` for the GitHub App setup.

```yaml
name: mvn-release

on:
  workflow_dispatch:
    inputs:
      release-version:
        type: string
        required: true
      next-snapshot-version:
        type: string
        required: true

permissions:
  contents: write
  packages: write

jobs:
  release:
    runs-on: ubuntu-latest
    timeout-minutes: 45
    steps:
      - uses: actions/checkout@v4
        with:
          fetch-depth: 0
          token: ${{ secrets.GITHUB_TOKEN }}

      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: "21"
          cache: maven

      - name: Configure Git identity
        shell: bash
        run: |
          set -euo pipefail
          git config user.name "github-actions[bot]"
          git config user.email "41898282+github-actions[bot]@users.noreply.github.com"

      - name: Prepare release
        shell: bash
        run: |
          set -euo pipefail
          mvn -B release:prepare \
            -DreleaseVersion="${{ inputs.release-version }}" \
            -DdevelopmentVersion="${{ inputs.next-snapshot-version }}" \
            -Dtag="v${{ inputs.release-version }}"

      - name: Perform release
        shell: bash
        run: |
          set -euo pipefail
          mvn -B release:perform
```

`release:prepare` updates versions and creates a tag. `release:perform` checks
out the tag and publishes the artifact.

Alternative checkout token pattern:

```yaml
- name: Create GitHub App token
  id: app-token
  uses: actions/create-github-app-token@f2acddfb5195534d487896a656232b016a682f3c # v2.1.0
  with:
    app-id: ${{ secrets.RELEASE_APP_ID }}
    private-key: ${{ secrets.RELEASE_APP_PRIVATE_KEY }}

- uses: actions/checkout@v4
  with:
    fetch-depth: 0
    token: ${{ steps.app-token.outputs.token }}
```

## Pushing tags and commits

If you implement the release manually instead of using the Maven release
plugin, be explicit:

```yaml
- name: Set release version and tag
  shell: bash
  run: |
    set -euo pipefail
    mvn -B versions:set -DnewVersion="${{ inputs.release-version }}"
    git add pom.xml
    git commit -m "Release ${{ inputs.release-version }}"
    git tag "v${{ inputs.release-version }}"
    git push origin HEAD
    git push origin "v${{ inputs.release-version }}"
```

Use `fetch-depth: 0` so tags are available locally.

## CI-friendly Maven versions

An alternative is Maven CI-friendly versions:

```xml
<project>
  <version>${revision}</version>
  <properties>
    <revision>1.2.3-SNAPSHOT</revision>
  </properties>
</project>
```

Then CI passes the release version at build time:

```yaml
- run: mvn -B -Drevision=${{ inputs.release-version }} deploy
```

This reduces version-changing commits, but you still need a clear tagging and
artifact promotion strategy.

## Branch strategies

| Strategy | How it works | Good for | Watch out for |
|---|---|---|---|
| Trunk-based | Release from `main`; use short-lived branches. | Fast teams, frequent deploys. | Requires strong automated tests. |
| Release branches | Cut `release/1.4`; patch there while main moves on. | Products with maintenance windows. | Backports can be noisy. |
| GitFlow-lite | Feature branches plus release branches, without long-lived develop complexity. | Teams needing staged hardening. | Avoid too many permanent branches. |

The simpler the branch model, the easier it is to reason about CI.

## Semantic versioning

Use SemVer for service artifacts:

- `MAJOR` for breaking API or data contract changes.
- `MINOR` for backward-compatible features.
- `PATCH` for bug fixes.

Container tags should include both a SemVer tag and an immutable SHA tag:

```yaml
tags: |
  ghcr.io/my-org/my-service:${{ github.sha }}
  ghcr.io/my-org/my-service:${{ inputs.release-version }}
```

Deploy by immutable SHA when auditability matters; show SemVer to humans.

## GitHub Releases and changelogs

Publish a GitHub Release after tagging:

```yaml
- name: Create GitHub Release
  uses: softprops/action-gh-release@v2
  with:
    tag_name: v${{ inputs.release-version }}
    generate_release_notes: true
```

For richer changelogs, consider release-drafter or release-please. They can
collect merged PR labels and conventional commits into release notes.

## Calling a shared release workflow

```yaml
name: release

on:
  workflow_dispatch:
    inputs:
      release-version:
        type: string
        required: true
      next-snapshot-version:
        type: string
        required: true

permissions:
  contents: write
  packages: write

jobs:
  release:
    uses: my-org/shared-actions/.github/workflows/mvn-release.yml@v1
    with:
      release-version: ${{ inputs.release-version }}
      next-snapshot-version: ${{ inputs.next-snapshot-version }}
    secrets: inherit
```

Keep release authority limited to maintainers by controlling who can run
workflow dispatch.

## Try it yourself

Run a dry release in a throwaway repository and inspect the generated tag.
Then compare it with a CI-friendly version build that passes `-Drevision` from
the workflow input.
