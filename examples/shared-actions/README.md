# Shared actions example

This directory is a runnable central-actions repository example for the learning guide. It shows how a platform team can publish composite actions and reusable workflows from `my-org/shared-actions` while service repositories such as `my-service` call pinned versions.

## Layout

- `action-*/action.yml` contains composite actions for common setup, caching, image builds, cloud auth, and Pulumi installation.
- `.github/workflows/*.yml` contains reusable workflows for tests, Docker builds, deployment, releases, comments, Pulumi, and self-tests.
- `CODEOWNERS` assigns default ownership to the developer experience team.

## Consuming from a service

```yaml
jobs:
  test:
    uses: my-org/shared-actions/.github/workflows/test-java-mvn.yml@v1
    with:
      javaVersion: '21'
    secrets: inherit
```

Prefer immutable tags or commit SHAs for production callers. Use branch refs only while developing a new workflow contract.

## Versioning strategy

Create major tags such as `v1` for stable workflow contracts, then publish patch tags such as `v1.2.3` for auditability. Breaking input, output, permission, or secret changes should move to a new major tag.

See `../../docs/06-central-actions-repo.md` for the accompanying lesson.
