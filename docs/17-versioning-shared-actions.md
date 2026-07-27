# 17 — Versioning shared actions

Consumers depend on the shared actions repo. Versioning decides how quickly
they receive fixes and how protected they are from breaking changes.

## Reference choices

| Ref | Example | Stability | Freshness | Auditability |
|---|---|---:|---:|---:|
| Branch | `@main` or `@master` | Low | High | Low |
| Moving major | `@v1` | Medium | Medium | Medium |
| Exact SemVer | `@v1.2.3` | High | Low | High |
| Full commit | `@<sha>` | Highest | Lowest | Highest |

Use branches for experimentation, tags for normal consumers, and SHAs for
security-sensitive workflows.

## Freshness vs stability

`@main` gives every consumer the newest workflow on every run. That is useful
while building the platform, but risky once many services depend on it.

`@v1` lets the platform team ship backward-compatible fixes without every
service editing workflow files. Exact tags and SHAs require explicit updates,
which is slower but easier to audit.

## Publishing tags

Create an exact tag for every shared repo release:

```bash
git tag v1.2.3
git push origin v1.2.3
```

Move the major tag to the same commit:

```bash
git tag -f v1 v1.2.3
git push origin v1 --force
```

Only move major tags for backward-compatible changes. Never silently move an
exact version tag.

## Consumer examples

Moving major:

```yaml
jobs:
  test:
    uses: my-org/shared-actions/.github/workflows/test-java-mvn.yml@v1
```

Exact version:

```yaml
jobs:
  deploy:
    uses: my-org/shared-actions/.github/workflows/deploy-k8s.yml@v1.2.3
```

Immutable SHA:

```yaml
jobs:
  release:
    uses: my-org/shared-actions/.github/workflows/mvn-release.yml@3b2f8c1d4e5f678901234567890abcdef1234567
```

Document which policy each service tier should use.

## Automated updates

Use Renovate or Dependabot to open PRs when shared workflow refs have newer
versions. The PR should run the service's normal CI against the new ref.

Dependabot example:

```yaml
version: 2
updates:
  - package-ecosystem: "github-actions"
    directory: "/"
    schedule:
      interval: "weekly"
```

Renovate can also update custom `uses:` patterns and pin actions to SHAs.

## Breaking changes

Keep parallel major lines:

- `v1` branch or tag receives compatible fixes.
- `v2` introduces changed inputs, outputs, permissions, or behavior.

Migration guidance should include:

1. What changed.
2. How to update consumer YAML.
3. Which old inputs are removed.
4. When `v1` support ends.

## When to prefer SHAs

Use full commits when workflows:

- Deploy to production.
- Publish artifacts to public registries.
- Access sensitive cloud roles.
- Run in regulated environments.

The trade-off is maintenance: consumers need automated PRs or a clear manual
update cadence.
