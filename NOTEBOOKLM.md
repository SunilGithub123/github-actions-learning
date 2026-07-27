# The Complete GitHub Actions CI/CD Learning Guide
This guide is a single,
NotebookLM-optimized learning document for
building production CI/CD pipelines with
GitHub Actions. It synthesizes the source
learning path, the cheat sheets, and the
example central shared-actions repository
into one coherent book. You can listen to
it as a two-host conversation, watch it as
a generated video, or read it front to
back while building your own platform.

## Foreword -- how to use this document
Use this document as a guided
apprenticeship rather than as a reference
dump. The early chapters assume you have
never written a workflow. The middle
chapters teach the reusable-workflows plus
composite-actions central actions
repository pattern. The later chapters
treat GitHub Actions as an operational
platform that must be secured, tested,
observed, versioned, and supported.
NotebookLM reads narrative prose better
than dense tables, so each concept starts
with plain English. YAML snippets appear
only after the idea has been explained.
When a snippet introduces a reusable
workflow declared with on workflow_call,
the surrounding prose names the failure
mode it prevents, such as copy-pasted
deploy logic, accidental secret sprawl, or
two deploys racing into one environment.
The examples use neutral placeholders. The
organization is my-org, the central
repository is shared-actions, the service
repository is my-service, the registry is
<registry>, the cloud account is
<aws-account-id>, and the region is
<region>. Development environments are
dev01 through dev04, followed by staging,
uat, and prod.
As you listen, keep one mental model in
view: events start workflows, workflows
contain jobs, jobs run on runners, steps
execute commands or actions, and reusable
workflows let one repository call a whole
job from another repository. Most
production design choices are about making
those boundaries explicit and safe.

```yaml
name: Foreword example
on: workflow_dispatch
permissions: {}
jobs:
  orient:
    runs-on: ubuntu-latest
    steps:
      - run: echo "events lead to workflows, jobs, steps, and actions"
```

Remember from the foreword

- Read progressively, because later chapters assume earlier vocabulary.
- Treat snippets as small demonstrations, not complete enterpstaging policy.
- Replace placeholders with your own secret-backed values, never real values in code.
- Keep the central shared-actions repository pattern in mind throughout.

## Chapter 1 -- Why CI/CD, why GitHub Actions
In this chapter you will learn how to
reason about Why CI/CD, why GitHub Actions
as part of a production GitHub Actions
platform. The objective is not to memorize
syntax. The objective is to build a mental
model that lets you predict how a workflow
behaves when a pull request opens, a
comment asks for a deployment, a container
image is promoted, or a reusable workflow
changes in shared-actions.

### The problem CI/CD solves
The problem CI/CD solves is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that continuous
integration keeps every proposed change
honest, and continuous delivery turns a
trusted change into a repeatable
deployment rather than an improvised
ceremony. You should hear this section as
a practical explanation of what to write
in YAML, why that YAML exists, and what
breaks when the boundary is missing.

A useful way to reason about the pattern
is to ask what would happen if ten service
repositories had to make the same change
tomorrow morning. If the answer is ten
manual pull requests with copied YAML, the
design is still too local. If the answer
is one change in shared-actions plus
controlled version rollout, the platform
is doing real work.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
name: First CI
on:
  pull_request:
  push:
    branches: [main]
permissions:
  contents: read
jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - run: mvn -B test
```

### What "pipeline" actually means
What "pipeline" actually means is where
you connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that continuous
integration keeps every proposed change
honest, and continuous delivery turns a
trusted change into a repeatable
deployment rather than an improvised
ceremony. You should hear this section as
a practical explanation of what to write
in YAML, why that YAML exists, and what
breaks when the boundary is missing.

A useful way to reason about the pattern
is to ask what would happen if ten service
repositories had to make the same change
tomorrow morning. If the answer is ten
manual pull requests with copied YAML, the
design is still too local. If the answer
is one change in shared-actions plus
controlled version rollout, the platform
is doing real work.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Where GitHub Actions fits vs Jenkins/CircleCI/GitLab CI
Where GitHub Actions fits vs
Jenkins/CircleCI/GitLab CI is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that continuous
integration keeps every proposed change
honest, and continuous delivery turns a
trusted change into a repeatable
deployment rather than an improvised
ceremony. You should hear this section as
a practical explanation of what to write
in YAML, why that YAML exists, and what
breaks when the boundary is missing.

The failure mode to prevent is silent
drift. Drift appears when one service has
an older test command, another has a
missing permission, a third has an unsafe
deploy condition, and nobody notices until
an incident. GitHub Actions gives you the
primitives to avoid drift, but you have to
choose the reuse boundary deliberately.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### The mental model: events -> workflows -> jobs -> steps -> actions
The mental model: events -> workflows ->
jobs -> steps -> actions is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that continuous
integration keeps every proposed change
honest, and continuous delivery turns a
trusted change into a repeatable
deployment rather than an improvised
ceremony. You should hear this section as
a practical explanation of what to write
in YAML, why that YAML exists, and what
breaks when the boundary is missing.

In a production organization, this matters
because the workflow is not a private
script on one laptop. It is a shared
contract between developers, reviewers,
security teams, release managers, and
operators. When the contract is vague,
teams debug by superstition; when the
contract is explicit, a failed run usually
tells you exactly which boundary needs
attention.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Cost model, minutes, egress, hosted vs self-hosted
Cost model, minutes, egress, hosted vs
self-hosted is where you connect the
chapter idea to a concrete production
behavior. In this chapter, the central
idea is that continuous integration keeps
every proposed change honest, and
continuous delivery turns a trusted change
into a repeatable deployment rather than
an improvised ceremony. You should hear
this section as a practical explanation of
what to write in YAML, why that YAML
exists, and what breaks when the boundary
is missing.

The runner is the machine that executes a
job. GitHub-hosted runners are disposable
and simple, while self-hosted runners can
reach private networks or provide special
hardware. Self-hosted runners also create
cleanup responsibilities, because files
and credentials can persist if you do not
remove them after a job.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 2 -- Anatomy of a workflow
In this chapter you will learn how to
reason about Anatomy of a workflow as part
of a production GitHub Actions platform.
The objective is not to memorize syntax.
The objective is to build a mental model
that lets you predict how a workflow
behaves when a pull request opens, a
comment asks for a deployment, a container
image is promoted, or a reusable workflow
changes in shared-actions.

### The YAML skeleton, top to bottom
The YAML skeleton, top to bottom is where
you connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that the YAML file is a
small programming language with events,
conditions, data flow, permissions, and
execution boundaries. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

The security instruction is to start from
permissions: {} and add only the scopes
the job actually needs. This habit
prevents a test job from accidentally
receiving package write access or an
untrusted pull request from reaching
secrets. Least privilege is not
decoration; it is how you limit the blast
radius of a compromised step.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
name: Anatomy
on:
  workflow_dispatch:
    inputs:
      environment:
        type: choice
        options: [dev01, staging, prod]
permissions:
  contents: read
jobs:
  example:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - run: echo "${{ github.ref_name }}"
```

### `on:` -- every trigger explained with when-to-use
`on:` -- every trigger explained with
when-to-use is where you connect the
chapter idea to a concrete production
behavior. In this chapter, the central
idea is that the YAML file is a small
programming language with events,
conditions, data flow, permissions, and
execution boundaries. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

The practical instruction is to keep
consumer workflows readable. A reviewer in
my-service should be able to see the
intent of the pipeline in a minute: test,
scan, build, deploy, release. The
implementation details should live in a
reusable workflow or a composite action
where they can be reviewed once and
improved for everyone.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### `jobs:` and their runners
`jobs:` and their runners is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that the YAML file is a
small programming language with events,
conditions, data flow, permissions, and
execution boundaries. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

The runner is the machine that executes a
job. GitHub-hosted runners are disposable
and simple, while self-hosted runners can
reach private networks or provide special
hardware. Self-hosted runners also create
cleanup responsibilities, because files
and credentials can persist if you do not
remove them after a job.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### `steps:`, `uses:`, `run:`, `with:`, `env:`
`steps:`, `uses:`, `run:`, `with:`, `env:`
is where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that the YAML
file is a small programming language with
events, conditions, data flow,
permissions, and execution boundaries. You
should hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

The failure mode to prevent is silent
drift. Drift appears when one service has
an older test command, another has a
missing permission, a third has an unsafe
deploy condition, and nobody notices until
an incident. GitHub Actions gives you the
primitives to avoid drift, but you have to
choose the reuse boundary deliberately.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Expressions and contexts (`${{ github.* }}`, `${{ inputs.* }}`, ...)
Expressions and contexts (`${{ github.*
}}`, `${{ inputs.* }}`, ...) is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that the YAML file is a
small programming language with events,
conditions, data flow, permissions, and
execution boundaries. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

The security instruction is to start from
permissions: {} and add only the scopes
the job actually needs. This habit
prevents a test job from accidentally
receiving package write access or an
untrusted pull request from reaching
secrets. Least privilege is not
decoration; it is how you limit the blast
radius of a compromised step.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Outputs: step outputs, job outputs, workflow outputs
Outputs: step outputs, job outputs,
workflow outputs is where you connect the
chapter idea to a concrete production
behavior. In this chapter, the central
idea is that the YAML file is a small
programming language with events,
conditions, data flow, permissions, and
execution boundaries. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

In a production organization, this matters
because the workflow is not a private
script on one laptop. It is a shared
contract between developers, reviewers,
security teams, release managers, and
operators. When the contract is vague,
teams debug by superstition; when the
contract is explicit, a failed run usually
tells you exactly which boundary needs
attention.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### The `${{ }}` evaluation order and common pitfalls
The `${{ }}` evaluation order and common
pitfalls is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that the
YAML file is a small programming language
with events, conditions, data flow,
permissions, and execution boundaries. You
should hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

The practical instruction is to keep
consumer workflows readable. A reviewer in
my-service should be able to see the
intent of the pipeline in a minute: test,
scan, build, deploy, release. The
implementation details should live in a
reusable workflow or a composite action
where they can be reviewed once and
improved for everyone.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 3 -- Runners and environments
In this chapter you will learn how to
reason about Runners and environments as
part of a production GitHub Actions
platform. The objective is not to memorize
syntax. The objective is to build a mental
model that lets you predict how a workflow
behaves when a pull request opens, a
comment asks for a deployment, a container
image is promoted, or a reusable workflow
changes in shared-actions.

### GitHub-hosted runners: OS images, sizing, arm64
GitHub-hosted runners: OS images, sizing,
arm64 is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that
runners supply compute while environments
supply deployment governance, and
confusing the two causes slow queues or
unsafe releases. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

The runner is the machine that executes a
job. GitHub-hosted runners are disposable
and simple, while self-hosted runners can
reach private networks or provide special
hardware. Self-hosted runners also create
cleanup responsibilities, because files
and credentials can persist if you do not
remove them after a job.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
jobs:
  deploy:
    runs-on: ubuntu-latest
    environment: staging
    concurrency:
      group: deploy-staging-my-service
      cancel-in-progress: false
    steps:
      - run: echo "deploying after environment rules pass"
```

### Self-hosted runners and Actions Runner Controller (ARC)
Self-hosted runners and Actions Runner
Controller (ARC) is where you connect the
chapter idea to a concrete production
behavior. In this chapter, the central
idea is that runners supply compute while
environments supply deployment governance,
and confusing the two causes slow queues
or unsafe releases. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

The runner is the machine that executes a
job. GitHub-hosted runners are disposable
and simple, while self-hosted runners can
reach private networks or provide special
hardware. Self-hosted runners also create
cleanup responsibilities, because files
and credentials can persist if you do not
remove them after a job.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Environments as a first-class GHA concept
Environments as a first-class GHA concept
is where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that runners
supply compute while environments supply
deployment governance, and confusing the
two causes slow queues or unsafe releases.
You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

A GitHub Environment is a deployment
governance object, not just a string
variable. When a job declares environment:
prod, GitHub can apply required reviewers,
wait timers, environment secrets, and
deployment history. That makes the
environment line one of the most important
safety controls in a deployment workflow.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Deployment protection rules, required reviewers, wait timers
Deployment protection rules, required
reviewers, wait timers is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that runners supply
compute while environments supply
deployment governance, and confusing the
two causes slow queues or unsafe releases.
You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

A GitHub Environment is a deployment
governance object, not just a string
variable. When a job declares environment:
prod, GitHub can apply required reviewers,
wait timers, environment secrets, and
deployment history. That makes the
environment line one of the most important
safety controls in a deployment workflow.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### `environment:` on a job vs concurrency
`environment:` on a job vs concurrency is
where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that runners
supply compute while environments supply
deployment governance, and confusing the
two causes slow queues or unsafe releases.
You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

Concurrency is the guardrail that prevents
two runs from manipulating the same shared
target at the same time. A deploy job
should usually key concurrency by
environment and namespace, not only by
commit. That choice prevents two different
commits from racing into the same cluster
and leaving operators unsure which version
is live.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 4 -- Actions -- the reusable building blocks
In this chapter you will learn how to
reason about Actions -- the reusable
building blocks as part of a production
GitHub Actions platform. The objective is
not to memorize syntax. The objective is
to build a mental model that lets you
predict how a workflow behaves when a pull
request opens, a comment asks for a
deployment, a container image is promoted,
or a reusable workflow changes in
shared-actions.

### Three flavors: JavaScript, Docker, composite
Three flavors: JavaScript, Docker,
composite is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that
actions package step-level behavior so
teams do not copy shell glue into every
repository. You should hear this section
as a practical explanation of what to
write in YAML, why that YAML exists, and
what breaks when the boundary is missing.

A composite action is step-level reuse. It
is best for setup, validation,
authentication, cache handling, or small
command sequences that should run inside a
caller job. It cannot define jobs,
runners, environments, or job-level
permissions, so it should not pretend to
be an entire pipeline.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
name: Setup Java and Maven
inputs:
  javaVersion:
    required: true
outputs:
  java-home:
    value: ${{ steps.java.outputs.path }}
runs:
  using: composite
  steps:
    - id: java
      uses: actions/setup-java@v4
      with:
        distribution: temurin
        java-version: ${{ inputs.javaVersion }}
```

### When to write a composite action vs a reusable workflow
When to write a composite action vs a
reusable workflow is where you connect the
chapter idea to a concrete production
behavior. In this chapter, the central
idea is that actions package step-level
behavior so teams do not copy shell glue
into every repository. You should hear
this section as a practical explanation of
what to write in YAML, why that YAML
exists, and what breaks when the boundary
is missing.

A reusable workflow declared with on
workflow_call is a workflow file that
another workflow invokes as a job. It
accepts typed inputs, explicitly named
secrets, and optional outputs. The caller
decides when the reusable workflow runs,
while the called workflow owns the
standard implementation. This split is the
heart of the central shared-actions
repository pattern.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Anatomy of a composite action (with a full walked-through example)
Anatomy of a composite action (with a full
walked-through example) is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that actions package
step-level behavior so teams do not copy
shell glue into every repository. You
should hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

A composite action is step-level reuse. It
is best for setup, validation,
authentication, cache handling, or small
command sequences that should run inside a
caller job. It cannot define jobs,
runners, environments, or job-level
permissions, so it should not pretend to
be an entire pipeline.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### `action.yml` schema deep-dive: inputs, outputs, runs.using, runs.steps
`action.yml` schema deep-dive: inputs,
outputs, runs.using, runs.steps is where
you connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that actions package
step-level behavior so teams do not copy
shell glue into every repository. You
should hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

A composite action is step-level reuse. It
is best for setup, validation,
authentication, cache handling, or small
command sequences that should run inside a
caller job. It cannot define jobs,
runners, environments, or job-level
permissions, so it should not pretend to
be an entire pipeline.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### The `post:` step limitation and how it bites you
The `post:` step limitation and how it
bites you is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that
actions package step-level behavior so
teams do not copy shell glue into every
repository. You should hear this section
as a practical explanation of what to
write in YAML, why that YAML exists, and
what breaks when the boundary is missing.

