# Permissions cheatsheet

## Default `GITHUB_TOKEN` permissions

`GITHUB_TOKEN` is created for each workflow run. Defaults depend on repository
and organization settings. Treat defaults as unknown and declare permissions
explicitly.

Safe baseline:

```yaml
permissions:
  contents: read
```

Set broader scopes only where needed.

## Common permission blocks

### Read repository contents

```yaml
permissions:
  contents: read
```

### OIDC cloud federation

```yaml
permissions:
  contents: read
  id-token: write
```

`id-token: write` lets a job request an OpenID Connect token. It does not grant
cloud access by itself; the cloud role trust policy must allow it.

### Reply to pull requests

```yaml
permissions:
  contents: read
  pull-requests: write
  issues: write
```

Use this for comment replies and PR updates.

### Read packages

```yaml
permissions:
  contents: read
  packages: read
```

### Write packages

```yaml
permissions:
  contents: read
  packages: write
```

### Update workflow runs or cancel runs

```yaml
permissions:
  contents: read
  actions: write
```

### Publish releases

```yaml
permissions:
  contents: write
```

## Per-job narrowing

Workflow-level permissions apply to all jobs unless a job overrides them.

```yaml
permissions:
  contents: read

jobs:
  deploy:
    permissions:
      contents: read
      id-token: write
```

## Reusable workflow permission merging

For reusable workflows, the caller controls the maximum token permissions. The
called workflow can request permissions for its jobs, but it cannot exceed what
the caller grants.

Caller:

```yaml
permissions:
  contents: read
  id-token: write

jobs:
  deploy:
    uses: my-org/shared-actions/.github/workflows/deploy-k8s.yml@main
```

Called workflow job:

```yaml
jobs:
  deploy:
    permissions:
      contents: read
      id-token: write
```

If the caller omits `id-token: write`, the called workflow cannot use OIDC even
if it asks for it.
