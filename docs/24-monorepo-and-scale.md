# Monorepo and scale patterns

## Monorepo change routing

Large repositories should avoid running every pipeline for every commit.
`dorny/paths-filter` can map changed paths to outputs, then jobs or matrices can
run only for affected services. Another pattern is a changed-files job that emits
a JSON matrix of service names, directories, and test commands.

A single router workflow centralizes path rules and makes required checks easier
to reason about, but it can become a bottleneck and a large review surface.
Per-service CI workflows are easier for service owners to maintain, but branch
protection and merge-queue status checks must account for each workflow name.

## Matrix sharding

Shard slow suites by test count or historical runtime. Java pipelines can split
JUnit classes across matrix entries and merge XML afterward. Frontend pipelines
can use Playwright or Jest shard flags so each matrix job owns one slice. See
`examples/shared-actions/.github/workflows/test-matrix-shard.yml` for the shape:
one job creates the shard matrix, parallel jobs run shards, and a final job
publishes aggregate reports.

## `workflow_run` chaining

`workflow_run` is useful for secure fan-out after an untrusted PR workflow has
completed. Keep the first workflow read-only, then let a trusted follow-up
workflow publish artifacts, scan images, or deploy previews. The pitfall is that
`workflow_run` does not provide the same pull request context as `pull_request`,
so pass explicit metadata through artifacts or look it up carefully from the
commit SHA.

## Image promotion

Build once and deploy many times. Push an immutable image, record its digest, and
promote that digest between environments instead of rebuilding per environment.
This keeps provenance, SBOMs, scans, and signatures attached to the same object.
See `examples/shared-actions/.github/workflows/promote-image.yml` for a
copy-by-digest promotion workflow.

## Concurrency at scale

Use concurrency groups that match the blast radius: per environment, per service,
or per service plus environment. Avoid one global bucket such as `deploy`, which
serializes unrelated teams and turns one slow rollout into an organization-wide
queue. For PR validation, cancel in-progress runs aggressively; for production
deploys, usually let in-flight jobs finish.

## Merge queues

Add `on: merge_group` to workflows that provide required status checks. Required
checks must run for both pull requests and merge-queue synthetic commits, and the
check names must match what branch protection expects. If path filters skip a job,
ensure the workflow still reports a deterministic success for required checks.