The security instruction is to start from
permissions: {} and add only the scopes
the job actually needs. This habit
prevents a test job from accidentally
receiving package write access or an
untrusted pull request from reaching
secrets. Least privilege is not
decoration; it is how you limit the blast
radius of a compromised step.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Publishing and versioning actions (tags, `@vMAJOR`, SHA pinning)
Publishing and versioning actions (tags,
`@vMAJOR`, SHA pinning) is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that actions package
step-level behavior so teams do not copy
shell glue into every repository. You
should hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

The failure mode to prevent is silent
drift. Drift appears when one service has
an older test command, another has a
missing permission, a third has an unsafe
deploy condition, and nobody notices until
an incident. GitHub Actions gives you the
primitives to avoid drift, but you have to
choose the reuse boundary deliberately.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 5 -- Reusable workflows (`workflow_call`)
In this chapter you will learn how to
reason about Reusable workflows
(`workflow_call`) as part of a production
GitHub Actions platform. The objective is
not to memorize syntax. The objective is
to build a mental model that lets you
predict how a workflow behaves when a pull
request opens, a comment asks for a
deployment, a container image is promoted,
or a reusable workflow changes in
shared-actions.

### The problem they solve at organization scale
The problem they solve at organization
scale is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that a
reusable workflow declared with on
workflow_call packages an entire job or
pipeline stage behind typed inputs and
explicit secrets. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

A useful way to reason about the pattern
is to ask what would happen if ten service
repositories had to make the same change
tomorrow morning. If the answer is ten
manual pull requests with copied YAML, the
design is still too local. If the answer
is one change in shared-actions plus
controlled version rollout, the platform
is doing real work.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
on:
  workflow_call:
    inputs:
      imageName:
        type: string
        required: true
    secrets:
      registryPassword:
        required: false
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - run: echo "build ${{ inputs.imageName }}"
```

### `workflow_call` schema: inputs, secrets, outputs
`workflow_call` schema: inputs, secrets,
outputs is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that a
reusable workflow declared with on
workflow_call packages an entire job or
pipeline stage behind typed inputs and
explicit secrets. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

A reusable workflow declared with on
workflow_call is a workflow file that
another workflow invokes as a job. It
accepts typed inputs, explicitly named
secrets, and optional outputs. The caller
decides when the reusable workflow runs,
while the called workflow owns the
standard implementation. This split is the
heart of the central shared-actions
repository pattern.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### `secrets: inherit` -- when to use, when to enumerate
`secrets: inherit` -- when to use, when to
enumerate is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that a
reusable workflow declared with on
workflow_call packages an entire job or
pipeline stage behind typed inputs and
explicit secrets. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

Secrets are intentionally hard to pass
implicitly because accidental secret
exposure is one of the most common CI/CD
risks. Use secrets: inherit only when the
reusable workflow is trusted and
documented. Enumerate secrets when a
workflow has a narrow purpose or when you
want the call site to reveal exactly what
sensitive material is involved.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Calling a reusable from a consumer workflow
Calling a reusable from a consumer
workflow is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that a
reusable workflow declared with on
workflow_call packages an entire job or
pipeline stage behind typed inputs and
explicit secrets. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

A reusable workflow declared with on
workflow_call is a workflow file that
another workflow invokes as a job. It
accepts typed inputs, explicitly named
secrets, and optional outputs. The caller
decides when the reusable workflow runs,
while the called workflow owns the
standard implementation. This split is the
heart of the central shared-actions
repository pattern.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Caller job vs callee job -- where `permissions:` actually apply
Caller job vs callee job -- where
`permissions:` actually apply is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that a reusable workflow
declared with on workflow_call packages an
entire job or pipeline stage behind typed
inputs and explicit secrets. You should
hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

Permissions are evaluated at workflow and
job boundaries, not inside a shell
command. A called reusable workflow can
request the scopes its jobs need, but the
caller must not assume those scopes
magically appear from nowhere. When in
doubt, make permissions explicit at the
job that calls the reusable workflow and
in the reusable workflow jobs that perform
privileged work.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Nesting depth limit and gotchas
Nesting depth limit and gotchas is where
you connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that a reusable workflow
declared with on workflow_call packages an
entire job or pipeline stage behind typed
inputs and explicit secrets. You should
hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

In a production organization, this matters
because the workflow is not a private
script on one laptop. It is a shared
contract between developers, reviewers,
security teams, release managers, and
operators. When the contract is vague,
teams debug by superstition; when the
contract is explicit, a failed run usually
tells you exactly which boundary needs
attention.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 6 -- Composite actions vs reusable workflows -- the decision framework
In this chapter you will learn how to
reason about Composite actions vs reusable
workflows -- the decision framework as
part of a production GitHub Actions
platform. The objective is not to memorize
syntax. The objective is to build a mental
model that lets you predict how a workflow
behaves when a pull request opens, a
comment asks for a deployment, a container
image is promoted, or a reusable workflow
changes in shared-actions.

### Fine-grained (composite) vs coarse-grained (reusable) reuse
Fine-grained (composite) vs coarse-grained
(reusable) reuse is where you connect the
chapter idea to a concrete production
behavior. In this chapter, the central
idea is that composite actions and
reusable workflows solve different scales
of reuse, and choosing the wrong one
creates hidden coupling. You should hear
this section as a practical explanation of
what to write in YAML, why that YAML
exists, and what breaks when the boundary
is missing.

A reusable workflow declared with on
workflow_call is a workflow file that
another workflow invokes as a job. It
accepts typed inputs, explicitly named
secrets, and optional outputs. The caller
decides when the reusable workflow runs,
while the called workflow owns the
standard implementation. This split is the
heart of the central shared-actions
repository pattern.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
jobs:
  call-build:
    uses: my-org/shared-actions/.github/workflows/build-docker.yml@v1
    with:
      sha: ${{ github.sha }}
      imageName: my-service
      buildCommand: mvn -B package
    secrets: inherit
```

### The "checkout inside a composite" trap
The "checkout inside a composite" trap is
where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that
composite actions and reusable workflows
solve different scales of reuse, and
choosing the wrong one creates hidden
coupling. You should hear this section as
a practical explanation of what to write
in YAML, why that YAML exists, and what
breaks when the boundary is missing.

A composite action is step-level reuse. It
is best for setup, validation,
authentication, cache handling, or small
command sequences that should run inside a
caller job. It cannot define jobs,
runners, environments, or job-level
permissions, so it should not pretend to
be an entire pipeline.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### The "local action inside a reusable" trap (why `uses: ./action-x` breaks)
The "local action inside a reusable" trap
(why `uses: ./action-x` breaks) is where
you connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that composite actions and
reusable workflows solve different scales
of reuse, and choosing the wrong one
creates hidden coupling. You should hear
this section as a practical explanation of
what to write in YAML, why that YAML
exists, and what breaks when the boundary
is missing.

A reusable workflow declared with on
workflow_call is a workflow file that
another workflow invokes as a job. It
accepts typed inputs, explicitly named
secrets, and optional outputs. The caller
decides when the reusable workflow runs,
while the called workflow owns the
standard implementation. This split is the
heart of the central shared-actions
repository pattern.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Decision tree with concrete examples
Decision tree with concrete examples is
where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that
composite actions and reusable workflows
solve different scales of reuse, and
choosing the wrong one creates hidden
coupling. You should hear this section as
a practical explanation of what to write
in YAML, why that YAML exists, and what
breaks when the boundary is missing.

In a production organization, this matters
because the workflow is not a private
script on one laptop. It is a shared
contract between developers, reviewers,
security teams, release managers, and
operators. When the contract is vague,
teams debug by superstition; when the
contract is explicit, a failed run usually
tells you exactly which boundary needs
attention.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Production mental rehearsal
Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Composite
actions vs reusable workflows -- the
decision framework. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Composite
actions vs reusable workflows -- the
decision framework. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Composite actions vs
reusable workflows -- the decision
framework. The goal is to make the
listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Composite
actions vs reusable workflows -- the
decision framework. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Composite actions vs reusable workflows
-- the decision framework. The goal is to
make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Composite
actions vs reusable workflows -- the
decision framework. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Composite
actions vs reusable workflows -- the
decision framework. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Composite actions vs
reusable workflows -- the decision
framework. The goal is to make the
listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 7 -- The central-actions-repo pattern
In this chapter you will learn how to
reason about The central-actions-repo
pattern as part of a production GitHub
Actions platform. The objective is not to
memorize syntax. The objective is to build
a mental model that lets you predict how a
workflow behaves when a pull request
opens, a comment asks for a deployment, a
container image is promoted, or a reusable
workflow changes in shared-actions.

### Two-repo topology: shared-actions + N consumer repos
Two-repo topology: shared-actions + N
consumer repos is where you connect the
chapter idea to a concrete production
behavior. In this chapter, the central
idea is that a central shared-actions
repository lets platform teams publish the
golden path once while consumer
repositories stay thin. You should hear
this section as a practical explanation of
what to write in YAML, why that YAML
exists, and what breaks when the boundary
is missing.

The operations instruction is to design
every important job with a timeout, a
concurrency group when shared state is
touched, and a clear run name. Timeouts
stop stuck runs from consuming minutes
forever. Concurrency groups prevent races.
Run names make the Actions list readable
during an incident.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
# consumer repository
jobs:
  test:
    uses: my-org/shared-actions/.github/workflows/test-java-mvn.yml@v1
    with:
      javaVersion: '21'
    secrets: inherit
```

### Folder structure of a central actions repo
Folder structure of a central actions repo
is where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that a
central shared-actions repository lets
platform teams publish the golden path
once while consumer repositories stay
thin. You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

A useful way to reason about the pattern
is to ask what would happen if ten service
repositories had to make the same change
tomorrow morning. If the answer is ten
manual pull requests with copied YAML, the
design is still too local. If the answer
is one change in shared-actions plus
controlled version rollout, the platform
is doing real work.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Semantic versioning: tag SHA + moving major tag (`v1`, `v1.2.3`)
Semantic versioning: tag SHA + moving
major tag (`v1`, `v1.2.3`) is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that a central
shared-actions repository lets platform
teams publish the golden path once while
consumer repositories stay thin. You
should hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

The operations instruction is to design
every important job with a timeout, a
concurrency group when shared state is
touched, and a clear run name. Timeouts
stop stuck runs from consuming minutes
forever. Concurrency groups prevent races.
Run names make the Actions list readable
during an incident.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### CODEOWNERS, PR review policies, protected branches
CODEOWNERS, PR review policies, protected
branches is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that a
central shared-actions repository lets
platform teams publish the golden path
once while consumer repositories stay
thin. You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

The practical instruction is to keep
consumer workflows readable. A reviewer in
my-service should be able to see the
intent of the pipeline in a minute: test,
scan, build, deploy, release. The
implementation details should live in a
reusable workflow or a composite action
where they can be reviewed once and
improved for everyone.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Consumer pinning strategies: `@v1` vs `@<sha>` vs `@main`
Consumer pinning strategies: `@v1` vs
`@<sha>` vs `@main` is where you connect
the chapter idea to a concrete production
behavior. In this chapter, the central
idea is that a central shared-actions
repository lets platform teams publish the
golden path once while consumer
repositories stay thin. You should hear
this section as a practical explanation of
what to write in YAML, why that YAML
exists, and what breaks when the boundary
is missing.

The security instruction is to start from
permissions: {} and add only the scopes
the job actually needs. This habit
prevents a test job from accidentally
receiving package write access or an
untrusted pull request from reaching
secrets. Least privilege is not
decoration; it is how you limit the blast
radius of a compromised step.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Migration playbook: adopting the pattern in an existing org
Migration playbook: adopting the pattern
in an existing org is where you connect
the chapter idea to a concrete production
behavior. In this chapter, the central
idea is that a central shared-actions
repository lets platform teams publish the
golden path once while consumer
repositories stay thin. You should hear
this section as a practical explanation of
what to write in YAML, why that YAML
exists, and what breaks when the boundary
is missing.

In a production organization, this matters
because the workflow is not a private
script on one laptop. It is a shared
contract between developers, reviewers,
security teams, release managers, and
operators. When the contract is vague,
teams debug by superstition; when the
contract is explicit, a failed run usually
tells you exactly which boundary needs
attention.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 8 -- Building a Java + Maven pipeline end-to-end
In this chapter you will learn how to
reason about Building a Java + Maven
pipeline end-to-end as part of a
production GitHub Actions platform. The
objective is not to memorize syntax. The
objective is to build a mental model that
lets you predict how a workflow behaves
when a pull request opens, a comment asks
for a deployment, a container image is
promoted, or a reusable workflow changes
in shared-actions.

### The consumer repo layout
The consumer repo layout is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that a Java and Maven
service pipeline connects tests, quality
signals, cache behavior, container builds,
and merge queue safety. You should hear
this section as a practical explanation of
what to write in YAML, why that YAML
exists, and what breaks when the boundary
is missing.

The failure mode to prevent is silent
drift. Drift appears when one service has
an older test command, another has a
missing permission, a third has an unsafe
deploy condition, and nobody notices until
an incident. GitHub Actions gives you the
primitives to avoid drift, but you have to
choose the reuse boundary deliberately.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
on:
  pull_request:
  merge_group:
  push:
    branches: [main]
jobs:
  test:
    uses: my-org/shared-actions/.github/workflows/test-java-mvn.yml@v1
    with:
      javaVersion: '21'
      useCompose: true
    secrets: inherit
```

### `ci.yml` -- PR checks: unit tests, integration tests (with compose), sonar
`ci.yml` -- PR checks: unit tests,
integration tests (with compose), sonar is
where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that a Java
and Maven service pipeline connects tests,
quality signals, cache behavior, container
builds, and merge queue safety. You should
hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

The security instruction is to start from
permissions: {} and add only the scopes
the job actually needs. This habit
prevents a test job from accidentally
receiving package write access or an
untrusted pull request from reaching
secrets. Least privilege is not
decoration; it is how you limit the blast
radius of a compromised step.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Cache strategy: Maven `~/.m2`, node_modules, docker layers
Cache strategy: Maven `~/.m2`,
node_modules, docker layers is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that a Java and Maven
service pipeline connects tests, quality
signals, cache behavior, container builds,
and merge queue safety. You should hear
this section as a practical explanation of
what to write in YAML, why that YAML
exists, and what breaks when the boundary
is missing.

In a production organization, this matters
because the workflow is not a private
script on one laptop. It is a shared
contract between developers, reviewers,
security teams, release managers, and
operators. When the contract is vague,
teams debug by superstition; when the
contract is explicit, a failed run usually
tells you exactly which boundary needs
attention.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### paths-filter for monorepos, `on: merge_group` for merge queues
paths-filter for monorepos, `on:
merge_group` for merge queues is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that a Java and Maven
service pipeline connects tests, quality
signals, cache behavior, container builds,
and merge queue safety. You should hear
this section as a practical explanation of
what to write in YAML, why that YAML
exists, and what breaks when the boundary
is missing.

The security instruction is to start from
permissions: {} and add only the scopes
the job actually needs. This habit
prevents a test job from accidentally
receiving package write access or an
untrusted pull request from reaching
secrets. Least privilege is not
decoration; it is how you limit the blast
radius of a compromised step.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Building the Docker image (multi-stage, multi-arch)
Building the Docker image (multi-stage,
multi-arch) is where you connect the
chapter idea to a concrete production
behavior. In this chapter, the central
idea is that a Java and Maven service
pipeline connects tests, quality signals,
cache behavior, container builds, and
merge queue safety. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

The runner is the machine that executes a
job. GitHub-hosted runners are disposable
and simple, while self-hosted runners can
reach private networks or provide special
hardware. Self-hosted runners also create
cleanup responsibilities, because files
and credentials can persist if you do not
remove them after a job.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 9 -- Docker: build, sign, scan, promote
In this chapter you will learn how to
reason about Docker: build, sign, scan,
promote as part of a production GitHub
Actions platform. The objective is not to
memorize syntax. The objective is to build
a mental model that lets you predict how a
workflow behaves when a pull request
opens, a comment asks for a deployment, a
container image is promoted, or a reusable
workflow changes in shared-actions.

### Multi-arch builds with `docker buildx` and manifest merging
Multi-arch builds with `docker buildx` and
manifest merging is where you connect the
chapter idea to a concrete production
behavior. In this chapter, the central
idea is that container delivery is not
just docker build, because production
pipelines must prove what was built, scan
it, sign it, and promote the same digest.
You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

