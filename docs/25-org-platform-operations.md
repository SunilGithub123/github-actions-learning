# Organization platform operations

## ARC fleet topology

At organization scale, design ARC pools by trust and workload. Use dedicated
runner scale sets per environment or sensitivity tier, then add node affinity,
taints, and labels so production deploy jobs cannot share nodes with broad PR
builds. Model cost as warm-pool capacity plus burst capacity, and keep maximums
per pool to prevent one repository from exhausting the cluster.

## DORA metrics from Actions

GitHub Actions can feed DORA metrics. Deployment frequency comes from successful
deployment workflows or Deployment API statuses. Lead time can be derived from
merge timestamps to deployment completion. MTTR comes from incident or rollback
workflows to restored deployment status. Change-failure rate compares failed or
rolled-back deployments with total deployments. Native options include
`insights.github.com`; common external implementations include Four Keys and
Sleuth.

## Infrastructure drift

Schedule nightly drift checks. For Pulumi, run `pulumi refresh` in preview or
non-interactive mode and alert on unexpected changes. For Terraform, run
`terraform plan -detailed-exitcode` and notify when the exit code indicates
drift. Keep these workflows read-only unless an operator explicitly approves an
apply.

## Renovate and Dependabot at scale

Use shared Renovate presets or Dependabot configuration templates so repositories
inherit the same grouping, schedules, labels, and reviewers. Group low-risk patch
updates, batch noisy ecosystems, auto-merge only after required checks pass, and
run security-only tiers for repositories that cannot absorb frequent update PRs.

## Cost controls

Set quota alerts and minute budgets per environment or repository class. Use spot
capacity for interruptible self-hosted PR runners, but keep deploy runners on
more reliable nodes. Cancel stale PR runs, shard only when it reduces wall-clock
time enough to justify extra minutes, and monitor cache hit rates for expensive
builds.

## Golden-path enforcement

Prefer required workflows where available, including GitHub Enterprise Server
installations that support them. Where required workflows are not available, use
CODEOWNERS, branch protection, required status checks, and repository rulesets to
keep services on the golden path while still allowing teams to own service-level
configuration.
