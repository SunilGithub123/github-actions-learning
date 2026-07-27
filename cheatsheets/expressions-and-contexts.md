# Expressions and contexts cheatsheet

## Common contexts

| Context | Example |
|---|---|
| `github` | `${{ github.repository }}` |
| `env` | `${{ env.SERVICE_NAME }}` |
| `vars` | `${{ vars.DEFAULT_REGION }}` |
| `inputs` | `${{ inputs.environment }}` |
| `secrets` | `${{ secrets.REGISTRY_PASSWORD }}` |
| `steps` | `${{ steps.meta.outputs.image-tag }}` |
| `needs` | `${{ needs.build.outputs.image-tag }}` |
| `job` | `${{ job.status }}` |
| `runner` | `${{ runner.os }}` |
| `matrix` | `${{ matrix.java }}` |
| `strategy` | `${{ strategy.job-index }}` |

## Common functions

| Function | Example |
|---|---|
| `hashFiles()` | `${{ hashFiles('**/pom.xml') }}` |
| `fromJson()` | `${{ fromJson(inputs.runner) }}` |
| `toJson()` | `${{ toJson(github.event) }}` |
| `contains()` | `${{ contains(github.event.comment.body, 'deploy') }}` |
| `startsWith()` | `${{ startsWith(github.ref, 'refs/heads/release-') }}` |
| `endsWith()` | `${{ endsWith(github.ref, '/master') }}` |
| `format()` | `${{ format('{0}-{1}', github.run_id, github.run_attempt) }}` |
| `join()` | `${{ join(matrix.targets, ',') }}` |
| `always()` | `${{ always() }}` |
| `success()` | `${{ success() }}` |
| `failure()` | `${{ failure() }}` |
| `cancelled()` | `${{ cancelled() }}` |

## Recipes

### Only run on push to master

```yaml
if: github.event_name == 'push' && github.ref == 'refs/heads/master'
```

### Get PR head SHA

```yaml
${{ github.event.pull_request.head.sha }}
```

Fallback for push or PR:

```yaml
${{ github.event.pull_request.head.sha || github.sha }}
```

### Compute a cache key from a lockfile

```yaml
key: maven-${{ runner.os }}-${{ hashFiles('**/pom.xml') }}
```

### Gate a step on comment body

```yaml
if: github.event.issue.pull_request && startsWith(github.event.comment.body, 'deploy ')
```

### Decode runner labels

```yaml
runs-on: ${{ fromJson(inputs.runner) }}
```

### Print event JSON for debugging

```yaml
- run: echo '${{ toJson(github.event) }}'
```

### Use a step output

```yaml
- id: meta
  run: echo "tag=sha-${{ github.sha }}" >> "$GITHUB_OUTPUT"
- run: echo "${{ steps.meta.outputs.tag }}"
```