The runner is the machine that executes a
job. GitHub-hosted runners are disposable
and simple, while self-hosted runners can
reach private networks or provide special
hardware. Self-hosted runners also create
cleanup responsibilities, because files
and credentials can persist if you do not
remove them after a job.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
jobs:
  docker:
    uses: my-org/shared-actions/.github/workflows/build-docker.yml@v1
    permissions:
      contents: read
      packages: write
      id-token: write
    with:
      sha: ${{ github.sha }}
      imageName: my-service
      signImage: 'true'
      scanImage: 'true'
    secrets: inherit
```

### Buildkit remote registry cache -- why registry beats GHA cache at scale
Buildkit remote registry cache -- why
registry beats GHA cache at scale is where
you connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that container delivery is
not just docker build, because production
pipelines must prove what was built, scan
it, sign it, and promote the same digest.
You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

The failure mode to prevent is silent
drift. Drift appears when one service has
an older test command, another has a
missing permission, a third has an unsafe
deploy condition, and nobody notices until
an incident. GitHub Actions gives you the
primitives to avoid drift, but you have to
choose the reuse boundary deliberately.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Keyless signing with cosign + OIDC
Keyless signing with cosign + OIDC is
where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that
container delivery is not just docker
build, because production pipelines must
prove what was built, scan it, sign it,
and promote the same digest. You should
hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

A useful way to reason about the pattern
is to ask what would happen if ten service
repositories had to make the same change
tomorrow morning. If the answer is ten
manual pull requests with copied YAML, the
design is still too local. If the answer
is one change in shared-actions plus
controlled version rollout, the platform
is doing real work.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### SBOMs (SPDX) and `cosign attest`
SBOMs (SPDX) and `cosign attest` is where
you connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that container delivery is
not just docker build, because production
pipelines must prove what was built, scan
it, sign it, and promote the same digest.
You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

The operations instruction is to design
every important job with a timeout, a
concurrency group when shared state is
touched, and a clear run name. Timeouts
stop stuck runs from consuming minutes
forever. Concurrency groups prevent races.
Run names make the Actions list readable
during an incident.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### SLSA build provenance with `actions/attest-build-provenance`
SLSA build provenance with
`actions/attest-build-provenance` is where
you connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that container delivery is
not just docker build, because production
pipelines must prove what was built, scan
it, sign it, and promote the same digest.
You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

The practical instruction is to keep
consumer workflows readable. A reviewer in
my-service should be able to see the
intent of the pipeline in a minute: test,
scan, build, deploy, release. The
implementation details should live in a
reusable workflow or a composite action
where they can be reviewed once and
improved for everyone.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Trivy scans, SARIF upload, HIGH/CRITICAL gates
Trivy scans, SARIF upload, HIGH/CRITICAL
gates is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that
container delivery is not just docker
build, because production pipelines must
prove what was built, scan it, sign it,
and promote the same digest. You should
hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

A useful way to reason about the pattern
is to ask what would happen if ten service
repositories had to make the same change
tomorrow morning. If the answer is ten
manual pull requests with copied YAML, the
design is still too local. If the answer
is one change in shared-actions plus
controlled version rollout, the platform
is doing real work.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Image promotion: build-once-deploy-many with `regctl`
Image promotion: build-once-deploy-many
with `regctl` is where you connect the
chapter idea to a concrete production
behavior. In this chapter, the central
idea is that container delivery is not
just docker build, because production
pipelines must prove what was built, scan
it, sign it, and promote the same digest.
You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

A GitHub Environment is a deployment
governance object, not just a string
variable. When a job declares environment:
prod, GitHub can apply required reviewers,
wait timers, environment secrets, and
deployment history. That makes the
environment line one of the most important
safety controls in a deployment workflow.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Base image awareness (source-hash tagging, registry inspect, not `vars`)
Base image awareness (source-hash tagging,
registry inspect, not `vars`) is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that container delivery is
not just docker build, because production
pipelines must prove what was built, scan
it, sign it, and promote the same digest.
You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

The practical instruction is to keep
consumer workflows readable. A reviewer in
my-service should be able to see the
intent of the pipeline in a minute: test,
scan, build, deploy, release. The
implementation details should live in a
reusable workflow or a composite action
where they can be reviewed once and
improved for everyone.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 10 -- Deploying to Kubernetes with Helm
In this chapter you will learn how to
reason about Deploying to Kubernetes with
Helm as part of a production GitHub
Actions platform. The objective is not to
memorize syntax. The objective is to build
a mental model that lets you predict how a
workflow behaves when a pull request
opens, a comment asks for a deployment, a
container image is promoted, or a reusable
workflow changes in shared-actions.

### `helm upgrade --install`, `--wait`, `--atomic`, `--timeout`
`helm upgrade --install`, `--wait`,
`--atomic`, `--timeout` is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that Kubernetes deployment
work is safest when Helm, rollout checks,
smoke tests, environment gates, and
deployment records agree. You should hear
this section as a practical explanation of
what to write in YAML, why that YAML
exists, and what breaks when the boundary
is missing.

The practical instruction is to keep
consumer workflows readable. A reviewer in
my-service should be able to see the
intent of the pipeline in a minute: test,
scan, build, deploy, release. The
implementation details should live in a
reusable workflow or a composite action
where they can be reviewed once and
improved for everyone.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
jobs:
  deploy:
    uses: my-org/shared-actions/.github/workflows/deploy-k8s.yml@v1
    with:
      environment: staging
      imageName: <registry>/my-service
      imageTag: ${{ github.sha }}
      namespace: my-service-staging
      awsAccountId: <aws-account-id>
      awsRegion: <region>
      clusterName: shared-cluster
      roleName: deployer
```

### Rollout status polling with `kubectl rollout status`
Rollout status polling with `kubectl
rollout status` is where you connect the
chapter idea to a concrete production
behavior. In this chapter, the central
idea is that Kubernetes deployment work is
safest when Helm, rollout checks, smoke
tests, environment gates, and deployment
records agree. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

The failure mode to prevent is silent
drift. Drift appears when one service has
an older test command, another has a
missing permission, a third has an unsafe
deploy condition, and nobody notices until
an incident. GitHub Actions gives you the
primitives to avoid drift, but you have to
choose the reuse boundary deliberately.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Smoke tests as part of the pipeline
Smoke tests as part of the pipeline is
where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that
Kubernetes deployment work is safest when
Helm, rollout checks, smoke tests,
environment gates, and deployment records
agree. You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

The practical instruction is to keep
consumer workflows readable. A reviewer in
my-service should be able to see the
intent of the pipeline in a minute: test,
scan, build, deploy, release. The
implementation details should live in a
reusable workflow or a composite action
where they can be reviewed once and
improved for everyone.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Auto-rollback with `helm rollback` on failure
Auto-rollback with `helm rollback` on
failure is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that
Kubernetes deployment work is safest when
Helm, rollout checks, smoke tests,
environment gates, and deployment records
agree. You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

A useful way to reason about the pattern
is to ask what would happen if ten service
repositories had to make the same change
tomorrow morning. If the answer is ten
manual pull requests with copied YAML, the
design is still too local. If the answer
is one change in shared-actions plus
controlled version rollout, the platform
is doing real work.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### GitHub Deployments API -- surfacing status in the PR timeline
GitHub Deployments API -- surfacing status
in the PR timeline is where you connect
the chapter idea to a concrete production
behavior. In this chapter, the central
idea is that Kubernetes deployment work is
safest when Helm, rollout checks, smoke
tests, environment gates, and deployment
records agree. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

A GitHub Environment is a deployment
governance object, not just a string
variable. When a job declares environment:
prod, GitHub can apply required reviewers,
wait timers, environment secrets, and
deployment history. That makes the
environment line one of the most important
safety controls in a deployment workflow.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Canary and blue-green: when each fits
Canary and blue-green: when each fits is
where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that
Kubernetes deployment work is safest when
Helm, rollout checks, smoke tests,
environment gates, and deployment records
agree. You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

The operations instruction is to design
every important job with a timeout, a
concurrency group when shared state is
touched, and a clear run name. Timeouts
stop stuck runs from consuming minutes
forever. Concurrency groups prevent races.
Run names make the Actions list readable
during an incident.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Cosign verify at deploy time (registry-side verification)
Cosign verify at deploy time
(registry-side verification) is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that Kubernetes deployment
work is safest when Helm, rollout checks,
smoke tests, environment gates, and
deployment records agree. You should hear
this section as a practical explanation of
what to write in YAML, why that YAML
exists, and what breaks when the boundary
is missing.

A GitHub Environment is a deployment
governance object, not just a string
variable. When a job declares environment:
prod, GitHub can apply required reviewers,
wait timers, environment secrets, and
deployment history. That makes the
environment line one of the most important
safety controls in a deployment workflow.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 11 -- Infrastructure as Code (Pulumi / Terraform in Actions)
In this chapter you will learn how to
reason about Infrastructure as Code
(Pulumi / Terraform in Actions) as part of
a production GitHub Actions platform. The
objective is not to memorize syntax. The
objective is to build a mental model that
lets you predict how a workflow behaves
when a pull request opens, a comment asks
for a deployment, a container image is
promoted, or a reusable workflow changes
in shared-actions.

### Plan on PR, apply on merge -- the golden pattern
Plan on PR, apply on merge -- the golden
pattern is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that
infrastructure changes need the same
review loop as application code, with plan
on pull request and apply only after trust
is established. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

