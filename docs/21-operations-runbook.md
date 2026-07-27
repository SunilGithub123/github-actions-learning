# Day-2 operations: running the central + consumer topology

## Overview

Day-2 operations are the routines that keep shared CI/CD logic safe after the
first rollout. The central repo owns reusable workflows and composite actions;
consumer repos own service-specific inputs, secrets, and rollout timing. Keep
the boundary explicit so platform teams can release improvements without
surprising service owners. The runbook should be rehearsed with a low-risk
consumer before it is needed during an incident.

## Releasing a new version of shared-actions

Release from a commit that has passed self-tests, linting, and at least one
canary consumer run. Use immutable semantic tags for exact versions and a major
alias for compatible updates. Write release notes that call out changed inputs,
required secrets, permission changes, and migration steps. Avoid publishing from
untested local commits; the tag should point to the reviewed merge commit.

### Cutting v1.2.3

Create the exact version tag on the known-good commit and push it once. If the
repo uses GitHub Releases, generate notes from merged PRs and include any
consumer action required. Keep the tag immutable after publication; if the
contents are wrong, cut a new patch version rather than rewriting the exact tag.

```bash
git fetch origin main
git tag v1.2.3 origin/main
git push origin v1.2.3
```

### Moving the v1 alias

The major alias is the convenience ref consumers use for compatible updates.
Move it only after the exact tag exists and release validation passes. Force
pushing a major tag is expected, but it should be auditable and announced.

```bash
git tag -f v1 v1.2.3
git push -f origin v1
```

### Announcing the change

Announce what changed, who is affected, and whether consumers must act. Include
links to the release, migration notes, and any known compatibility caveats. If
the change affects secrets or permissions, call that out first because those
failures block workflows before steps run. Prefer a short standard template so
teams know where to look.

## Consumer rollout

Consumers should adopt shared-action updates through normal pull requests, not
manual edits during an incident. A dependency bot can keep pinned versions fresh
while branch protection confirms each service still works. For consumers using
`@v1`, run a scheduled validation workflow or canary consumer to detect changes
early. Track which services have accepted a new major version before deprecating
old behavior.

### Renovate/Dependabot PRs

Configure Renovate or Dependabot to detect `uses:` references and ecosystem
dependencies in workflow files. The bot should open small PRs, include release
notes, and let each service's checks prove compatibility. Group low-risk patch
updates, but keep major-version moves separate.

```yaml
updates:
  - package-ecosystem: "github-actions"
    directory: "/"
    schedule:
      interval: "weekly"
```

### The "canary consumer" pattern

A canary consumer is a small representative repo that tracks the newest shared
actions before broader rollout. It should exercise test, build, deploy dry-run,
comment-trigger, and infrastructure workflows with fake or low-risk targets.
Require the canary to pass before moving `v1` or announcing a version as ready.
When possible, make the canary workflow run both on central-repo PRs and after
the central tag is moved.

## Rolling back a bad release

Rollback means restoring the major alias to the previous known-good SHA and
communicating the blast radius. Do not delete the bad exact tag; keeping it
helps investigation and explains failed runs that already used it. If consumers
pin exact versions, open rollback PRs for those repos too. After rollback,
capture the failure mode in troubleshooting docs or release tests.

### Re-move v1 to prior SHA

Find the last known-good commit from the previous release notes or tag history.
Move only the major alias, then verify a fresh consumer run resolves the old
commit. Keep the command in the incident notes for auditability.

```bash
git tag -f v1 <prior-good-sha>
git push -f origin v1
gh run list --repo my-org/my-service --limit 5
```

### Broadcast + PR-comment triggers

Tell consumers that new `@v1` runs are back on the prior version, while in-flight
runs may need cancellation and rerun. If PR-comment workflows trigger builds or
deploys, ask users to rerun the trigger after the alias has propagated. Update
the trigger comment in place instead of creating a new comment for each state
change.

```yaml
permissions:
  issues: write
  pull-requests: write
```

## Breaking-change strategy

Breaking changes need a parallel path so consumers can migrate without blocking
routine fixes. Publish a `v2` branch or major tag, keep `v1` alive, and document
the exact input, secret, output, and permission differences. Provide before and
after snippets for the most common consumer workflows. Avoid mixing breaking
changes with unrelated cleanup.

### Parallel v1 and v2 branches

Maintain `v1` for compatible fixes while `v2` receives the new contract. If a
security fix applies to both, backport it or document why the old line cannot be
fixed. Consumers should move one workflow at a time so failures are easy to
attribute.

```yaml
jobs:
  test:
    uses: my-org/shared-actions/.github/workflows/test-java-mvn.yml@v2
```

### Deprecation timelines

Publish a deprecation date before asking consumers to migrate. A common pattern
is to support the old major line for three to six months, longer for highly
regulated release paths. Send reminders with the list of repos still using the
old ref. After the date, lock the branch or tag only if all critical consumers
have moved.

## Incident response

Incidents in shared workflows can affect many repos at once, so first reduce
blast radius, then debug. Freeze new releases, identify the failing reusable or
composite, and decide whether to roll back the major alias. Keep status updates
short and focused on what consumers should do. When the incident ends, add a
test that would have caught the failure.

### A reusable workflow started failing

Compare the failing run with the last successful run and note the resolved
shared-actions ref. Check whether the failure happens before checkout, during
input validation, or inside a composite action. Validation failures usually mean
an input, secret, or permission contract changed. Runtime failures should be
reproduced in the central repo selftest before publishing a fix.

```bash
gh run view <run-id> --log-failed
gh workflow view ci.yml --repo my-org/my-service
```

### A composite action has a security CVE

Patch the composite in the central repo, pin any affected third-party action by
SHA, and release a patch version. If the CVE is severe, move the major alias
after canary validation and tell consumers to rerun failed jobs. Review whether
the composite exposed tokens, wrote files with broad permissions, or executed
untrusted input. Add a regression test or security lint rule for the pattern.

### Rotating a leaked secret

Revoke the leaked value first, then replace it in repository, organization, or
environment secrets. Search workflow logs only through approved access paths and
avoid copying secret values into incident notes. Mask dynamically derived tokens
with `::add-mask::` before use in future runs. If the secret was written to a
file, restrict permissions and delete it during cleanup.

```bash
echo "::add-mask::$TOKEN"
chmod 600 ~/.m2/settings.xml
```

## Metrics to track

Metrics show whether shared CI/CD changes are making delivery safer or slower.
Review them per reusable workflow and per runner class so one noisy path does
not hide a systemic problem. Track trends before and after releases, then use
the data to tune defaults such as cache keys, timeouts, and runner labels. A
small weekly dashboard is usually enough.

- Workflow success rate per reusable
- p95 duration
- Runner queue time
- Cache hit rate