The operations instruction is to design
every important job with a timeout, a
concurrency group when shared state is
touched, and a clear run name. Timeouts
stop stuck runs from consuming minutes
forever. Concurrency groups prevent races.
Run names make the Actions list readable
during an incident.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
on:
  pull_request:
    paths: [infra/**]
jobs:
  plan:
    uses: my-org/shared-actions/.github/workflows/pulumi-plan.yml@v1
    permissions:
      contents: read
      id-token: write
      pull-requests: write
    secrets: inherit
```

### Stack init, refresh, apply, cancel -- a lifecycle walkthrough
Stack init, refresh, apply, cancel -- a
lifecycle walkthrough is where you connect
the chapter idea to a concrete production
behavior. In this chapter, the central
idea is that infrastructure changes need
the same review loop as application code,
with plan on pull request and apply only
after trust is established. You should
hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

In a production organization, this matters
because the workflow is not a private
script on one laptop. It is a shared
contract between developers, reviewers,
security teams, release managers, and
operators. When the contract is vague,
teams debug by superstition; when the
contract is explicit, a failed run usually
tells you exactly which boundary needs
attention.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### PR-plan-comment via `github-script` (safely!)
PR-plan-comment via `github-script`
(safely!) is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that
infrastructure changes need the same
review loop as application code, with plan
on pull request and apply only after trust
is established. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

The issue_comment event is attached to an
issue-shaped payload, even when the
comment is on a pull request. That means
you do not automatically receive the pull
request head SHA in the same convenient
place as pull_request. A safe ChatOps
workflow first verifies the issue is a
pull request, fetches the pull request
details through the API, checks the
commenter authorization, and only then
fans out to build or deploy jobs.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Drift detection with scheduled `pulumi refresh` / `terraform plan`
Drift detection with scheduled `pulumi
refresh` / `terraform plan` is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that infrastructure
changes need the same review loop as
application code, with plan on pull
request and apply only after trust is
established. You should hear this section
as a practical explanation of what to
write in YAML, why that YAML exists, and
what breaks when the boundary is missing.

The operations instruction is to design
every important job with a timeout, a
concurrency group when shared state is
touched, and a clear run name. Timeouts
stop stuck runs from consuming minutes
forever. Concurrency groups prevent races.
Run names make the Actions list readable
during an incident.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### State backends and lock semantics under CI concurrency
State backends and lock semantics under CI
concurrency is where you connect the
chapter idea to a concrete production
behavior. In this chapter, the central
idea is that infrastructure changes need
the same review loop as application code,
with plan on pull request and apply only
after trust is established. You should
hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

Concurrency is the guardrail that prevents
two runs from manipulating the same shared
target at the same time. A deploy job
should usually key concurrency by
environment and namespace, not only by
commit. That choice prevents two different
commits from racing into the same cluster
and leaving operators unsure which version
is live.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 12 -- PR-comment triggers (ChatOps)
In this chapter you will learn how to
reason about PR-comment triggers (ChatOps)
as part of a production GitHub Actions
platform. The objective is not to memorize
syntax. The objective is to build a mental
model that lets you predict how a workflow
behaves when a pull request opens, a
comment asks for a deployment, a container
image is promoted, or a reusable workflow
changes in shared-actions.

### The `issue_comment` event: what payload you get, what you do not
The `issue_comment` event: what payload
you get, what you do not is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that PR-comment triggers
make temporary deployments easy, but they
must reconstruct pull request context and
authorize the commenter. You should hear
this section as a practical explanation of
what to write in YAML, why that YAML
exists, and what breaks when the boundary
is missing.

The issue_comment event is attached to an
issue-shaped payload, even when the
comment is on a pull request. That means
you do not automatically receive the pull
request head SHA in the same convenient
place as pull_request. A safe ChatOps
workflow first verifies the issue is a
pull request, fetches the pull request
details through the API, checks the
commenter authorization, and only then
fans out to build or deploy jobs.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
on:
  issue_comment:
    types: [created]
jobs:
  deploy-dev01:
    if: >-
      github.event.issue.pull_request &&
      contains(github.event.comment.body, 'deploy dev01')
    uses: my-org/shared-actions/.github/workflows/docker-comment-triggers.yml@v1
    secrets: inherit
```

### Concurrency: why `github.event.pull_request.head.sha` fails here
Concurrency: why
`github.event.pull_request.head.sha` fails
here is where you connect the chapter idea
to a concrete production behavior. In this
chapter, the central idea is that
PR-comment triggers make temporary
deployments easy, but they must
reconstruct pull request context and
authorize the commenter. You should hear
this section as a practical explanation of
what to write in YAML, why that YAML
exists, and what breaks when the boundary
is missing.

Concurrency is the guardrail that prevents
two runs from manipulating the same shared
target at the same time. A deploy job
should usually key concurrency by
environment and namespace, not only by
commit. That choice prevents two different
commits from racing into the same cluster
and leaving operators unsure which version
is live.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### The fan-out pattern: one job per comment-phrase x env x artifact
The fan-out pattern: one job per
comment-phrase x env x artifact is where
you connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that PR-comment triggers
make temporary deployments easy, but they
must reconstruct pull request context and
authorize the commenter. You should hear
this section as a practical explanation of
what to write in YAML, why that YAML
exists, and what breaks when the boundary
is missing.

The issue_comment event is attached to an
issue-shaped payload, even when the
comment is on a pull request. That means
you do not automatically receive the pull
request head SHA in the same convenient
place as pull_request. A safe ChatOps
workflow first verifies the issue is a
pull request, fetches the pull request
details through the API, checks the
commenter authorization, and only then
fans out to build or deploy jobs.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Commenter authorization -- closing the pwn-request hole
Commenter authorization -- closing the
pwn-request hole is where you connect the
chapter idea to a concrete production
behavior. In this chapter, the central
idea is that PR-comment triggers make
temporary deployments easy, but they must
reconstruct pull request context and
authorize the commenter. You should hear
this section as a practical explanation of
what to write in YAML, why that YAML
exists, and what breaks when the boundary
is missing.

The issue_comment event is attached to an
issue-shaped payload, even when the
comment is on a pull request. That means
you do not automatically receive the pull
request head SHA in the same convenient
place as pull_request. A safe ChatOps
workflow first verifies the issue is a
pull request, fetches the pull request
details through the API, checks the
commenter authorization, and only then
fans out to build or deploy jobs.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Sample phrases: `deploy dev01`, `deploy staging`, `docker push`
Sample phrases: `deploy dev01`, `deploy
staging`, `docker push` is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that PR-comment triggers
make temporary deployments easy, but they
must reconstruct pull request context and
authorize the commenter. You should hear
this section as a practical explanation of
what to write in YAML, why that YAML
exists, and what breaks when the boundary
is missing.

A GitHub Environment is a deployment
governance object, not just a string
variable. When a job declares environment:
prod, GitHub can apply required reviewers,
wait timers, environment secrets, and
deployment history. That makes the
environment line one of the most important
safety controls in a deployment workflow.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 13 -- Release and version management
In this chapter you will learn how to
reason about Release and version
management as part of a production GitHub
Actions platform. The objective is not to
memorize syntax. The objective is to build
a mental model that lets you predict how a
workflow behaves when a pull request
opens, a comment asks for a deployment, a
container image is promoted, or a reusable
workflow changes in shared-actions.

### semantic-release vs release-please vs manual
semantic-release vs release-please vs
manual is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that
release management connects semantic
versions, Git tags, generated notes,
package publication, image tags, and
rollback choices. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

The practical instruction is to keep
consumer workflows readable. A reviewer in
my-service should be able to see the
intent of the pipeline in a minute: test,
scan, build, deploy, release. The
implementation details should live in a
reusable workflow or a composite action
where they can be reviewed once and
improved for everyone.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
jobs:
  release:
    uses: my-org/shared-actions/.github/workflows/mvn-release.yml@v1
    permissions:
      contents: write
      packages: write
    with:
      javaVersion: '21'
    secrets: inherit
```

### Tagging with `GITHUB_TOKEN` limitation (no downstream trigger)
Tagging with `GITHUB_TOKEN` limitation (no
downstream trigger) is where you connect
the chapter idea to a concrete production
behavior. In this chapter, the central
idea is that release management connects
semantic versions, Git tags, generated
notes, package publication, image tags,
and rollback choices. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

Permissions are evaluated at workflow and
job boundaries, not inside a shell
command. A called reusable workflow can
request the scopes its jobs need, but the
caller must not assume those scopes
magically appear from nowhere. When in
doubt, make permissions explicit at the
job that calls the reusable workflow and
in the reusable workflow jobs that perform
privileged work.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### GitHub App installation tokens as the alternative
GitHub App installation tokens as the
alternative is where you connect the
chapter idea to a concrete production
behavior. In this chapter, the central
idea is that release management connects
semantic versions, Git tags, generated
notes, package publication, image tags,
and rollback choices. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

Permissions are evaluated at workflow and
job boundaries, not inside a shell
command. A called reusable workflow can
request the scopes its jobs need, but the
caller must not assume those scopes
magically appear from nowhere. When in
doubt, make permissions explicit at the
job that calls the reusable workflow and
in the reusable workflow jobs that perform
privileged work.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Publishing Docker images tagged with the release
Publishing Docker images tagged with the
release is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that
release management connects semantic
versions, Git tags, generated notes,
package publication, image tags, and
rollback choices. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

A useful way to reason about the pattern
is to ask what would happen if ten service
repositories had to make the same change
tomorrow morning. If the answer is ten
manual pull requests with copied YAML, the
design is still too local. If the answer
is one change in shared-actions plus
controlled version rollout, the platform
is doing real work.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Rolling back a release
Rolling back a release is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that release management
connects semantic versions, Git tags,
generated notes, package publication,
image tags, and rollback choices. You
should hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

The operations instruction is to design
every important job with a timeout, a
concurrency group when shared state is
touched, and a clear run name. Timeouts
stop stuck runs from consuming minutes
forever. Concurrency groups prevent races.
Run names make the Actions list readable
during an incident.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 14 -- Secrets and security
In this chapter you will learn how to
reason about Secrets and security as part
of a production GitHub Actions platform.
The objective is not to memorize syntax.
The objective is to build a mental model
that lets you predict how a workflow
behaves when a pull request opens, a
comment asks for a deployment, a container
image is promoted, or a reusable workflow
changes in shared-actions.

### The threat model: what an attacker in a PR can do
The threat model: what an attacker in a PR
can do is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that the
pipeline is part of the attack surface, so
least privilege, OIDC, fork safety,
pinning, and secret hygiene are design
requirements. You should hear this section
as a practical explanation of what to
write in YAML, why that YAML exists, and
what breaks when the boundary is missing.

The practical instruction is to keep
consumer workflows readable. A reviewer in
my-service should be able to see the
intent of the pipeline in a minute: test,
scan, build, deploy, release. The
implementation details should live in a
reusable workflow or a composite action
where they can be reviewed once and
improved for everyone.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
permissions: {}
jobs:
  cloud:
    runs-on: ubuntu-latest
    permissions:
      contents: read
      id-token: write
    steps:
      - uses: my-org/shared-actions/action-aws-auth@v1
        with:
          awsAccountId: <aws-account-id>
          awsRegion: <region>
          roleName: gha-deployer
```

### `GITHUB_TOKEN` scopes and defaults
`GITHUB_TOKEN` scopes and defaults is
where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that the
pipeline is part of the attack surface, so
least privilege, OIDC, fork safety,
pinning, and secret hygiene are design
requirements. You should hear this section
as a practical explanation of what to
write in YAML, why that YAML exists, and
what breaks when the boundary is missing.

Permissions are evaluated at workflow and
job boundaries, not inside a shell
command. A called reusable workflow can
request the scopes its jobs need, but the
caller must not assume those scopes
magically appear from nowhere. When in
doubt, make permissions explicit at the
job that calls the reusable workflow and
in the reusable workflow jobs that perform
privileged work.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Per-repo, per-environment, and org-level secrets
Per-repo, per-environment, and org-level
secrets is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that the
pipeline is part of the attack surface, so
least privilege, OIDC, fork safety,
pinning, and secret hygiene are design
requirements. You should hear this section
as a practical explanation of what to
write in YAML, why that YAML exists, and
what breaks when the boundary is missing.

Secrets are intentionally hard to pass
implicitly because accidental secret
exposure is one of the most common CI/CD
risks. Use secrets: inherit only when the
reusable workflow is trusted and
documented. Enumerate secrets when a
workflow has a narrow purpose or when you
want the call site to reveal exactly what
sensitive material is involved.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### OIDC federation to AWS, GCP, Azure -- full trust policy templates
OIDC federation to AWS, GCP, Azure -- full
trust policy templates is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that the pipeline is part
of the attack surface, so least privilege,
OIDC, fork safety, pinning, and secret
hygiene are design requirements. You
should hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

A useful way to reason about the pattern
is to ask what would happen if ten service
repositories had to make the same change
tomorrow morning. If the answer is ten
manual pull requests with copied YAML, the
design is still too local. If the answer
is one change in shared-actions plus
controlled version rollout, the platform
is doing real work.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Never inlining `${{ inputs.* }}` into `run:` / `script:` blocks
Never inlining `${{ inputs.* }}` into
`run:` / `script:` blocks is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that the pipeline is part
of the attack surface, so least privilege,
OIDC, fork safety, pinning, and secret
hygiene are design requirements. You
should hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

The operations instruction is to design
every important job with a timeout, a
concurrency group when shared state is
touched, and a clear run name. Timeouts
stop stuck runs from consuming minutes
forever. Concurrency groups prevent races.
Run names make the Actions list readable
during an incident.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### `pull_request` vs `pull_request_target` -- fork safety
`pull_request` vs `pull_request_target` --
fork safety is where you connect the
chapter idea to a concrete production
behavior. In this chapter, the central
idea is that the pipeline is part of the
attack surface, so least privilege, OIDC,
fork safety, pinning, and secret hygiene
are design requirements. You should hear
this section as a practical explanation of
what to write in YAML, why that YAML
exists, and what breaks when the boundary
is missing.

The failure mode to prevent is silent
drift. Drift appears when one service has
an older test command, another has a
missing permission, a third has an unsafe
deploy condition, and nobody notices until
an incident. GitHub Actions gives you the
primitives to avoid drift, but you have to
choose the reuse boundary deliberately.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### SHA-pinning third-party actions with pinact
SHA-pinning third-party actions with
pinact is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that the
pipeline is part of the attack surface, so
least privilege, OIDC, fork safety,
pinning, and secret hygiene are design
requirements. You should hear this section
as a practical explanation of what to
write in YAML, why that YAML exists, and
what breaks when the boundary is missing.

The practical instruction is to keep
consumer workflows readable. A reviewer in
my-service should be able to see the
intent of the pipeline in a minute: test,
scan, build, deploy, release. The
implementation details should live in a
reusable workflow or a composite action
where they can be reviewed once and
improved for everyone.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Required-secrets checklist per reusable
Required-secrets checklist per reusable is
where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that the
pipeline is part of the attack surface, so
least privilege, OIDC, fork safety,
pinning, and secret hygiene are design
requirements. You should hear this section
as a practical explanation of what to
write in YAML, why that YAML exists, and
what breaks when the boundary is missing.

A reusable workflow declared with on
workflow_call is a workflow file that
another workflow invokes as a job. It
accepts typed inputs, explicitly named
secrets, and optional outputs. The caller
decides when the reusable workflow runs,
while the called workflow owns the
standard implementation. This split is the
heart of the central shared-actions
repository pattern.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Post-cleanup for self-hosted runners
Post-cleanup for self-hosted runners is
where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that the
pipeline is part of the attack surface, so
least privilege, OIDC, fork safety,
pinning, and secret hygiene are design
requirements. You should hear this section
as a practical explanation of what to
write in YAML, why that YAML exists, and
what breaks when the boundary is missing.

The runner is the machine that executes a
job. GitHub-hosted runners are disposable
and simple, while self-hosted runners can
reach private networks or provide special
hardware. Self-hosted runners also create
cleanup responsibilities, because files
and credentials can persist if you do not
remove them after a job.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 15 -- Caching and artifacts
In this chapter you will learn how to
reason about Caching and artifacts as part
of a production GitHub Actions platform.
The objective is not to memorize syntax.
The objective is to build a mental model
that lets you predict how a workflow
behaves when a pull request opens, a
comment asks for a deployment, a container
image is promoted, or a reusable workflow
changes in shared-actions.

### `actions/cache/*` mechanics: keys, restore-keys, scope, immutability
`actions/cache/*` mechanics: keys,
restore-keys, scope, immutability is where
you connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that caches and artifacts
are data planes for the pipeline, and
their key design determines whether runs
are fast or confusing. You should hear
this section as a practical explanation of
what to write in YAML, why that YAML
exists, and what breaks when the boundary
is missing.

Permissions are evaluated at workflow and
job boundaries, not inside a shell
command. A called reusable workflow can
request the scopes its jobs need, but the
caller must not assume those scopes
magically appear from nowhere. When in
doubt, make permissions explicit at the
job that calls the reusable workflow and
in the reusable workflow jobs that perform
privileged work.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
steps:
  - uses: actions/cache/restore@v4
    id: m2
    with:
      path: ~/.m2/repository
      key: m2-${{ runner.os }}-${{ hashFiles('**/pom.xml') }}
      restore-keys: |
        m2-${{ runner.os }}-
  - run: mvn -B test
  - uses: actions/cache/save@v4
    if: steps.m2.outputs.cache-hit != 'true'
    with:
      path: ~/.m2/repository
      key: ${{ steps.m2.outputs.cache-primary-key }}
```

### 10 GB cache cap and eviction; monorepo mitigations
10 GB cache cap and eviction; monorepo
mitigations is where you connect the
chapter idea to a concrete production
behavior. In this chapter, the central
idea is that caches and artifacts are data
planes for the pipeline, and their key
design determines whether runs are fast or
confusing. You should hear this section as
a practical explanation of what to write
in YAML, why that YAML exists, and what
breaks when the boundary is missing.

The operations instruction is to design
every important job with a timeout, a
concurrency group when shared state is
touched, and a clear run name. Timeouts
stop stuck runs from consuming minutes
forever. Concurrency groups prevent races.
Run names make the Actions list readable
during an incident.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Buildkit remote registry cache (revisited from Chapter 9)
Buildkit remote registry cache (revisited
from Chapter 9) is where you connect the
chapter idea to a concrete production
behavior. In this chapter, the central
idea is that caches and artifacts are data
planes for the pipeline, and their key
design determines whether runs are fast or
confusing. You should hear this section as
a practical explanation of what to write
in YAML, why that YAML exists, and what
breaks when the boundary is missing.

In a production organization, this matters
because the workflow is not a private
script on one laptop. It is a shared
contract between developers, reviewers,
security teams, release managers, and
operators. When the contract is vague,
teams debug by superstition; when the
contract is explicit, a failed run usually
tells you exactly which boundary needs
attention.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Artifacts: upload/download, retention, cross-workflow sharing
Artifacts: upload/download, retention,
cross-workflow sharing is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that caches and artifacts
are data planes for the pipeline, and
their key design determines whether runs
are fast or confusing. You should hear
this section as a practical explanation of
what to write in YAML, why that YAML
exists, and what breaks when the boundary
is missing.

The security instruction is to start from
permissions: {} and add only the scopes
the job actually needs. This habit
prevents a test job from accidentally
receiving package write access or an
untrusted pull request from reaching
secrets. Least privilege is not
decoration; it is how you limit the blast
radius of a compromised step.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Production mental rehearsal
Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Caching and
artifacts. The goal is to make the
listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Caching and
artifacts. The goal is to make the
listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Caching and artifacts.
The goal is to make the listener able to
pause the NotebookLM episode, open a
workflow file, and explain not only what
will run but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Caching and
artifacts. The goal is to make the
listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Caching and artifacts. The goal is to
make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Caching and
artifacts. The goal is to make the
listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Caching and
artifacts. The goal is to make the
listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Caching and artifacts.
The goal is to make the listener able to
pause the NotebookLM episode, open a
workflow file, and explain not only what
will run but why each guardrail exists.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 16 -- Observability and debugging
In this chapter you will learn how to
reason about Observability and debugging
as part of a production GitHub Actions
platform. The objective is not to memorize
syntax. The objective is to build a mental
model that lets you predict how a workflow
behaves when a pull request opens, a
comment asks for a deployment, a container
image is promoted, or a reusable workflow
changes in shared-actions.

### Job/step summaries via `$GITHUB_STEP_SUMMARY`
Job/step summaries via
`$GITHUB_STEP_SUMMARY` is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that observability turns a
workflow from a black box into a system
that developers and on-call engineers can
reason about. You should hear this section
as a practical explanation of what to
write in YAML, why that YAML exists, and
what breaks when the boundary is missing.

A useful way to reason about the pattern
is to ask what would happen if ten service
repositories had to make the same change
tomorrow morning. If the answer is ten
manual pull requests with copied YAML, the
design is still too local. If the answer
is one change in shared-actions plus
controlled version rollout, the platform
is doing real work.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
run-name: >-
  ${{ github.event_name == 'pull_request'
    && format('PR #{0}: {1}', github.event.pull_request.number, github.event.pull_request.title)
    || format('{0} on {1}', github.workflow, github.ref_name) }}
jobs:
  summarize:
    runs-on: ubuntu-latest
    steps:
      - run: echo '### Result' >> "$GITHUB_STEP_SUMMARY"
```

### `run-name:` for scannable run titles
`run-name:` for scannable run titles is
where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that
observability turns a workflow from a
black box into a system that developers
and on-call engineers can reason about.
You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

The security instruction is to start from
permissions: {} and add only the scopes
the job actually needs. This habit
prevents a test job from accidentally
receiving package write access or an
untrusted pull request from reaching
secrets. Least privilege is not
decoration; it is how you limit the blast
radius of a compromised step.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### `ACTIONS_STEP_DEBUG` / `ACTIONS_RUNNER_DEBUG` as variables (not secrets)
`ACTIONS_STEP_DEBUG` /
`ACTIONS_RUNNER_DEBUG` as variables (not
secrets) is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that
observability turns a workflow from a
black box into a system that developers
and on-call engineers can reason about.
You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

Secrets are intentionally hard to pass
implicitly because accidental secret
exposure is one of the most common CI/CD
risks. Use secrets: inherit only when the
reusable workflow is trusted and
documented. Enumerate secrets when a
workflow has a narrow purpose or when you
want the call site to reveal exactly what
sensitive material is involved.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Streaming logs, log grouping (`::group::`), annotations
Streaming logs, log grouping
(`::group::`), annotations is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that observability turns a
workflow from a black box into a system
that developers and on-call engineers can
reason about. You should hear this section
as a practical explanation of what to
write in YAML, why that YAML exists, and
what breaks when the boundary is missing.

The operations instruction is to design
every important job with a timeout, a
concurrency group when shared state is
touched, and a clear run name. Timeouts
stop stuck runs from consuming minutes
forever. Concurrency groups prevent races.
Run names make the Actions list readable
during an incident.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### tmate / SSH debug -- when it is OK, when it is not
tmate / SSH debug -- when it is OK, when
it is not is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that
observability turns a workflow from a
black box into a system that developers
and on-call engineers can reason about.
You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

In a production organization, this matters
because the workflow is not a private
script on one laptop. It is a shared
contract between developers, reviewers,
security teams, release managers, and
operators. When the contract is vague,
teams debug by superstition; when the
contract is explicit, a failed run usually
tells you exactly which boundary needs
attention.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### DORA metrics from Actions data
DORA metrics from Actions data is where
you connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that observability turns a
workflow from a black box into a system
that developers and on-call engineers can
reason about. You should hear this section
as a practical explanation of what to
write in YAML, why that YAML exists, and
what breaks when the boundary is missing.

The security instruction is to start from
permissions: {} and add only the scopes
the job actually needs. This habit
prevents a test job from accidentally
receiving package write access or an
untrusted pull request from reaching
secrets. Least privilege is not
decoration; it is how you limit the blast
radius of a compromised step.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 17 -- Versioning the shared-actions repo itself
In this chapter you will learn how to
reason about Versioning the shared-actions
repo itself as part of a production GitHub
Actions platform. The objective is not to
memorize syntax. The objective is to build
a mental model that lets you predict how a
workflow behaves when a pull request
opens, a comment asks for a deployment, a
container image is promoted, or a reusable
workflow changes in shared-actions.

### Semver for actions and reusable workflows
Semver for actions and reusable workflows
is where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that the
shared-actions repository is itself a
product, so it needs semantic versioning,
migrations, deprecation policy, and
support windows. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

A reusable workflow declared with on
workflow_call is a workflow file that
another workflow invokes as a job. It
accepts typed inputs, explicitly named
secrets, and optional outputs. The caller
decides when the reusable workflow runs,
while the called workflow owns the
standard implementation. This split is the
heart of the central shared-actions
repository pattern.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
jobs:
  move-major-tag:
    runs-on: ubuntu-latest
    permissions:
      contents: write
    steps:
      - uses: actions/checkout@v4
      - run: |
          git tag -f v1 $GITHUB_SHA
          git push origin v1 --force
```

### Moving major tags with a bot
Moving major tags with a bot is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that the shared-actions
repository is itself a product, so it
needs semantic versioning, migrations,
deprecation policy, and support windows.
You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

The practical instruction is to keep
consumer workflows readable. A reviewer in
my-service should be able to see the
intent of the pipeline in a minute: test,
scan, build, deploy, release. The
implementation details should live in a
reusable workflow or a composite action
where they can be reviewed once and
improved for everyone.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Deprecation policy, sunset windows, breaking-change comms
Deprecation policy, sunset windows,
breaking-change comms is where you connect
the chapter idea to a concrete production
behavior. In this chapter, the central
idea is that the shared-actions repository
is itself a product, so it needs semantic
versioning, migrations, deprecation
policy, and support windows. You should
hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

The failure mode to prevent is silent
drift. Drift appears when one service has
an older test command, another has a
missing permission, a third has an unsafe
deploy condition, and nobody notices until
an incident. GitHub Actions gives you the
primitives to avoid drift, but you have to
choose the reuse boundary deliberately.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Consumer migration guides
Consumer migration guides is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that the shared-actions
repository is itself a product, so it
needs semantic versioning, migrations,
deprecation policy, and support windows.
You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

In a production organization, this matters
because the workflow is not a private
script on one laptop. It is a shared
contract between developers, reviewers,
security teams, release managers, and
operators. When the contract is vague,
teams debug by superstition; when the
contract is explicit, a failed run usually
tells you exactly which boundary needs
attention.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Production mental rehearsal
Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Versioning
the shared-actions repo itself. The goal
is to make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Versioning
the shared-actions repo itself. The goal
is to make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Versioning the
shared-actions repo itself. The goal is to
make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Versioning
the shared-actions repo itself. The goal
is to make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Versioning the shared-actions repo
itself. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Versioning
the shared-actions repo itself. The goal
is to make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Versioning
the shared-actions repo itself. The goal
is to make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Versioning the
shared-actions repo itself. The goal is to
make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 18 -- Testing the shared-actions repo
In this chapter you will learn how to
reason about Testing the shared-actions
repo as part of a production GitHub
Actions platform. The objective is not to
memorize syntax. The objective is to build
a mental model that lets you predict how a
workflow behaves when a pull request
opens, a comment asks for a deployment, a
container image is promoted, or a reusable
workflow changes in shared-actions.

### Selftest workflows, mini fixtures (`tests/fixtures/mini-java`)
Selftest workflows, mini fixtures
(`tests/fixtures/mini-java`) is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that testing the
automation repository prevents a platform
change from breaking every consumer at
once. You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

The failure mode to prevent is silent
drift. Drift appears when one service has
an older test command, another has a
missing permission, a third has an unsafe
deploy condition, and nobody notices until
an incident. GitHub Actions gives you the
primitives to avoid drift, but you have to
choose the reuse boundary deliberately.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
name: Selftest
on:
  pull_request:
  workflow_dispatch:
jobs:
  actionlint:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - run: actionlint
```

### actionlint in CI, pinact in CI, kubeconform for charts
actionlint in CI, pinact in CI,
kubeconform for charts is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that testing the
automation repository prevents a platform
change from breaking every consumer at
once. You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

In a production organization, this matters
because the workflow is not a private
script on one laptop. It is a shared
contract between developers, reviewers,
security teams, release managers, and
operators. When the contract is vague,
teams debug by superstition; when the
contract is explicit, a failed run usually
tells you exactly which boundary needs
attention.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### End-to-end validation with a canary consumer
End-to-end validation with a canary
consumer is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that
testing the automation repository prevents
a platform change from breaking every
consumer at once. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

The failure mode to prevent is silent
drift. Drift appears when one service has
an older test command, another has a
missing permission, a third has an unsafe
deploy condition, and nobody notices until
an incident. GitHub Actions gives you the
primitives to avoid drift, but you have to
choose the reuse boundary deliberately.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Production mental rehearsal
Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Testing the
shared-actions repo. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Testing the
shared-actions repo. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Testing the
shared-actions repo. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Testing the
shared-actions repo. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Testing the shared-actions repo. The
goal is to make the listener able to pause
the NotebookLM episode, open a workflow
file, and explain not only what will run
but why each guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Testing the
shared-actions repo. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Testing the
shared-actions repo. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Testing the
shared-actions repo. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Testing the
shared-actions repo. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Testing the shared-actions repo. The
goal is to make the listener able to pause
the NotebookLM episode, open a workflow
file, and explain not only what will run
but why each guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Testing the
shared-actions repo. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Testing the
shared-actions repo. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Testing the
shared-actions repo. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Testing the
shared-actions repo. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Testing the shared-actions repo. The
goal is to make the listener able to pause
the NotebookLM episode, open a workflow
file, and explain not only what will run
but why each guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Testing the
shared-actions repo. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 19 -- Best practices summary
In this chapter you will learn how to
reason about Best practices summary as
part of a production GitHub Actions
platform. The objective is not to memorize
syntax. The objective is to build a mental
model that lets you predict how a workflow
behaves when a pull request opens, a
comment asks for a deployment, a container
image is promoted, or a reusable workflow
changes in shared-actions.

### The 10 commandments of production GHA
The 10 commandments of production GHA is
where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that
production GitHub Actions is the result of
many small disciplined choices repeated
consistently. You should hear this section
as a practical explanation of what to
write in YAML, why that YAML exists, and
what breaks when the boundary is missing.

The failure mode to prevent is silent
drift. Drift appears when one service has
an older test command, another has a
missing permission, a third has an unsafe
deploy condition, and nobody notices until
an incident. GitHub Actions gives you the
primitives to avoid drift, but you have to
choose the reuse boundary deliberately.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
permissions: {}
defaults:
  run:
    shell: bash
jobs:
  safe-job:
    runs-on: ubuntu-latest
    timeout-minutes: 20
    permissions:
      contents: read
    steps:
      - run: set -euo pipefail; echo safe
```

### Idempotency, atomicity, timeouts everywhere
Idempotency, atomicity, timeouts
everywhere is where you connect the
chapter idea to a concrete production
behavior. In this chapter, the central
idea is that production GitHub Actions is
the result of many small disciplined
choices repeated consistently. You should
hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

The failure mode to prevent is silent
drift. Drift appears when one service has
an older test command, another has a
missing permission, a third has an unsafe
deploy condition, and nobody notices until
an incident. GitHub Actions gives you the
primitives to avoid drift, but you have to
choose the reuse boundary deliberately.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Least privilege by default, elevate per-job
Least privilege by default, elevate
per-job is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that
production GitHub Actions is the result of
many small disciplined choices repeated
consistently. You should hear this section
as a practical explanation of what to
write in YAML, why that YAML exists, and
what breaks when the boundary is missing.

The failure mode to prevent is silent
drift. Drift appears when one service has
an older test command, another has a
missing permission, a third has an unsafe
deploy condition, and nobody notices until
an incident. GitHub Actions gives you the
primitives to avoid drift, but you have to
choose the reuse boundary deliberately.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Production mental rehearsal
Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Best
practices summary. The goal is to make the
listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Best
practices summary. The goal is to make the
listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Best practices summary.
The goal is to make the listener able to
pause the NotebookLM episode, open a
workflow file, and explain not only what
will run but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Best
practices summary. The goal is to make the
listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Best practices summary. The goal is to
make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Best
practices summary. The goal is to make the
listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Best
practices summary. The goal is to make the
listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Best practices summary.
The goal is to make the listener able to
pause the NotebookLM episode, open a
workflow file, and explain not only what
will run but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Best
practices summary. The goal is to make the
listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Best practices summary. The goal is to
make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Best
practices summary. The goal is to make the
listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Best
practices summary. The goal is to make the
listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Best practices summary.
The goal is to make the listener able to
pause the NotebookLM episode, open a
workflow file, and explain not only what
will run but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Best
practices summary. The goal is to make the
listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Best practices summary. The goal is to
make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Best
practices summary. The goal is to make the
listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 20 -- Troubleshooting playbook
In this chapter you will learn how to
reason about Troubleshooting playbook as
part of a production GitHub Actions
platform. The objective is not to memorize
syntax. The objective is to build a mental
model that lets you predict how a workflow
behaves when a pull request opens, a
comment asks for a deployment, a container
image is promoted, or a reusable workflow
changes in shared-actions.

### Symptom -> cause -> fix table (~30 entries)
Symptom -> cause -> fix table (~30
entries) is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that
troubleshooting is faster when you map
symptoms to the exact boundary where
Actions evaluates events, permissions,
secrets, or runners. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

The practical instruction is to keep
consumer workflows readable. A reviewer in
my-service should be able to see the
intent of the pipeline in a minute: test,
scan, build, deploy, release. The
implementation details should live in a
reusable workflow or a composite action
where they can be reviewed once and
improved for everyone.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
jobs:
  dump-event:
    if: ${{ always() }}
    runs-on: ubuntu-latest
    permissions:
      contents: read
    steps:
      - name: Print compact event data
        run: |
          echo '${{ github.event_name }}'
          echo '${{ github.ref }}'
```

The table below is deliberately
operational. It maps common symptoms to
likely causes and practical fixes so you
can debug by boundary instead of guessing.

| Symptom | Likely cause | Fix |
|---|---|---|
| Workflow was not found | The caller path, repository, or ref is wrong | Use my-org/shared-actions/.github/workflows/name.yml@v1 and verify the tag contains the file |
| Resource not accessible by integration | GITHUB_TOKEN lacks a required scope | Add the narrow job-level permission such as pull-requests: write |
| Secret not provided | The reusable workflow declares a secret the caller did not pass | Use secrets: inherit for trusted calls or enumerate the secret |
| Cache never restores | The key includes unstable data | Key on lockfiles and use restore-keys for partial matches |
| Deploys overlap | Concurrency group is keyed too broadly or not at all | Key by environment and namespace |
| OIDC assume role fails | Trust policy subject or audience does not match | Match repository, ref, environment, and token audience |
| Comment trigger uses wrong SHA | issue_comment payload lacks pull request head fields | Fetch pull request details through the API |
| Fork PR cannot see secrets | GitHub blocks secrets for untrusted fork context | Run secret work only after merge or trusted authorization |
| Helm waits forever | Rollout or readiness probe is unhealthy | Use timeout, atomic rollback, and inspect pod events |
| Third-party action changed behavior | Reference points at a mutable tag | Pin to a full SHA and update intentionally |

### Reading a failed run
Reading a failed run is where you connect
the chapter idea to a concrete production
behavior. In this chapter, the central
idea is that troubleshooting is faster
when you map symptoms to the exact
boundary where Actions evaluates events,
permissions, secrets, or runners. You
should hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

The security instruction is to start from
permissions: {} and add only the scopes
the job actually needs. This habit
prevents a test job from accidentally
receiving package write access or an
untrusted pull request from reaching
secrets. Least privilege is not
decoration; it is how you limit the blast
radius of a compromised step.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### The "why did this trigger" problem
The "why did this trigger" problem is
where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that
troubleshooting is faster when you map
symptoms to the exact boundary where
Actions evaluates events, permissions,
secrets, or runners. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

In a production organization, this matters
because the workflow is not a private
script on one laptop. It is a shared
contract between developers, reviewers,
security teams, release managers, and
operators. When the contract is vague,
teams debug by superstition; when the
contract is explicit, a failed run usually
tells you exactly which boundary needs
attention.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Production mental rehearsal
Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to
Troubleshooting playbook. The goal is to
make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to
Troubleshooting playbook. The goal is to
make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Troubleshooting
playbook. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to
Troubleshooting playbook. The goal is to
make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Troubleshooting playbook. The goal is
to make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to
Troubleshooting playbook. The goal is to
make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to
Troubleshooting playbook. The goal is to
make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Troubleshooting
playbook. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to
Troubleshooting playbook. The goal is to
make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Troubleshooting playbook. The goal is
to make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to
Troubleshooting playbook. The goal is to
make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to
Troubleshooting playbook. The goal is to
make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Troubleshooting
playbook. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to
Troubleshooting playbook. The goal is to
make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Troubleshooting playbook. The goal is
to make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 21 -- Operations runbook
In this chapter you will learn how to
reason about Operations runbook as part of
a production GitHub Actions platform. The
objective is not to memorize syntax. The
objective is to build a mental model that
lets you predict how a workflow behaves
when a pull request opens, a comment asks
for a deployment, a container image is
promoted, or a reusable workflow changes
in shared-actions.

### On-call scenarios: shared-actions outage, runner exhaustion, secret rotation
On-call scenarios: shared-actions outage,
runner exhaustion, secret rotation is
where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that
operations runbooks define what the
platform team does when the golden path
itself is impaired. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

Secrets are intentionally hard to pass
implicitly because accidental secret
exposure is one of the most common CI/CD
risks. Use secrets: inherit only when the
reusable workflow is trusted and
documented. Enumerate secrets when a
workflow has a narrow purpose or when you
want the call site to reveal exactly what
sensitive material is involved.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
on:
  workflow_dispatch:
    inputs:
      breakGlassReason:
        type: string
        required: true
jobs:
  emergency:
    environment: prod
    concurrency: deploy-prod-my-service
    runs-on: ubuntu-latest
    steps:
      - run: echo "approved emergency path"
```

### Break-glass procedures
Break-glass procedures is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that operations runbooks
define what the platform team does when
the golden path itself is impaired. You
should hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

A useful way to reason about the pattern
is to ask what would happen if ten service
repositories had to make the same change
tomorrow morning. If the answer is ten
manual pull requests with copied YAML, the
design is still too local. If the answer
is one change in shared-actions plus
controlled version rollout, the platform
is doing real work.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Production mental rehearsal
Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Operations
runbook. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Operations
runbook. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Operations runbook. The
goal is to make the listener able to pause
the NotebookLM episode, open a workflow
file, and explain not only what will run
but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Operations
runbook. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Operations runbook. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Operations
runbook. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Operations
runbook. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Operations runbook. The
goal is to make the listener able to pause
the NotebookLM episode, open a workflow
file, and explain not only what will run
but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Operations
runbook. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Operations runbook. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Operations
runbook. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Operations
runbook. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Operations runbook. The
goal is to make the listener able to pause
the NotebookLM episode, open a workflow
file, and explain not only what will run
but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Operations
runbook. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Operations runbook. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Operations
runbook. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Operations
runbook. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Operations runbook. The
goal is to make the listener able to pause
the NotebookLM episode, open a workflow
file, and explain not only what will run
but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Operations
runbook. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Operations runbook. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Operations
runbook. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Operations
runbook. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Operations runbook. The
goal is to make the listener able to pause
the NotebookLM episode, open a workflow
file, and explain not only what will run
but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Operations
runbook. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 22 -- Supply-chain security deep dive
In this chapter you will learn how to
reason about Supply-chain security deep
dive as part of a production GitHub
Actions platform. The objective is not to
memorize syntax. The objective is to build
a mental model that lets you predict how a
workflow behaves when a pull request
opens, a comment asks for a deployment, a
container image is promoted, or a reusable
workflow changes in shared-actions.

### SLSA levels 1-4
SLSA levels 1-4 is where you connect the
chapter idea to a concrete production
behavior. In this chapter, the central
idea is that supply-chain security asks
whether a deployable artifact can be
traced, verified, and rejected when trust
is missing. You should hear this section
as a practical explanation of what to
write in YAML, why that YAML exists, and
what breaks when the boundary is missing.

A useful way to reason about the pattern
is to ask what would happen if ten service
repositories had to make the same change
tomorrow morning. If the answer is ten
manual pull requests with copied YAML, the
design is still too local. If the answer
is one change in shared-actions plus
controlled version rollout, the platform
is doing real work.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
jobs:
  attest:
    runs-on: ubuntu-latest
    permissions:
      contents: read
      id-token: write
      attestations: write
    steps:
      - uses: actions/attest-build-provenance@v1
        with:
          subject-name: <registry>/my-service
          subject-digest: sha256:example
```

### Sigstore / Fulcio / Rekor
Sigstore / Fulcio / Rekor is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that supply-chain security
asks whether a deployable artifact can be
traced, verified, and rejected when trust
is missing. You should hear this section
as a practical explanation of what to
write in YAML, why that YAML exists, and
what breaks when the boundary is missing.

The operations instruction is to design
every important job with a timeout, a
concurrency group when shared state is
touched, and a clear run name. Timeouts
stop stuck runs from consuming minutes
forever. Concurrency groups prevent races.
Run names make the Actions list readable
during an incident.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Attestations vs signatures vs SBOMs
Attestations vs signatures vs SBOMs is
where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that
supply-chain security asks whether a
deployable artifact can be traced,
verified, and rejected when trust is
missing. You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

The practical instruction is to keep
consumer workflows readable. A reviewer in
my-service should be able to see the
intent of the pipeline in a minute: test,
scan, build, deploy, release. The
implementation details should live in a
reusable workflow or a composite action
where they can be reviewed once and
improved for everyone.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Verify-at-deploy gate
Verify-at-deploy gate is where you connect
the chapter idea to a concrete production
behavior. In this chapter, the central
idea is that supply-chain security asks
whether a deployable artifact can be
traced, verified, and rejected when trust
is missing. You should hear this section
as a practical explanation of what to
write in YAML, why that YAML exists, and
what breaks when the boundary is missing.

A GitHub Environment is a deployment
governance object, not just a string
variable. When a job declares environment:
prod, GitHub can apply required reviewers,
wait timers, environment secrets, and
deployment history. That makes the
environment line one of the most important
safety controls in a deployment workflow.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Minimum bar for org-wide shared builders
Minimum bar for org-wide shared builders
is where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that
supply-chain security asks whether a
deployable artifact can be traced,
verified, and rejected when trust is
missing. You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

The failure mode to prevent is silent
drift. Drift appears when one service has
an older test command, another has a
missing permission, a third has an unsafe
deploy condition, and nobody notices until
an incident. GitHub Actions gives you the
primitives to avoid drift, but you have to
choose the reuse boundary deliberately.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Production mental rehearsal
Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to
Supply-chain security deep dive. The goal
is to make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to
Supply-chain security deep dive. The goal
is to make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 23 -- Progressive delivery and rollback
In this chapter you will learn how to
reason about Progressive delivery and
rollback as part of a production GitHub
Actions platform. The objective is not to
memorize syntax. The objective is to build
a mental model that lets you predict how a
workflow behaves when a pull request
opens, a comment asks for a deployment, a
container image is promoted, or a reusable
workflow changes in shared-actions.

### Rolling / blue-green / canary -- decision matrix
Rolling / blue-green / canary -- decision
matrix is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that
progressive delivery reduces blast radius
by measuring health before more users
receive a change. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

The operations instruction is to design
every important job with a timeout, a
concurrency group when shared state is
touched, and a clear run name. Timeouts
stop stuck runs from consuming minutes
forever. Concurrency groups prevent races.
Run names make the Actions list readable
during an incident.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
jobs:
  canary:
    uses: my-org/shared-actions/.github/workflows/deploy-k8s.yml@v1
    with:
      environment: prod
      strategy: canary
      canaryPercent: 10
      canaryBakeSeconds: 600
      namespace: my-service-prod
```

### Health gates and SLO probes
Health gates and SLO probes is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that progressive delivery
reduces blast radius by measuring health
before more users receive a change. You
should hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

The failure mode to prevent is silent
drift. Drift appears when one service has
an older test command, another has a
missing permission, a third has an unsafe
deploy condition, and nobody notices until
an incident. GitHub Actions gives you the
primitives to avoid drift, but you have to
choose the reuse boundary deliberately.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Argo Rollouts / Flagger -- when a controller beats scripts
Argo Rollouts / Flagger -- when a
controller beats scripts is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that progressive delivery
reduces blast radius by measuring health
before more users receive a change. You
should hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

The practical instruction is to keep
consumer workflows readable. A reviewer in
my-service should be able to see the
intent of the pipeline in a minute: test,
scan, build, deploy, release. The
implementation details should live in a
reusable workflow or a composite action
where they can be reviewed once and
improved for everyone.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Production mental rehearsal
Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Progressive
delivery and rollback. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Progressive
delivery and rollback. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Progressive delivery and
rollback. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Progressive
delivery and rollback. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Progressive delivery and rollback. The
goal is to make the listener able to pause
the NotebookLM episode, open a workflow
file, and explain not only what will run
but why each guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Progressive
delivery and rollback. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Progressive
delivery and rollback. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Progressive delivery and
rollback. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Progressive
delivery and rollback. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Progressive delivery and rollback. The
goal is to make the listener able to pause
the NotebookLM episode, open a workflow
file, and explain not only what will run
but why each guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Progressive
delivery and rollback. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Progressive
delivery and rollback. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Progressive delivery and
rollback. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Progressive
delivery and rollback. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Progressive delivery and rollback. The
goal is to make the listener able to pause
the NotebookLM episode, open a workflow
file, and explain not only what will run
but why each guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Progressive
delivery and rollback. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 24 -- Monorepo and scale patterns
In this chapter you will learn how to
reason about Monorepo and scale patterns
as part of a production GitHub Actions
platform. The objective is not to memorize
syntax. The objective is to build a mental
model that lets you predict how a workflow
behaves when a pull request opens, a
comment asks for a deployment, a container
image is promoted, or a reusable workflow
changes in shared-actions.

### Change routing with `dorny/paths-filter`
Change routing with `dorny/paths-filter`
is where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that large
repositories need routing, sharding, and
concurrency discipline so the CI system
remains useful as the organization grows.
You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

The security instruction is to start from
permissions: {} and add only the scopes
the job actually needs. This habit
prevents a test job from accidentally
receiving package write access or an
untrusted pull request from reaching
secrets. Least privilege is not
decoration; it is how you limit the blast
radius of a compromised step.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
jobs:
  changes:
    runs-on: ubuntu-latest
    outputs:
      service: ${{ steps.filter.outputs.service }}
    steps:
      - uses: dorny/paths-filter@v3
        id: filter
        with:
          filters: |
            service:
              - services/my-service/**
```

### Matrix sharding for large test suites
Matrix sharding for large test suites is
where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that large
repositories need routing, sharding, and
concurrency discipline so the CI system
remains useful as the organization grows.
You should hear this section as a
practical explanation of what to write in
YAML, why that YAML exists, and what
breaks when the boundary is missing.

A useful way to reason about the pattern
is to ask what would happen if ten service
repositories had to make the same change
tomorrow morning. If the answer is ten
manual pull requests with copied YAML, the
design is still too local. If the answer
is one change in shared-actions plus
controlled version rollout, the platform
is doing real work.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### workflow_run chaining
workflow_run chaining is where you connect
the chapter idea to a concrete production
behavior. In this chapter, the central
idea is that large repositories need
routing, sharding, and concurrency
discipline so the CI system remains useful
as the organization grows. You should hear
this section as a practical explanation of
what to write in YAML, why that YAML
exists, and what breaks when the boundary
is missing.

The practical instruction is to keep
consumer workflows readable. A reviewer in
my-service should be able to see the
intent of the pipeline in a minute: test,
scan, build, deploy, release. The
implementation details should live in a
reusable workflow or a composite action
where they can be reviewed once and
improved for everyone.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Concurrency groups at scale
Concurrency groups at scale is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that large repositories
need routing, sharding, and concurrency
discipline so the CI system remains useful
as the organization grows. You should hear
this section as a practical explanation of
what to write in YAML, why that YAML
exists, and what breaks when the boundary
is missing.

Concurrency is the guardrail that prevents
two runs from manipulating the same shared
target at the same time. A deploy job
should usually key concurrency by
environment and namespace, not only by
commit. That choice prevents two different
commits from racing into the same cluster
and leaving operators unsure which version
is live.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Production mental rehearsal
Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Monorepo
and scale patterns. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Monorepo
and scale patterns. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Monorepo and scale
patterns. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Monorepo
and scale patterns. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Monorepo and scale patterns. The goal
is to make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Monorepo
and scale patterns. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Monorepo
and scale patterns. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Monorepo and scale
patterns. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 25 -- Organization platform operations
In this chapter you will learn how to
reason about Organization platform
operations as part of a production GitHub
Actions platform. The objective is not to
memorize syntax. The objective is to build
a mental model that lets you predict how a
workflow behaves when a pull request
opens, a comment asks for a deployment, a
container image is promoted, or a reusable
workflow changes in shared-actions.

### ARC fleet topology and sizing
ARC fleet topology and sizing is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that organization platform
operations treat CI/CD as a shared service
with fleet capacity, standards, cost
controls, and adoption metrics. You should
hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

The runner is the machine that executes a
job. GitHub-hosted runners are disposable
and simple, while self-hosted runners can
reach private networks or provide special
hardware. Self-hosted runners also create
cleanup responsibilities, because files
and credentials can persist if you do not
remove them after a job.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
on:
  schedule:
    - cron: '17 * * * *'
jobs:
  fleet-health:
    runs-on: ubuntu-latest
    steps:
      - run: echo "collect runner queue and minute budget signals"
```

### DORA metric extraction
DORA metric extraction is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that organization platform
operations treat CI/CD as a shared service
with fleet capacity, standards, cost
controls, and adoption metrics. You should
hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

The operations instruction is to design
every important job with a timeout, a
concurrency group when shared state is
touched, and a clear run name. Timeouts
stop stuck runs from consuming minutes
forever. Concurrency groups prevent races.
Run names make the Actions list readable
during an incident.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Cost controls, minute budgets, quota alerts
Cost controls, minute budgets, quota
alerts is where you connect the chapter
idea to a concrete production behavior. In
this chapter, the central idea is that
organization platform operations treat
CI/CD as a shared service with fleet
capacity, standards, cost controls, and
adoption metrics. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

The failure mode to prevent is silent
drift. Drift appears when one service has
an older test command, another has a
missing permission, a third has an unsafe
deploy condition, and nobody notices until
an incident. GitHub Actions gives you the
primitives to avoid drift, but you have to
choose the reuse boundary deliberately.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Renovate/Dependabot at org scale
Renovate/Dependabot at org scale is where
you connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that organization platform
operations treat CI/CD as a shared service
with fleet capacity, standards, cost
controls, and adoption metrics. You should
hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

The practical instruction is to keep
consumer workflows readable. A reviewer in
my-service should be able to see the
intent of the pipeline in a minute: test,
scan, build, deploy, release. The
implementation details should live in a
reusable workflow or a composite action
where they can be reviewed once and
improved for everyone.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Golden-path enforcement (required workflows, CODEOWNERS)
Golden-path enforcement (required
workflows, CODEOWNERS) is where you
connect the chapter idea to a concrete
production behavior. In this chapter, the
central idea is that organization platform
operations treat CI/CD as a shared service
with fleet capacity, standards, cost
controls, and adoption metrics. You should
hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

The practical instruction is to keep
consumer workflows readable. A reviewer in
my-service should be able to see the
intent of the pipeline in a minute: test,
scan, build, deploy, release. The
implementation details should live in a
reusable workflow or a composite action
where they can be reviewed once and
improved for everyone.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 26 -- Reference: expressions, contexts, permissions, triggers
In this chapter you will learn how to
reason about Reference: expressions,
contexts, permissions, triggers as part of
a production GitHub Actions platform. The
objective is not to memorize syntax. The
objective is to build a mental model that
lets you predict how a workflow behaves
when a pull request opens, a comment asks
for a deployment, a container image is
promoted, or a reusable workflow changes
in shared-actions.

### Every `${{ github.* }}` context field you will actually use
Every `${{ github.* }}` context field you
will actually use is where you connect the
chapter idea to a concrete production
behavior. In this chapter, the central
idea is that reference knowledge becomes
valuable when you know which context,
permission, trigger, or term applies to a
real workflow. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

A useful way to reason about the pattern
is to ask what would happen if ten service
repositories had to make the same change
tomorrow morning. If the answer is ten
manual pull requests with copied YAML, the
design is still too local. If the answer
is one change in shared-actions plus
controlled version rollout, the platform
is doing real work.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
permissions:
  contents: read
  pull-requests: write
  id-token: write
on:
  pull_request:
  workflow_dispatch:
  workflow_call:
    inputs:
      environment:
        type: string
        required: true
```

### Every `permissions:` scope with when-you-need-it
Every `permissions:` scope with
when-you-need-it is where you connect the
chapter idea to a concrete production
behavior. In this chapter, the central
idea is that reference knowledge becomes
valuable when you know which context,
permission, trigger, or term applies to a
real workflow. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

Permissions are evaluated at workflow and
job boundaries, not inside a shell
command. A called reusable workflow can
request the scopes its jobs need, but the
caller must not assume those scopes
magically appear from nowhere. When in
doubt, make permissions explicit at the
job that calls the reusable workflow and
in the reusable workflow jobs that perform
privileged work.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Every trigger event with common recipes
Every trigger event with common recipes is
where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that
reference knowledge becomes valuable when
you know which context, permission,
trigger, or term applies to a real
workflow. You should hear this section as
a practical explanation of what to write
in YAML, why that YAML exists, and what
breaks when the boundary is missing.

The operations instruction is to design
every important job with a timeout, a
concurrency group when shared state is
touched, and a clear run name. Timeouts
stop stuck runs from consuming minutes
forever. Concurrency groups prevent races.
Run names make the Actions list readable
during an incident.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Glossary of terms
Glossary of terms is where you connect the
chapter idea to a concrete production
behavior. In this chapter, the central
idea is that reference knowledge becomes
valuable when you know which context,
permission, trigger, or term applies to a
real workflow. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

A useful way to reason about the pattern
is to ask what would happen if ten service
repositories had to make the same change
tomorrow morning. If the answer is ten
manual pull requests with copied YAML, the
design is still too local. If the answer
is one change in shared-actions plus
controlled version rollout, the platform
is doing real work.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Production mental rehearsal
Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Reference:
expressions, contexts, permissions,
triggers. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Reference:
expressions, contexts, permissions,
triggers. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Reference: expressions,
contexts, permissions, triggers. The goal
is to make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Reference:
expressions, contexts, permissions,
triggers. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Reference: expressions, contexts,
permissions, triggers. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Reference:
expressions, contexts, permissions,
triggers. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Reference:
expressions, contexts, permissions,
triggers. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Reference: expressions,
contexts, permissions, triggers. The goal
is to make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 27 -- A day in the life of a change
In this chapter you will learn how to
reason about A day in the life of a change
as part of a production GitHub Actions
platform. The objective is not to memorize
syntax. The objective is to build a mental
model that lets you predict how a workflow
behaves when a pull request opens, a
comment asks for a deployment, a container
image is promoted, or a reusable workflow
changes in shared-actions.

### Narrative walkthrough: a developer opens a PR, comments `deploy dev01`, merges, tags a release, watches it roll to prod, catches a regression, rolls back. Every step mapped back to the concepts learned.
Narrative walkthrough: a developer opens a
PR, comments `deploy dev01`, merges, tags
a release, watches it roll to prod,
catches a regression, rolls back. Every
step mapped back to the concepts learned.
is where you connect the chapter idea to a
concrete production behavior. In this
chapter, the central idea is that a
realistic change shows how all of the
earlier concepts combine during one
developer journey. You should hear this
section as a practical explanation of what
to write in YAML, why that YAML exists,
and what breaks when the boundary is
missing.

A GitHub Environment is a deployment
governance object, not just a string
variable. When a job declares environment:
prod, GitHub can apply required reviewers,
wait timers, environment secrets, and
deployment history. That makes the
environment line one of the most important
safety controls in a deployment workflow.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
jobs:
  story:
    uses: my-org/shared-actions/.github/workflows/build-docker.yml@v1
    with:
      sha: ${{ github.event.pull_request.head.sha || github.sha }}
      imageName: my-service
      buildCommand: mvn -B package
    secrets: inherit
```

### Production mental rehearsal
Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to A day in
the life of a change. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to A day in
the life of a change. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to A day in the life of a
change. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to A day in
the life of a change. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to A day in the life of a change. The goal
is to make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to A day in
the life of a change. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to A day in
the life of a change. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to A day in the life of a
change. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to A day in
the life of a change. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to A day in the life of a change. The goal
is to make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to A day in
the life of a change. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to A day in
the life of a change. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to A day in the life of a
change. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to A day in
the life of a change. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to A day in the life of a change. The goal
is to make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to A day in
the life of a change. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to A day in
the life of a change. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to A day in the life of a
change. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to A day in
the life of a change. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to A day in the life of a change. The goal
is to make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to A day in
the life of a change. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to A day in
the life of a change. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to A day in the life of a
change. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to A day in
the life of a change. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to A day in the life of a change. The goal
is to make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to A day in
the life of a change. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to A day in
the life of a change. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to A day in the life of a
change. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to A day in
the life of a change. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to A day in the life of a change. The goal
is to make the listener able to pause the
NotebookLM episode, open a workflow file,
and explain not only what will run but why
each guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to A day in
the life of a change. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to A day in
the life of a change. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to A day in the life of a
change. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to A day in
the life of a change. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Chapter 28 -- Where to go next
In this chapter you will learn how to
reason about Where to go next as part of a
production GitHub Actions platform. The
objective is not to memorize syntax. The
objective is to build a mental model that
lets you predict how a workflow behaves
when a pull request opens, a comment asks
for a deployment, a container image is
promoted, or a reusable workflow changes
in shared-actions.

### Advanced topics not covered (matrix generation from external data, custom GitHub Apps, GHAS integration, private action registries)
Advanced topics not covered (matrix
generation from external data, custom
GitHub Apps, GHAS integration, private
action registries) is where you connect
the chapter idea to a concrete production
behavior. In this chapter, the central
idea is that advanced topics are safer to
learn after the baseline mental model is
stable and production-grade. You should
hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

The practical instruction is to keep
consumer workflows readable. A reviewer in
my-service should be able to see the
intent of the pipeline in a minute: test,
scan, build, deploy, release. The
implementation details should live in a
reusable workflow or a composite action
where they can be reviewed once and
improved for everyone.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

A compact YAML example makes the boundary
tangible. Read it from top to bottom.
Notice the event, the permissions, the job
boundary, and the place where
service-specific values enter the reusable
contract.

```yaml
jobs:
  future-pattern:
    runs-on: ubuntu-latest
    strategy:
      matrix:
        service: [api, worker, scheduler]
    steps:
      - run: echo "extend the golden path carefully"
```

### Recommended reading, upstream references, community resources
Recommended reading, upstream references,
community resources is where you connect
the chapter idea to a concrete production
behavior. In this chapter, the central
idea is that advanced topics are safer to
learn after the baseline mental model is
stable and production-grade. You should
hear this section as a practical
explanation of what to write in YAML, why
that YAML exists, and what breaks when the
boundary is missing.

The operations instruction is to design
every important job with a timeout, a
concurrency group when shared state is
touched, and a clear run name. Timeouts
stop stuck runs from consuming minutes
forever. Concurrency groups prevent races.
Run names make the Actions list readable
during an incident.

For example, imagine my-service needs this
capability today, and five more services
will need it next month. If you solve it
only in my-service, the organization
inherits five future migrations. If you
solve the stable part in
my-org/shared-actions and leave only
service-specific inputs in my-service,
each new service starts closer to the
golden path.

The reason this is more than tidiness is
failure isolation. A workflow that names
its trigger, runner, permissions, inputs,
and output boundaries can fail loudly at
the correct layer. A workflow that hides
those choices inside a long shell script
often fails late, after it has already
consumed minutes, touched a cluster, or
produced an artifact nobody can trace.

When you implement this section, prefer
names that explain intent rather than
implementation. Use imageName instead of
x, environment instead of env2, and
buildCommand only when the command is
intentionally service-specific. Good names
make the NotebookLM story and the pull
request review tell the same truth.

The central shared-actions repository
pattern gives you a safe default for this
section: put the repeatable policy in
shared-actions, expose typed inputs for
the few decisions consumers must make, and
document the required secrets and
permissions beside the reusable workflow.
Then the consumer repository stays small
enough for every developer to understand.

Finally, test the pattern in the smallest
useful scenario before rolling it out. A
miniature Java fixture, a canary consumer,
or a single dev01 deployment catches
wiring mistakes before the pattern reaches
prod. Production-grade does not mean
complicated; it means every important
assumption has been made visible and
verified.

### Production mental rehearsal
Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Where to go
next. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Where to go
next. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Where to go next. The
goal is to make the listener able to pause
the NotebookLM episode, open a workflow
file, and explain not only what will run
but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Where to go
next. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Where to go next. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Where to go
next. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Where to go
next. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Where to go next. The
goal is to make the listener able to pause
the NotebookLM episode, open a workflow
file, and explain not only what will run
but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Where to go
next. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Where to go next. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Where to go
next. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Where to go
next. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Where to go next. The
goal is to make the listener able to pause
the NotebookLM episode, open a workflow
file, and explain not only what will run
but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Where to go
next. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Where to go next. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Where to go
next. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Where to go
next. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Where to go next. The
goal is to make the listener able to pause
the NotebookLM episode, open a workflow
file, and explain not only what will run
but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Where to go
next. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Finally imagine the platform team
releasing a new version of shared-actions.
Consumers pinned to v1 should receive
compatible improvements, consumers pinned
to a full SHA should remain stable, and
migration notes should explain every
required input or permission change. For
this chapter, connect that rehearsal back
to Where to go next. The goal is to make
the listener able to pause the NotebookLM
episode, open a workflow file, and explain
not only what will run but why each
guardrail exists.

Trace the run from trigger to final
status. Name which event created the run,
which ref was checked out, which
permissions were granted, which runner
executed the job, and which environment or
artifact was changed. For this chapter,
connect that rehearsal back to Where to go
next. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Now imagine the same run fails halfway
through. A production-grade design tells
you whether the failure belongs to
dependency setup, test execution, registry
authentication, environment approval,
cloud federation, Kubernetes rollout, or
release publication. For this chapter,
connect that rehearsal back to Where to go
next. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Next imagine a second service adopting the
same pattern. The consumer should change
only typed inputs, service names, paths,
environment names, and secrets. If the
second service must copy implementation
steps, the shared boundary is not strong
enough yet. For this chapter, connect that
rehearsal back to Where to go next. The
goal is to make the listener able to pause
the NotebookLM episode, open a workflow
file, and explain not only what will run
but why each guardrail exists.

Then imagine an attacker submitting an
untrusted pull request. The safe design
keeps secrets away from that context,
avoids pull_request_target unless the
workflow is carefully constrained, and
never places expression values directly
inside script text. For this chapter,
connect that rehearsal back to Where to go
next. The goal is to make the listener
able to pause the NotebookLM episode, open
a workflow file, and explain not only what
will run but why each guardrail exists.

Remember from this chapter

- The chapter concept is part of the same event to workflow to job to step mental model.
- Put repeatable policy in shared-actions and keep my-service focused on service-specific intent.
- Name the failure mode you are preventing before you add YAML.
- Use explicit permissions, timeouts, and concurrency whenever shared state or production systems are involved.

## Appendix A -- Glossary
### Action
Action means A reusable unit used inside a
step. It can be JavaScript, Docker-based,
or composite. In production conversations,
use the term consistently so people know
whether you are discussing a step-level
action, a job-level reusable workflow, or
the runner that executes the work.

### Artifact
Artifact means A file bundle uploaded from
a workflow run for later download, review,
or handoff. In production conversations,
use the term consistently so people know
whether you are discussing a step-level
action, a job-level reusable workflow, or
the runner that executes the work.

### Cache
Cache means A keyed dependency or build
output store used to speed future runs,
not a release artifact. In production
conversations, use the term consistently
so people know whether you are discussing
a step-level action, a job-level reusable
workflow, or the runner that executes the
work.

### Composite action
Composite action means An action declared
with runs.using: composite that combines
multiple steps inside the caller job. In
production conversations, use the term
consistently so people know whether you
are discussing a step-level action, a
job-level reusable workflow, or the runner
that executes the work.

### Concurrency group
Concurrency group means A key that tells
GitHub which workflow runs or jobs must
not overlap. In production conversations,
use the term consistently so people know
whether you are discussing a step-level
action, a job-level reusable workflow, or
the runner that executes the work.

### Context
Context means A structured object, such as
github, inputs, secrets, needs, matrix, or
runner, available to expressions. In
production conversations, use the term
consistently so people know whether you
are discussing a step-level action, a
job-level reusable workflow, or the runner
that executes the work.

### Environment
Environment means A GitHub deployment
governance object with reviewers, wait
timers, secrets, and history. In
production conversations, use the term
consistently so people know whether you
are discussing a step-level action, a
job-level reusable workflow, or the runner
that executes the work.

### GITHUB_TOKEN
GITHUB_TOKEN means The run-scoped token
GitHub creates for workflow automation,
controlled by permissions. In production
conversations, use the term consistently
so people know whether you are discussing
a step-level action, a job-level reusable
workflow, or the runner that executes the
work.

### Job
Job means A group of steps that runs on
one runner with its own permissions and
timeout. In production conversations, use
the term consistently so people know
whether you are discussing a step-level
action, a job-level reusable workflow, or
the runner that executes the work.

### OIDC
OIDC means OpenID Connect federation that
lets a workflow exchange a GitHub identity
token for cloud credentials. In production
conversations, use the term consistently
so people know whether you are discussing
a step-level action, a job-level reusable
workflow, or the runner that executes the
work.

### Reusable workflow
Reusable workflow means A workflow
declared with on: workflow_call that
another workflow invokes as a job. In
production conversations, use the term
consistently so people know whether you
are discussing a step-level action, a
job-level reusable workflow, or the runner
that executes the work.

### Runner
Runner means The machine that executes a
job, either GitHub-hosted or self-hosted.
In production conversations, use the term
consistently so people know whether you
are discussing a step-level action, a
job-level reusable workflow, or the runner
that executes the work.

### Step
Step means One action invocation or shell
command inside a job. In production
conversations, use the term consistently
so people know whether you are discussing
a step-level action, a job-level reusable
workflow, or the runner that executes the
work.

### Workflow
Workflow means A YAML automation file in
.github/workflows, triggered by events or
called by another workflow. In production
conversations, use the term consistently
so people know whether you are discussing
a step-level action, a job-level reusable
workflow, or the runner that executes the
work.

## Appendix B -- Complete input/output reference for every shared reusable
This appendix summarizes the
shared-actions contracts discovered from
the example repository. Treat it as the
catalog a platform team would publish for
consumers. The exact implementation can
evolve, but each workflow should keep its
inputs, secrets, outputs, jobs, and
required permissions understandable at the
call site.

### build-docker.yml
The reusable workflow build-docker.yml is
called from a consumer job with uses:
my-org/shared-actions/.github/workflows/build-docker.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: sha, imageName, dockerFile, context, buildCommand, push, javaVersion, nodeVersion, registry, mainBuildRunnerAmd64, mainBuildRunnerArm64, additionalTags, signImage, generateSbom, scanImage, trivySeverity
- Secrets: registryUser, registryPassword
- Outputs: none declared
- Jobs: build-amd64, build-arm64, manifest-merge

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/build-docker.yml@v1
    with:
      sha: example
      imageName: example
      dockerFile: example
      context: example
    secrets: inherit
```

### deploy-k8s.yml
The reusable workflow deploy-k8s.yml is
called from a consumer job with uses:
my-org/shared-actions/.github/workflows/deploy-k8s.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: environment, imageName, imageTag, imageDigest, namespace, valuesFile, timeout, awsAccountId, awsRegion, roleName, clusterName, releaseName, chartPath, deploymentName, verifySignature, signatureIdentityRegexp, smokeTestCommand, strategy, canaryPercent, canaryBakeSeconds
- Secrets: none declared
- Outputs: none declared
- Jobs: deploy

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/deploy-k8s.yml@v1
    with:
      environment: example
      imageName: example
      imageTag: example
      imageDigest: example
    secrets: inherit
```

### deploy-region.yml
The reusable workflow deploy-region.yml is
called from a consumer job with uses:
my-org/shared-actions/.github/workflows/deploy-region.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: region, environment, imageName, imageTag, namespace, valuesFile, timeout, awsAccountId, roleName, clusterName, releaseName, chartPath
- Secrets: none declared
- Outputs: none declared
- Jobs: deploy

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/deploy-region.yml@v1
    with:
      region: example
      environment: example
      imageName: example
      imageTag: example
    secrets: inherit
```

### dispatch-deploy-dev.yml
The reusable workflow
dispatch-deploy-dev.yml is called from a
consumer job with uses:
my-org/shared-actions/.github/workflows/dispatch-deploy-dev.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: repo, branch, devstack, timeout
- Secrets: none declared
- Outputs: none declared
- Jobs: deploy

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/dispatch-deploy-dev.yml@v1
    with:
      repo: example
      branch: example
      devstack: example
      timeout: example
    secrets: inherit
```

### dispatch-deploy-prod.yml
The reusable workflow
dispatch-deploy-prod.yml is called from a
consumer job with uses:
my-org/shared-actions/.github/workflows/dispatch-deploy-prod.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: service, version
- Secrets: none declared
- Outputs: none declared
- Jobs: deploy

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/dispatch-deploy-prod.yml@v1
    with:
      service: example
      version: example
    secrets: inherit
```

### dispatch-deploy-staging.yml
The reusable workflow
dispatch-deploy-staging.yml is called from
a consumer job with uses:
my-org/shared-actions/.github/workflows/dispatch-deploy-staging.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: service, version, namespace
- Secrets: none declared
- Outputs: none declared
- Jobs: deploy

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/dispatch-deploy-staging.yml@v1
    with:
      service: example
      version: example
      namespace: example
    secrets: inherit
```

### dispatch-restart-dev.yml
The reusable workflow
dispatch-restart-dev.yml is called from a
consumer job with uses:
my-org/shared-actions/.github/workflows/dispatch-restart-dev.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: service, namespace
- Secrets: none declared
- Outputs: none declared
- Jobs: restart

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/dispatch-restart-dev.yml@v1
    with:
      service: example
      namespace: example
    secrets: inherit
```

### dispatch-restart-prod.yml
The reusable workflow
dispatch-restart-prod.yml is called from a
consumer job with uses:
my-org/shared-actions/.github/workflows/dispatch-restart-prod.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: service, namespace
- Secrets: none declared
- Outputs: none declared
- Jobs: restart

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/dispatch-restart-prod.yml@v1
    with:
      service: example
      namespace: example
    secrets: inherit
```

### dispatch-restart-staging.yml
The reusable workflow
dispatch-restart-staging.yml is called
from a consumer job with uses:
my-org/shared-actions/.github/workflows/dispatch-restart-staging.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: service, namespace
- Secrets: none declared
- Outputs: none declared
- Jobs: restart

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/dispatch-restart-staging.yml@v1
    with:
      service: example
      namespace: example
    secrets: inherit
```

### docker-comment-triggers.yml
The reusable workflow
docker-comment-triggers.yml is called from
a consumer job with uses:
my-org/shared-actions/.github/workflows/docker-comment-triggers.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: imageName, dockerFile, context, buildCommand, javaVersion, environment, devstack-enabled, registry, timeout, callerGuarded, awsAccountId, awsRegion, roleName, clusterName
- Secrets: registryUser, registryPassword
- Outputs: none declared
- Jobs: authorize, detect, initial-comment, build, deploy

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/docker-comment-triggers.yml@v1
    with:
      imageName: example
      dockerFile: example
      context: example
      buildCommand: example
    secrets: inherit
```

### helm-validate.yml
The reusable workflow helm-validate.yml is
called from a consumer job with uses:
my-org/shared-actions/.github/workflows/helm-validate.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: none declared
- Secrets: none declared
- Outputs: none declared
- Jobs: helm-validate

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/helm-validate.yml@v1
    with:
      example: value
    secrets: inherit
```

### image-mirror.yml
The reusable workflow image-mirror.yml is
called from a consumer job with uses:
my-org/shared-actions/.github/workflows/image-mirror.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: sourceImage, targetImages, sourceRegistry, targetRegistry
- Secrets: sourceRegistryUser, sourceRegistryPassword, targetRegistryUser, targetRegistryPassword
- Outputs: none declared
- Jobs: mirror

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/image-mirror.yml@v1
    with:
      sourceImage: example
      targetImages: example
      sourceRegistry: example
      targetRegistry: example
    secrets: inherit
```

### mvn-comment-triggers.yml
The reusable workflow
mvn-comment-triggers.yml is called from a
consumer job with uses:
my-org/shared-actions/.github/workflows/mvn-comment-triggers.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: javaVersion
- Secrets: ghToken
- Outputs: none declared
- Jobs: authorize, detect, release

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/mvn-comment-triggers.yml@v1
    with:
      javaVersion: example
    secrets: inherit
```

### mvn-release.yml
The reusable workflow mvn-release.yml is
called from a consumer job with uses:
my-org/shared-actions/.github/workflows/mvn-release.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: releaseVersion, developmentVersion, javaVersion
- Secrets: ghToken
- Outputs: none declared
- Jobs: release

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/mvn-release.yml@v1
    with:
      releaseVersion: example
      developmentVersion: example
      javaVersion: example
    secrets: inherit
```

### promote-image.yml
The reusable workflow promote-image.yml is
called from a consumer job with uses:
my-org/shared-actions/.github/workflows/promote-image.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: sourceRegistry, sourceImage, sourceDigest, targetRegistry, targetImage, targetTag, verifySignature, signatureIdentityRegexp, signTarget
- Secrets: sourceRegistryUser, sourceRegistryPassword, targetRegistryUser, targetRegistryPassword
- Outputs: none declared
- Jobs: promote

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/promote-image.yml@v1
    with:
      sourceRegistry: example
      sourceImage: example
      sourceDigest: example
      targetRegistry: example
    secrets: inherit
```

### pulumi-apply.yml
The reusable workflow pulumi-apply.yml is
called from a consumer job with uses:
my-org/shared-actions/.github/workflows/pulumi-apply.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: stackName, environment, workDir, pulumiVersion, nodeVersion, awsAccountId, awsRegion, roleName
- Secrets: PULUMI_ACCESS_TOKEN
- Outputs: none declared
- Jobs: apply

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/pulumi-apply.yml@v1
    with:
      stackName: example
      environment: example
      workDir: example
      pulumiVersion: example
    secrets: inherit
```

### pulumi-cancel.yml
The reusable workflow pulumi-cancel.yml is
called from a consumer job with uses:
my-org/shared-actions/.github/workflows/pulumi-cancel.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: stackName, workDir, awsAccountId, awsRegion, roleName
- Secrets: PULUMI_ACCESS_TOKEN
- Outputs: none declared
- Jobs: cancel

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/pulumi-cancel.yml@v1
    with:
      stackName: example
      workDir: example
      awsAccountId: example
      awsRegion: example
    secrets: inherit
```

### pulumi-init-stacks.yml
The reusable workflow
pulumi-init-stacks.yml is called from a
consumer job with uses:
my-org/shared-actions/.github/workflows/pulumi-init-stacks.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: stackNames, workDir, awsAccountId, awsRegion, roleName
- Secrets: PULUMI_ACCESS_TOKEN
- Outputs: none declared
- Jobs: init-stacks

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/pulumi-init-stacks.yml@v1
    with:
      stackNames: example
      workDir: example
      awsAccountId: example
      awsRegion: example
    secrets: inherit
```

### pulumi-plan.yml
The reusable workflow pulumi-plan.yml is
called from a consumer job with uses:
my-org/shared-actions/.github/workflows/pulumi-plan.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: stackName, workDir, pulumiVersion, nodeVersion, awsAccountId, awsRegion, roleName
- Secrets: PULUMI_ACCESS_TOKEN
- Outputs: none declared
- Jobs: preview

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/pulumi-plan.yml@v1
    with:
      stackName: example
      workDir: example
      pulumiVersion: example
      nodeVersion: example
    secrets: inherit
```

### pulumi-refresh.yml
The reusable workflow pulumi-refresh.yml
is called from a consumer job with uses:
my-org/shared-actions/.github/workflows/pulumi-refresh.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: stackName, workDir, awsAccountId, awsRegion, roleName
- Secrets: PULUMI_ACCESS_TOKEN
- Outputs: none declared
- Jobs: refresh

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/pulumi-refresh.yml@v1
    with:
      stackName: example
      workDir: example
      awsAccountId: example
      awsRegion: example
    secrets: inherit
```

### restart-k8s.yml
The reusable workflow restart-k8s.yml is
called from a consumer job with uses:
my-org/shared-actions/.github/workflows/restart-k8s.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: environment, namespace, deploymentName, awsAccountId, awsRegion, roleName, clusterName
- Secrets: none declared
- Outputs: none declared
- Jobs: restart

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/restart-k8s.yml@v1
    with:
      environment: example
      namespace: example
      deploymentName: example
      awsAccountId: example
    secrets: inherit
```

### security-scan.yml
The reusable workflow security-scan.yml is
called from a consumer job with uses:
my-org/shared-actions/.github/workflows/security-scan.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: imageRef, failOnFindings
- Secrets: none declared
- Outputs: none declared
- Jobs: scan

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/security-scan.yml@v1
    with:
      imageRef: example
      failOnFindings: example
    secrets: inherit
```

### selftest.yml
The reusable workflow selftest.yml is
called from a consumer job with uses:
my-org/shared-actions/.github/workflows/selftest.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: none declared
- Secrets: none declared
- Outputs: none declared
- Jobs: actionlint, maven-smoke

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/selftest.yml@v1
    with:
      example: value
    secrets: inherit
```

### sonarqube-java-mvn.yml
The reusable workflow
sonarqube-java-mvn.yml is called from a
consumer job with uses:
my-org/shared-actions/.github/workflows/sonarqube-java-mvn.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: javaVersion, artifactName, workDir, sonarHostUrl
- Secrets: SONAR_TOKEN, ghToken
- Outputs: none declared
- Jobs: sonar

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/sonarqube-java-mvn.yml@v1
    with:
      javaVersion: example
      artifactName: example
      workDir: example
      sonarHostUrl: example
    secrets: inherit
```

### sonarqube-node.yml
The reusable workflow sonarqube-node.yml
is called from a consumer job with uses:
my-org/shared-actions/.github/workflows/sonarqube-node.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: nodeVersion, artifactName, workDir, sonarHostUrl, projectKey
- Secrets: SONAR_TOKEN
- Outputs: none declared
- Jobs: scan

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/sonarqube-node.yml@v1
    with:
      nodeVersion: example
      artifactName: example
      workDir: example
      sonarHostUrl: example
    secrets: inherit
```

### test-java-mvn.yml
The reusable workflow test-java-mvn.yml is
called from a consumer job with uses:
my-org/shared-actions/.github/workflows/test-java-mvn.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: javaVersion, testCommand, useCompose, composeCommand, workDir, runner, outputFolder, artifactName
- Secrets: ghToken
- Outputs: none declared
- Jobs: test

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/test-java-mvn.yml@v1
    with:
      javaVersion: example
      testCommand: example
      useCompose: example
      composeCommand: example
    secrets: inherit
```

### test-matrix-shard.yml
The reusable workflow
test-matrix-shard.yml is called from a
consumer job with uses:
my-org/shared-actions/.github/workflows/test-matrix-shard.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: javaVersion, shardCount, testCommand, shardArgProperty
- Secrets: none declared
- Outputs: none declared
- Jobs: plan, test, merge-junit

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/test-matrix-shard.yml@v1
    with:
      javaVersion: example
      shardCount: example
      testCommand: example
      shardArgProperty: example
    secrets: inherit
```

### test-node.yml
The reusable workflow test-node.yml is
called from a consumer job with uses:
my-org/shared-actions/.github/workflows/test-node.yml@v1.
Its visible contract is the set of typed
inputs, secrets, outputs, and jobs below.
If a consumer needs behavior outside this
contract, prefer adding a documented input
over forking the workflow locally.

- Inputs: nodeVersion, testCommand, installCommand, workDir, runner, artifactName, useCompose, composeCommand
- Secrets: NPM_TOKEN
- Outputs: none declared
- Jobs: test

```yaml
jobs:
  call:
    uses: my-org/shared-actions/.github/workflows/test-node.yml@v1
    with:
      nodeVersion: example
      testCommand: example
      installCommand: example
      workDir: example
    secrets: inherit
```

### Composite action catalog
#### action-authorize-comment
action-authorize-comment is a composite
action named Authorize PR-comment trigger.
It is useful inside a reusable workflow
when the shared repository needs
repeatable step-level behavior without
creating another job boundary.
- Inputs: githubToken, allowedAssociations, requireWritePermission
- Outputs: allowed

#### action-aws-auth
action-aws-auth is a composite action
named Authenticate to AWS. It is useful
inside a reusable workflow when the shared
repository needs repeatable step-level
behavior without creating another job
boundary.
- Inputs: awsAccountId, awsRegion, roleName, roleSessionName
- Outputs: account-id, region, role

#### action-build-docker
action-build-docker is a composite action
named Build Docker image. It is useful
inside a reusable workflow when the shared
repository needs repeatable step-level
behavior without creating another job
boundary.
- Inputs: sha, imageName, dockerFile, context, buildCommand, push, architecture, javaVersion, nodeVersion, registry, registryUser, registryPassword, imageBuildArgs, dockerSecrets
- Outputs: image

#### action-install-pulumi
action-install-pulumi is a composite
action named Install Pulumi. It is useful
inside a reusable workflow when the shared
repository needs repeatable step-level
behavior without creating another job
boundary.
- Inputs: pulumiVersion, nodeVersion
- Outputs: none declared

#### action-post-cleanup
action-post-cleanup is a composite action
named Post job credential cleanup. It is
useful inside a reusable workflow when the
shared repository needs repeatable
step-level behavior without creating
another job boundary.
- Inputs: none declared
- Outputs: none declared

#### action-restore-caches
action-restore-caches is a composite
action named Restore dependency caches. It
is useful inside a reusable workflow when
the shared repository needs repeatable
step-level behavior without creating
another job boundary.
- Inputs: cache_key_input, extraPaths, cacheKeyPrefix
- Outputs: cache-hit

#### action-restore-retry
action-restore-retry is a composite action
named Restore cache with retry. It is
useful inside a reusable workflow when the
shared repository needs repeatable
step-level behavior without creating
another job boundary.
- Inputs: path, key, restore-keys, max-attempts, sleep-seconds
- Outputs: cache-hit

#### action-save-caches
action-save-caches is a composite action
named Save dependency caches. It is useful
inside a reusable workflow when the shared
repository needs repeatable step-level
behavior without creating another job
boundary.
- Inputs: cache_key_input, outputFolder, extraPaths, cacheKeyPrefix
- Outputs: none declared

#### action-setup-java
action-setup-java is a composite action
named Setup Java and Maven. It is useful
inside a reusable workflow when the shared
repository needs repeatable step-level
behavior without creating another job
boundary.
- Inputs: javaVersion, maven-version, ghToken, distribution
- Outputs: none declared

#### action-setup-node
action-setup-node is a composite action
named Setup Node. It is useful inside a
reusable workflow when the shared
repository needs repeatable step-level
behavior without creating another job
boundary.
- Inputs: nodeVersion, npmToken
- Outputs: none declared

## Appendix C -- Copy-paste starter workflows for common scenarios
### Thin Java pull request CI
Use this starter when you want the
consumer repository to express intent
without copying platform implementation.
Replace placeholder inputs with values for
your service and then let shared-actions
own the common behavior.

```yaml
name: CI
on:
  pull_request:
  merge_group:
permissions: {}
jobs:
  test:
    uses: my-org/shared-actions/.github/workflows/test-java-mvn.yml@v1
    with:
      javaVersion: '21'
      useCompose: true
    secrets: inherit
```

### Build and publish a signed image
Use this starter when you want the
consumer repository to express intent
without copying platform implementation.
Replace placeholder inputs with values for
your service and then let shared-actions
own the common behavior.

```yaml
name: Build image
on:
  push:
    branches: [main]
permissions: {}
jobs:
  image:
    uses: my-org/shared-actions/.github/workflows/build-docker.yml@v1
    with:
      sha: ${{ github.sha }}
      imageName: my-service
      buildCommand: mvn -B package
      signImage: 'true'
    secrets: inherit
```

### Deploy to staging with environment gates
Use this starter when you want the
consumer repository to express intent
without copying platform implementation.
Replace placeholder inputs with values for
your service and then let shared-actions
own the common behavior.

```yaml
name: Deploy staging
on:
  workflow_dispatch:
permissions: {}
jobs:
  deploy:
    uses: my-org/shared-actions/.github/workflows/deploy-k8s.yml@v1
    with:
      environment: staging
      imageName: <registry>/my-service
      imageTag: ${{ github.sha }}
      namespace: my-service-staging
      awsAccountId: <aws-account-id>
      awsRegion: <region>
      roleName: gha-deployer
      clusterName: shared-cluster
```

### Pulumi plan on pull request
Use this starter when you want the
consumer repository to express intent
without copying platform implementation.
Replace placeholder inputs with values for
your service and then let shared-actions
own the common behavior.

```yaml
name: Infrastructure plan
on:
  pull_request:
    paths: [infra/**]
permissions: {}
jobs:
  plan:
    uses: my-org/shared-actions/.github/workflows/pulumi-plan.yml@v1
    with:
      stackName: org/project/staging
    secrets: inherit
```

### PR comment deployment router
Use this starter when you want the
consumer repository to express intent
without copying platform implementation.
Replace placeholder inputs with values for
your service and then let shared-actions
own the common behavior.

```yaml
name: Comment commands
on:
  issue_comment:
    types: [created]
permissions: {}
jobs:
  router:
    if: github.event.issue.pull_request
    uses: my-org/shared-actions/.github/workflows/docker-comment-triggers.yml@v1
    with:
      allowedDeployEnvironments: dev01,staging
    secrets: inherit
```

