# Datadog: End-to-End Production Setup Guide

> A vendor-neutral, project-agnostic reference for designing, deploying, and
> operating a **highly scalable, production-grade** Datadog installation.
> Read it top-to-bottom the first time; use the Table of Contents as a jump
> table thereafter.

---

## Table of Contents

1. [Introduction & Mental Model](#1-introduction--mental-model)
2. [Core Concepts](#2-core-concepts)
3. [Datadog Agent Architecture](#3-datadog-agent-architecture)
4. [Deployment Topologies](#4-deployment-topologies)
5. [Installation & Bootstrapping](#5-installation--bootstrapping)
6. [Configuration Reference](#6-configuration-reference)
7. [Infrastructure Metrics & JMX](#7-infrastructure-metrics--jmx)
8. [Custom Metrics (DogStatsD)](#8-custom-metrics-dogstatsd)
9. [APM & Distributed Tracing (JVM deep dive)](#9-apm--distributed-tracing-jvm-deep-dive)
10. [Continuous Profiler](#10-continuous-profiler)
11. [Logs](#11-logs)
12. [Database Monitoring (DBM)](#12-database-monitoring-dbm)
13. [Network Performance & Universal Service Monitoring](#13-network-performance--universal-service-monitoring)
14. [Live Process / Container](#14-live-process--container)
15. [RUM, Synthetics, Cloud Security (overview)](#15-rum-synthetics-cloud-security-overview)
16. [Kubernetes Deep Dive](#16-kubernetes-deep-dive)
17. [Production-Grade Hardening](#17-production-grade-hardening)
18. [Dashboards, Monitors, SLOs — as Code](#18-dashboards-monitors-slos--as-code)
    - [18A. Dashboards — UI walkthrough & structuring](#18a-dashboards--ui-walkthrough--structuring)
    - [18B. Monitors — UI walkthrough](#18b-monitors--ui-walkthrough)
    - [18C. Notification channels (Slack, Teams, PagerDuty, OpsGenie, Email, Webhooks)](#18c-notification-channels-slack-teams-pagerduty-opsgenie-email-webhooks)
    - [18D. SLO widgets & Service Catalog surfaces](#18d-slo-widgets--service-catalog-surfaces)
19. [CI/CD Integration](#19-cicd-integration)
20. [Observability Workflow & Runbooks](#20-observability-workflow--runbooks)
21. [Multi-Region & Disaster Recovery](#21-multi-region--disaster-recovery)
22. [Troubleshooting](#22-troubleshooting)
23. [Upgrade & Lifecycle](#23-upgrade--lifecycle)
24. [Appendix](#24-appendix)

---

## 1. Introduction & Mental Model

### 1.1 What Datadog is
Datadog is a **hosted observability platform** that ingests telemetry from your
infrastructure and applications and exposes it through dashboards, monitors,
notebooks, APM, and workflow tooling. Two moving parts matter to you as an
operator:

- **The Datadog Agent** — a process (or set of processes) that you run in
  *your* environment. It collects telemetry (metrics, traces, logs, processes,
  network flows, security events) and forwards it to Datadog's intake.
- **The Datadog Backend** — a hosted multi-tenant service (per **site**: US1,
  US3, US5, EU1, AP1) that stores, indexes, and queries that telemetry and
  serves the UI, API, and alerting engine.

```
+----------------+     +-----------------+     +---------------------+
|  Your workload | --> |  Datadog Agent  | --> | Datadog Intake/API  |
|  (app + host)  |     |  (in your VPC)  |     | (per-site region)   |
+----------------+     +-----------------+     +---------------------+
                                                        |
                                                        v
                                              +---------------------+
                                              | Backend (metrics,   |
                                              | traces, logs, APM,  |
                                              | monitors, dashboards|
                                              +---------------------+
                                                        |
                                                        v
                                              +---------------------+
                                              | UI / API / Alerting |
                                              +---------------------+
```

### 1.2 The Datadog data pillars
You will collect, correlate, and alert on multiple **data types**. Every
production installation eventually uses several of them:

| Pillar | What it is | Ingest path |
| --- | --- | --- |
| Infrastructure metrics | Host/container/process/network gauges & rates | Agent core checks |
| Custom metrics | Application-emitted metrics | DogStatsD (UDP/UDS) or API |
| APM / Traces | Distributed request spans | Tracer → trace-agent (port 8126) |
| Continuous Profiler | CPU/heap/lock profiles | Tracer library |
| Logs | Structured/unstructured events | Agent log tailer or direct HTTP |
| Real User Monitoring (RUM) | Browser/mobile telemetry | Browser/Mobile SDK → intake |
| Synthetics | Scripted uptime / API tests | Datadog-managed, or private locations |
| Database Monitoring | Query plans, wait events | Agent DBM integration |
| Network Performance | Flow/TCP/DNS | system-probe (eBPF) |
| Universal Service Monitoring | L7 protocol metrics | system-probe (eBPF) |
| Cloud Security (CSPM/CWS) | Posture + workload runtime | security-agent |
| CI Visibility | Pipeline & test results | `datadog-ci` CLI + tracer |

### 1.3 Unified Service Tagging (USG)
The single most important convention in Datadog. Every telemetry stream —
metric, trace, log, profile, RUM event — should carry the same three tags:

- **`env`** — logical environment (e.g. `prod`, `staging`, `dev`).
- **`service`** — the logical service name (stable, human-readable).
- **`version`** — the deployed artifact version (semver, commit SHA, or build ID).

USG powers the Service Catalog, cross-signal correlation (jump from a metric
to the traces that produced it), version comparison, and canary analysis.
Missing USG is the most common reason "Datadog doesn't feel joined up."
Set it once, at the tracer/agent level, and inherit it everywhere.

### 1.4 What "production-grade" means here
Throughout this document, **production-grade** implies:

- **High availability** — no single-instance component is on the critical path.
- **Predictable cost** — cardinality, retention, and index budgets are
  enforced, not observed.
- **Least privilege** — agent identity, RBAC, and network egress are scoped.
- **Recoverable** — you can lose the backend region briefly and not lose your
  ability to alert on user-facing failures.
- **As code** — agents, dashboards, monitors, SLOs, and pipelines live in Git
  and are reviewed like application code.
- **Observable of itself** — the agent's own health is monitored.

---

## 2. Core Concepts

### 2.1 The tag model
Everything in Datadog is a **tag-indexed time series** or **tag-indexed event**.
Tags are key-value pairs (`key:value`) attached at ingestion time and used for
filtering, grouping, and aggregation.

- **Global tags** — applied by the agent to everything it emits (`env`,
  `region`, `cluster_name`, …).
- **Integration tags** — added by a specific check (`db_instance`, `queue`).
- **Application tags** — added by your code via DogStatsD or tracer APIs.
- **Container/pod tags** — automatically extracted (`kube_deployment`,
  `pod_name`, `image_name`, `container_id`, `kube_namespace`, …).

**Cardinality** = the number of *distinct tag-value combinations* per metric.
It is the primary driver of custom-metric cost. See §17.3.

### 2.2 Metric types
DogStatsD/agent metric types you will emit or receive:

| Type | Semantics | Aggregation |
| --- | --- | --- |
| `COUNT` | Number of events in a flush interval | Sum over interval |
| `RATE` | Pre-computed per-second rate | Sum / interval |
| `GAUGE` | Snapshot value (temperature, queue depth) | Last write wins |
| `HISTOGRAM` | Client-side percentiles + count/avg/max/min | Merged server-side (limited) |
| `DISTRIBUTION` | Server-side percentiles across all sources | Global percentiles (recommended for multi-instance) |
| `SET` | Unique value counts (e.g. unique user IDs) | Cardinality per interval |
| `TIMER` | Alias for histogram in some libs | See histogram |

**Rule of thumb**: for multi-instance services, prefer **distributions** over
histograms — they give true global percentiles (p50/p95/p99) instead of the
"average of percentiles" trap. Distributions cost more; budget accordingly.

### 2.3 Traces, spans, services, resources
- **Trace** — end-to-end journey of a request, identified by a `trace_id`.
- **Span** — one unit of work inside a trace (`span_id`, `parent_id`,
  duration, tags, error state).
- **Service** — the logical component that produced the span (`web-api`,
  `payments-worker`).
- **Resource** — the operation within a service (`GET /orders/:id`,
  `SELECT orders.id`).
- **Operation** — the span's logical name (`http.request`, `db.query`).

The **service map** is built by correlating spans that reference each other
across services. Priority sampling and rate limits determine which traces are
actually retained.

### 2.4 Logs pipeline concepts
- **Log line** — a JSON or unstructured event with metadata.
- **Pipeline** — a chain of **processors** (grok parser, remapper, category,
  geoip, arithmetic) that normalize incoming logs.
- **Index** — a retention bucket with its own filter, TTL (typically
  3/7/15/30 days), and quota.
- **Exclusion filter** — drop a percentage of matched logs from indexing
  (they still count for Live Tail and can still be archived).
- **Archive** — a cheap long-term store in S3/GCS/Azure Blob you own,
  rehydratable back into indexes on demand.

### 2.5 Sites and residency
Your Datadog **site** determines *which* region stores your data:

| Site | Region | Intake host suffix |
| --- | --- | --- |
| US1 | US (default, AWS) | `datadoghq.com` |
| US3 | US (Azure-hosted) | `us3.datadoghq.com` |
| US5 | US (GCP-hosted) | `us5.datadoghq.com` |
| EU1 | Frankfurt | `datadoghq.eu` |
| AP1 | Tokyo | `ap1.datadoghq.com` |
| AP2 | Sydney | `ap2.datadoghq.com` |
| UK1 | London | `uk1.datadoghq.com` |
| US1-FED | US Gov | `ddog-gov.com` |

Choose **before** you install — sites are not interchangeable and cross-site
data movement requires re-ingestion. `DD_SITE` on the agent and each tracer
must match.

---

## 3. Datadog Agent Architecture

The "Datadog Agent" is actually a family of cooperating processes. Knowing
which one does what saves hours during incident response.

### 3.1 Agent components

| Component | Purpose | Default port |
| --- | --- | --- |
| **Core Agent** (`agent`) | Runs checks, aggregates metrics, forwards to intake | — |
| **DogStatsD** (inside core) | Receives custom metrics from apps | 8125/UDP (or UDS socket) |
| **Trace Agent** (`trace-agent`) | Receives spans, applies sampling, forwards | 8126/TCP |
| **Process Agent** (`process-agent`) | Live process/container discovery, container metrics | — |
| **System Probe** (`system-probe`) | eBPF-based NPM/USM/OOM/TCP tracing | UDS |
| **Security Agent** (`security-agent`) | CSPM checks, CWS runtime detection | — |
| **Cluster Agent** (DCA, `datadog-cluster-agent`) | K8s-scoped features: leader election, external metrics API, cluster checks, admission controller | 5005 (HTTP), 5000 (expvar) |
| **Cluster Checks Runner** | Runs cluster-scheduled checks off the node agents | — |
| **Admission Controller** (inside DCA) | Mutating webhook that injects APM libs and USG env vars | 8000 |

### 3.2 Ports & sockets
- `8125/UDP` (or Unix Domain Socket `/var/run/datadog/dsd.socket`) — DogStatsD ingress.
- `8126/TCP` (or UDS `/var/run/datadog/apm.socket`) — Trace ingress (APM).
- `5000/TCP` — Agent expvar (`/vars`, `/debug/pprof`) and GUI.
- `5005/TCP` — Cluster Agent API / cmd endpoint.
- `8443/TCP` — Cluster Agent External Metrics Provider (HPA) endpoint.
- Agent → Datadog backend: **HTTPS/443** for metrics, traces, and logs
  (modern agents; direct TCP log intake on `10516/TCP` is legacy and
  deprecated — do not build firewall rules around it).

Prefer **Unix Domain Sockets (UDS)** for DogStatsD and trace ingress inside
a shared kernel (VM or K8s node). UDS eliminates UDP loss under load,
reduces context-switch cost, and — critically — allows the agent to attach
container/pod tags via **origin detection**.

### 3.3 Internal data flow (core agent)
```
Checks (Python/Go) --.
DogStatsD server -----+--> Aggregator --> Sampler --> Forwarder --> Intake
Log tailer ----------'                                     |
                                                    (disk-backed
                                                     retry buffer)
```
- **Aggregator** rolls up datapoints into `flush_interval` (default 10 s)
  buckets.
- **Sampler** applies host tags, drops disabled metrics, enforces
  histogram/distribution percentile config.
- **Forwarder** batches payloads, gzips, POSTs to intake with retry and
  disk-backed queueing under backpressure.

### 3.4 Autodiscovery (AD)
The mechanism by which the agent finds *what to monitor* without you naming
every workload. AD sources config templates from:

- **File** (`conf.d/*.yaml`) — traditional.
- **Container labels** (`com.datadoghq.ad.*`) — Docker/ECS.
- **Kubernetes pod annotations** (`ad.datadoghq.com/<container>.*`).
- **Key-value stores** (Consul, etcd, ZooKeeper).

Templates use variables: `%%host%%`, `%%port%%`, `%%port_0%%`, `%%pid%%`,
`%%env_XXX%%`, `%%kube_namespace%%`, etc., resolved per-container at schedule
time.

### 3.5 Tagger
A central in-agent service that maintains, per container/pod/host, the
authoritative tag set. It is fed by the container runtime, kubelet, cloud
metadata endpoints, and user config. **Every** emitted datapoint asks the
tagger for tags before it is forwarded — this is why UDS + origin detection
matters for custom metrics.

---

## 4. Deployment Topologies

Pick the topology that matches your runtime. In every case the **agent must
be close** to the workload it observes (same host, node, or task) so it can
attach infrastructure context via the tagger.

### 4.1 Kubernetes

Two supported install paths:

- **Datadog Operator** *(recommended for new installs)* — a Kubernetes
  operator that reconciles a `DatadogAgent` custom resource into DaemonSets,
  Deployments, RBAC, and secrets. Upgrades, feature flags, and multi-cluster
  configuration are declarative.
- **Helm chart** (`datadog/datadog`) — the historical path. More knobs
  exposed directly; more toil per upgrade.

Component layout inside a cluster:

```
+---------------------------- Node ------------------------------+
| DaemonSet: node agent (metrics, logs, DogStatsD, trace-agent,  |
|            process-agent, [system-probe], [security-agent])    |
|            hostPath: /var/run/docker.sock or containerd sock,  |
|                      /proc, /sys/fs/cgroup, kubelet certs      |
+----------------------------------------------------------------+
        ^                                     ^
        | pod annotations (AD)                | HTTPS
        |                                     v
+------ Deployment (>= 2 replicas) ------+   Datadog Backend
| Cluster Agent (DCA)                    |
|  - leader-elected cluster checks       |
|  - external metrics API for HPA        |
|  - admission controller (mutating)     |
|  - orchestrator explorer               |
+----------------------------------------+
        ^
        | cluster-checks (if enabled)
        v
+ Deployment: cluster-checks-runner (optional) +
|  Runs off-node cluster checks so node agents |
|  are freed from heavy endpoint checks        |
+----------------------------------------------+
```

**Fargate / restricted nodes** (EKS on Fargate, GKE Autopilot with
restrictions): you cannot run a DaemonSet. Use the **sidecar pattern** —
a `datadog-agent` container in the same pod as the application. The
sidecar receives DogStatsD on `localhost:8125` and traces on
`localhost:8126`. Pod-level lifecycle rules must ensure the sidecar starts
before and terminates after the app.

### 4.2 AWS ECS
- **EC2 launch type**: run the agent as a **daemon service** on every
  container instance (`awsvpc` or `bridge`). Enable Docker socket mounting
  for container tagging.
- **Fargate launch type**: add a sidecar container per task. Set
  `DD_ECS_TASK_COLLECTION_ENABLED=true` and use awsvpc networking.
- Task tags flow automatically when `DD_ECS_TASK_TAGS=true`.

### 4.3 VMs / bare metal
- Install from official APT/YUM repos or via a system package (deb/rpm/msi).
- Manage config with **Ansible/Chef/Puppet/SaltStack** — Datadog publishes
  first-party modules for each.
- Run `datadog-agent` under systemd; ensure log rotation of
  `/var/log/datadog/*.log`.

### 4.4 Docker (standalone)
- Run the agent as a single privileged container with:
  - `-v /var/run/docker.sock:/var/run/docker.sock:ro`
  - `-v /proc/:/host/proc/:ro`
  - `-v /sys/fs/cgroup/:/host/sys/fs/cgroup:ro`
  - `-e DD_API_KEY`, `-e DD_SITE`, `-e DD_HOSTNAME`
- Set container labels on your app containers for AD and USG.

### 4.5 Serverless
- **AWS Lambda**: use the **Datadog Lambda Extension** layer + the
  language-specific Datadog Lambda Layer. The extension buffers metrics/traces
  during invocation and flushes at freeze time. For logs, either the extension
  streams them or use the **Datadog Forwarder** Lambda subscribed to CloudWatch
  Log Groups.
- **GCP Cloud Run / Cloud Functions**: run the **serverless agent** as a
  sidecar or use the OpenTelemetry SDK with the Datadog OTLP intake.
- **Azure Functions**: use the Datadog extension for the specific runtime;
  export logs via Diagnostic Settings → Event Hub → Datadog.

### 4.6 Windows
- MSI installer; runs `datadogagent`, `datadog-trace-agent`,
  `datadog-process-agent` as Windows services.
- Enable IIS, MSSQL, Active Directory integrations via `conf.d/*.yaml`.
- Use ETW for Windows event log collection.

### 4.7 Choosing between topologies (matrix)

| Constraint | Recommended |
| --- | --- |
| Full K8s cluster access | Operator + DaemonSet + Cluster Agent |
| Restricted nodes (Fargate/Autopilot) | Sidecar per pod + no DaemonSet |
| Mixed VMs + K8s | DaemonSet in K8s, package on VMs, single site |
| ECS EC2 | Daemon service per instance |
| ECS Fargate | Sidecar per task |
| Lambda | Extension + Layer |
| Air-gapped/on-prem only | Datadog is SaaS — use Datadog Private Location Agents where offered (Synthetics), or export via a proxy egress path |

---

## 5. Installation & Bootstrapping

### 5.1 Keys
Datadog uses two credential types:

- **API key** — required by every agent to submit telemetry. Treat as a
  secret. Rotate on employee turnover and on suspected leak.
- **Application (App) key** — required for the **read/write API** (Terraform,
  CI, dashboards, monitors, etc.). Bound to a specific user or service
  account. Scope with **Datadog Role-Based Access Control** and IP allowlists.

**Rotation policy**:
- Automate rotation via your secrets manager (Vault, AWS Secrets Manager,
  GCP Secret Manager). Create a *new* key, roll it out, verify ingestion,
  then revoke the old key.
- Never bake keys into container images.
- For multi-team orgs, use a **child organization** per team/env; each has
  its own key namespace.

### 5.2 Kubernetes — Operator install (recommended)
1. Add the Helm repo, install the Operator into a dedicated namespace
   (`datadog`).
2. Create a Kubernetes Secret with the API key (and app key if the DCA
   needs it for external metrics).
3. Apply a `DatadogAgent` CR that enables the features you need.

Minimal generic `DatadogAgent` CR:
```yaml
apiVersion: datadoghq.com/v2alpha1
kind: DatadogAgent
metadata:
  name: datadog
  namespace: datadog
spec:
  global:
    site: <your-site>              # e.g. datadoghq.com, datadoghq.eu
    clusterName: <your-cluster>
    credentials:
      apiSecret: { secretName: datadog-secret, keyName: api-key }
      appSecret: { secretName: datadog-secret, keyName: app-key }
    tags:
      - "env:<env>"
      - "team:<team>"
  features:
    apm:            { enabled: true, unixDomainSocketConfig: { enabled: true } }
    dogstatsd:      { unixDomainSocketConfig: { enabled: true }, originDetectionEnabled: true }
    logCollection:  { enabled: true, containerCollectAll: true }
    liveProcessCollection: { enabled: true }
    orchestratorExplorer:  { enabled: true }
    npm:            { enabled: false }   # gated on eBPF/kernel
    admissionController:
      enabled: true
      mutateUnlabelled: false            # opt-in per namespace
    externalMetricsServer:
      enabled: true
      useDatadogMetrics: true
  override:
    nodeAgent:
      priorityClassName: system-node-critical
      tolerations:
        - operator: Exists
      containers:
        agent:
          resources:
            requests: { cpu: "200m", memory: "256Mi" }
            limits:   { cpu: "1000m", memory: "1Gi" }
```

### 5.3 Kubernetes — Helm install
Use when the Operator is not an option (older clusters, policy restrictions).
Pin the chart version, keep `values.yaml` in Git, and template through your
existing Helm workflow. All of the same features are exposed as values —
the Operator's CR is just an opinionated wrapper around them.

### 5.4 VM / package install
1. Enable Datadog's APT/YUM repo (signed).
2. `apt-get install datadog-agent datadog-signing-keys`.
3. Populate `/etc/datadog-agent/datadog.yaml` with `api_key`, `site`, `tags`.
4. `systemctl enable --now datadog-agent`.
5. Verify with `datadog-agent status`.

### 5.5 Verifying an install
Run on the agent host / in a node pod:
- `agent status` — overall check status, forwarder queue, autodiscovery.
- `agent check <name>` — run a single check once and print the metrics.
- `agent configcheck` — dump the effective config for every scheduled check.
- `agent flare` — bundle logs and configs into a ticketable archive.
- On the DCA: `datadog-cluster-agent status`, `... metadata`,
  `... clusterchecks`.

You should see **payloads accepted: N**, non-zero **series flushed**, and
zero forwarder retry errors in steady state.

---

## 6. Configuration Reference

### 6.1 Files
| File | Purpose |
| --- | --- |
| `datadog.yaml` | Main agent config (API key, tags, DogStatsD, logs) |
| `system-probe.yaml` | NPM/USM/CWS runtime config |
| `security-agent.yaml` | CSPM/CWS agent config |
| `conf.d/<integration>.d/conf.yaml` | Per-integration config |
| `checks.d/<name>.py` | Custom Python checks |

### 6.2 Environment variables (essentials)
All settings in `datadog.yaml` can be overridden by env vars using the
`DD_<UPPER_SNAKE_CASE>` convention. Nested keys use double underscore
(`DD_LOGS_CONFIG_FORCE_USE_HTTP=true`). Cheat-sheet in §24.1.

The universally important ones:
```
DD_API_KEY, DD_SITE
DD_HOSTNAME (or leave empty to auto-detect)
DD_TAGS, DD_EXTRA_TAGS
DD_ENV, DD_SERVICE, DD_VERSION       # unified service tagging
DD_LOGS_ENABLED
DD_APM_ENABLED, DD_APM_NON_LOCAL_TRAFFIC
DD_DOGSTATSD_NON_LOCAL_TRAFFIC, DD_DOGSTATSD_SOCKET
DD_PROCESS_AGENT_ENABLED
DD_KUBELET_TLS_VERIFY, DD_KUBERNETES_KUBELET_HOST
DD_LOG_LEVEL
```

### 6.3 Config providers
`datadog.yaml` → `config_providers:` lists sources the agent polls for check
configs. On K8s this is `kubelet` by default; you can add `clusterchecks`
(served by the DCA), `endpointschecks`, `file`, `consul`, `etcd`, `zookeeper`.

### 6.4 Autodiscovery templates (generic examples)

Kubernetes pod annotations:
```yaml
metadata:
  annotations:
    ad.datadoghq.com/<container-name>.check_names:  '["<integration>"]'
    ad.datadoghq.com/<container-name>.init_configs: '[{}]'
    ad.datadoghq.com/<container-name>.instances:    '[{"host":"%%host%%","port":"%%port%%"}]'
    ad.datadoghq.com/<container-name>.logs:         '[{"source":"<tech>","service":"<service>"}]'
```

Docker labels:
```
com.datadoghq.ad.check_names=["<integration>"]
com.datadoghq.ad.instances=[{"host":"%%host%%","port":"%%port%%"}]
com.datadoghq.ad.logs=[{"source":"<tech>","service":"<service>"}]
```

---

## 7. Infrastructure Metrics & JMX

### 7.1 What ships out of the box
Once the agent is running you get, for free:

- **System metrics** — CPU (per-core, load), memory (used/free/buffers/cache),
  disk (usage, IO throughput, latency), network (bytes/packets/errors),
  file descriptors, uptime.
- **Container metrics** — per-container CPU/memory/IO/network via cgroups.
- **Orchestrator metrics** — pod counts, container restarts, node conditions,
  kube-state-metrics (via the integration).
- **Cloud provider metrics** — via AWS/GCP/Azure crawler integrations
  (configured in the Datadog web UI, not the agent).

### 7.2 Enabling additional integrations
For each technology (nginx, Postgres, Redis, Kafka, Elasticsearch, RabbitMQ,
etc.):

1. Ensure the endpoint is reachable from the agent.
2. Drop a config file at `conf.d/<name>.d/conf.yaml` **or** annotate the
   container/pod for autodiscovery.
3. Provide credentials via env vars resolved through `secrets_backend_command`
   (see §17.4), not inline.
4. Restart the agent (or let AD hot-reload) and verify with
   `agent check <name>`.

### 7.3 JMX Fetch (JVM)
Datadog ships a JMX-based collector called **JMX Fetch**. It attaches to a
JVM's JMX endpoint, reads MBeans, and emits their attributes as Datadog
metrics.

**Prerequisites on the JVM**:
```
-Dcom.sun.management.jmxremote
-Dcom.sun.management.jmxremote.port=<port>
-Dcom.sun.management.jmxremote.rmi.port=<port>
-Dcom.sun.management.jmxremote.authenticate=false   # only if bound to localhost/UDS-equivalent
-Dcom.sun.management.jmxremote.ssl=false            # only inside pod / trusted network
-Dcom.sun.management.jmxremote.local.only=false
```

Bind JMX to `localhost`/pod-internal only; JMX unauthenticated on a public
interface is a critical vulnerability.

**Autodiscovery example** (pod annotations):
```yaml
ad.datadoghq.com/<container>.check_names:  '["jmx"]'
ad.datadoghq.com/<container>.init_configs: '[{"is_jmx": true, "collect_default_metrics": true}]'
ad.datadoghq.com/<container>.instances: |
  [{
    "host": "%%host%%",
    "port": "<jmx-port>",
    "name": "<service-jmx>",
    "conf": [
      { "include": { "domain": "java.lang", "bean": "java.lang:type=Memory",
        "attribute": {
          "HeapMemoryUsage.used":     { "metric_type": "gauge", "alias": "jvm.heap_memory" },
          "HeapMemoryUsage.max":      { "metric_type": "gauge", "alias": "jvm.heap_memory_max" },
          "NonHeapMemoryUsage.used":  { "metric_type": "gauge", "alias": "jvm.non_heap_memory" }
        }}},
      { "include": { "domain": "java.lang", "type": "GarbageCollector",
        "attribute": {
          "CollectionCount": { "metric_type": "counter", "alias": "jvm.gc.count" },
          "CollectionTime":  { "metric_type": "counter", "alias": "jvm.gc.time" }
        }}},
      { "include": { "domain": "java.lang", "bean": "java.lang:type=Threading",
        "attribute": {
          "ThreadCount":       { "metric_type": "gauge", "alias": "jvm.thread_count" },
          "DaemonThreadCount": { "metric_type": "gauge", "alias": "jvm.daemon_thread_count" }
        }}}
    ]
  }]
```

Guidance:
- Use `alias:` to stabilize metric names across bean renames.
- Prefer `collect_default_metrics: true` to inherit Datadog's curated JVM
  bean list; add custom beans on top.
- Keep the `conf` list surgical — every attribute is a metric with its own
  cardinality.

### 7.4 Cloud provider "crawler" integrations
The AWS/GCP/Azure integrations pull telemetry from the cloud provider's own
APIs (CloudWatch, Stackdriver, Azure Monitor). They run in Datadog, not in
your account. Cost model differs from agent-shipped metrics — batch scrapes
count as custom metrics if you use metric streams.

For AWS specifically, **CloudWatch Metric Streams via Kinesis Firehose to
Datadog** is dramatically faster (near-real-time vs 10-minute polling) and
often cheaper than API polling once you are past a few hundred metrics.

---

## 8. Custom Metrics (DogStatsD)

### 8.1 Protocol
DogStatsD is Datadog's extension of the StatsD protocol. Wire format
(newline-delimited, one metric per line):
```
<metric.name>:<value>|<type>|@<sample_rate>|#<tag1>,<tag2>:<value>
```
- `type`: `c` count, `g` gauge, `h` histogram, `d` distribution, `s` set,
  `ms` timer.
- Optional `@sample_rate` (0.0–1.0) tells the agent to scale before storing.
- Tags after `#` are comma-separated; **keys must be lowercase**.

Datadog-only extensions include events (`_e{title,text}:...`) and service
checks (`_sc|<name>|<status>`).

### 8.2 UDP vs UDS

| Transport | When to use | Pros | Cons |
| --- | --- | --- | --- |
| **UDP** (`8125`) | Legacy, cross-network | Simple, universal | Silent packet loss, no origin detection, requires opening port |
| **UDS** (Unix socket) | Same host/node (VM, K8s DaemonSet) | Zero loss, origin detection, no port required | Local only |

**Always prefer UDS on the same host.** Configure agent:
```
DD_DOGSTATSD_SOCKET=/var/run/datadog/dsd.socket
DD_DOGSTATSD_ORIGIN_DETECTION=true
```
Mount the socket into the app container (K8s: `hostPath` volume or the
Operator's `unixDomainSocketConfig`).

For sidecar deployments (Fargate) UDS is still possible via an `emptyDir`
volume shared between sidecar and app.

### 8.3 Client libraries
Datadog publishes first-party clients: Java, Python, Go, Node.js, .NET,
Ruby, PHP, Rust. Community wrappers cover the rest. Every production
client should:

- **Be non-blocking** — writes must never block the request path.
- **Batch/aggregate** — group same-key metrics within a short window
  before flushing.
- **Reconnect on socket errors** without dropping the process.
- **Expose telemetry about itself** (client-side dropped packets counter).

### 8.4 Java deep dive (`java-dogstatsd-client`)

Recommended builder pattern:
```java
StatsDClient client = new NonBlockingStatsDClientBuilder()
    .prefix("<namespace>")                       // e.g. "orders" -> orders.<metric>
    .hostname("/var/run/datadog/dsd.socket")     // UDS path
    .port(0)                                     // 0 => UDS
    .constantTags("env:" + env, "service:" + svc, "version:" + ver)
    .enableTelemetry(true)                       // self-telemetry
    .originDetectionEnabled(true)
    .aggregationFlushInterval(3000)              // 3s in-process aggregation
    .queueSize(4096)                             // backpressure buffer
    .maxPacketSizeBytes(8192)                    // UDS supports larger packets
    .errorHandler(e -> log.warn("dogstatsd", e))
    .build();
```

Key knobs:

| Setting | Guidance |
| --- | --- |
| `constantTags` | Set `env`, `service`, `version` here — inherited by every metric. |
| `aggregationFlushInterval` | 2–5 s in busy services; reduces PPS to the agent significantly. |
| `queueSize` | Sized to survive short agent restarts; default is usually too small. |
| `maxPacketSizeBytes` | 1432 for UDP MTU; 8192+ for UDS. |
| `enableTelemetry` | Emits `datadog.dogstatsd.client.*` metrics — alert on `dropped`. |

Emitting metrics:
```java
client.increment("checkout.attempts", "outcome:success", "payment_method:card");
client.count("checkout.amount_cents", amountCents, "currency:usd");
client.gauge("worker.queue_depth", depth);
client.distribution("checkout.latency_ms", elapsedMs);
client.histogram("db.query.rows", rowCount);
```

**Rule**: always emit both a **count** (for rate/error alerting) and a
**distribution** (for latency percentiles). Emit gauges only for
point-in-time state (queue depth, connection pool size).

### 8.5 Micrometer + StatsD registry (Spring Boot / non-Boot)
Micrometer is the JVM-idiomatic metrics façade. Its **StatsD registry**
emits DogStatsD-formatted metrics; no separate Datadog registry is needed
when you already have a local agent.

Spring Boot config:
```yaml
management:
  metrics:
    export:
      statsd:
        enabled: true
        flavor: datadog
        host: localhost         # or use the UDS via a wrapper
        port: 8125
        step: PT10S             # match agent flush
        polling-frequency: PT10S
    tags:                       # applied as constant tags
      env: ${DD_ENV}
      service: ${DD_SERVICE}
      version: ${DD_VERSION}
    distribution:
      percentiles-histogram:    # ship native histograms Datadog aggregates
        http.server.requests: true
      percentiles:
        http.server.requests: 0.5, 0.95, 0.99
      sla:
        http.server.requests: 100ms, 300ms, 1s
```

Trade-offs:
- Micrometer's default `Timer` emits **client-side percentiles**. In a
  multi-instance service, those cannot be aggregated correctly. Prefer
  Micrometer's `DistributionSummary` with `publishPercentileHistogram(true)`
  (server-side histogram) — Datadog then computes correct global percentiles.
- Do not double-count: choose *either* Micrometer *or* DogStatsD direct for a
  given metric family; unify tags & naming.

### 8.6 Naming and tag conventions
Metric name: `<domain>.<subject>.<measurement>` (lowercase, dot-delimited).
- Good: `orders.checkout.latency_ms`, `payments.refund.attempts`.
- Bad: `Orders_CheckoutLatency` (case, punctuation).

Reserved/standard tags:
- `env`, `service`, `version` — mandatory (USG).
- `region`, `az`, `cluster`, `namespace` — infrastructure context (usually
  set by the agent, not the app).
- `team`, `owner`, `tier` — governance.
- `outcome` (`success`/`error`/`timeout`), `error_type`, `status_code` —
  operation-specific.

**Cardinality-hostile tags to avoid**:
- User IDs, request IDs, session IDs, order IDs, email addresses, IP
  addresses, full URLs with path params.

If you need per-user visibility, use **logs** or **APM traces** (both are
sampled/indexed differently and don't create metric cardinality).

### 8.7 Distributions vs histograms — cost implications
- A **histogram** produces ~5 time series per unique tag-set
  (`avg`, `median`, `95percentile`, `count`, `max`).
- A **distribution** produces ~7 time series per unique tag-set and is
  server-side aggregated (correct global percentiles).
- Both are custom metrics for billing.

Rule of thumb:
- Multi-instance service, need real percentiles → **distribution**.
- Single instance, or approximate percentiles are fine → **histogram**.
- Emit a **count** alongside the distribution for rate alerts (distributions
  are optimized for percentile queries, counts are cheaper for volume).

---

## 9. APM & Distributed Tracing (JVM deep dive)

### 9.1 What Datadog APM gives you
- **Distributed traces** — end-to-end request timelines across services,
  with span-level tags, errors, and DB/HTTP metadata.
- **Service map** — auto-computed dependency graph.
- **Trace metrics** — `trace.<span>.duration`, `hits`, `errors` — free,
  aggregated server-side, safe for high-cardinality resources.
- **Live search / analytics** — search across the last 15 min of
  *all* ingested traces regardless of retention filter.
- **App Analytics / Retention filters** — pin traces matching predicates
  (endpoint, error, tenant) for long-term retention.

### 9.2 dd-trace-java tracer
Attach to the JVM as a `-javaagent`:
```
JAVA_TOOL_OPTIONS=-javaagent:/opt/datadog/dd-java-agent.jar
DD_SERVICE=<logical-service-name>
DD_ENV=<env>
DD_VERSION=<build-version>
DD_TRACE_AGENT_URL=unix:///var/run/datadog/apm.socket   # UDS strongly recommended
# (For TCP: DD_AGENT_HOST=<agent-ip>  DD_TRACE_AGENT_PORT=8126)
DD_LOGS_INJECTION=true                      # inject trace/span IDs into MDC
DD_PROFILING_ENABLED=true                   # if using Profiler
DD_RUNTIME_METRICS_ENABLED=true             # JVM metrics via tracer
DD_TRACE_SAMPLING_RULES=[{"sample_rate":1.0}]  # per-service/operation rules (preferred)
DD_TRACE_RATE_LIMIT=100                     # traces/sec ceiling per instance
```

> **UDS**: on the **app** side use `DD_TRACE_AGENT_URL=unix://<path>`.
> On the **agent** side enable receiver socket via `DD_APM_RECEIVER_SOCKET`
> or the Operator's `features.apm.unixDomainSocketConfig.enabled: true`.
> `DD_AGENT_HOST` is a host/IP — do **not** put a socket path there.
> `DD_TRACE_SAMPLE_RATE` still works but `DD_TRACE_SAMPLING_RULES` is the
> current, more expressive knob (per service/operation/tag conditions).

**Version compatibility**: the tracer version must be ≤ agent version's
supported range (documented per release). Pin tracer + agent versions in
lockstep to avoid protocol drift on upgrade.

### 9.3 Sampling & retention model
There are two independent stages, and it is important not to confuse them:

1. **Ingestion sampling** (in the tracer + trace-agent) — decides which
   traces are *sent* to Datadog. Governed by:
   - `DD_TRACE_SAMPLING_RULES` — per-service/operation/tag rules (preferred).
   - `DD_TRACE_SAMPLE_RATE` — global head sample rate (legacy but still works).
   - **Ingestion controls** (trace-agent + backend) — target rate per
     service, plus reservoirs for **errors** and **rare** span types so
     they are represented even under aggressive down-sampling.
   - `DD_TRACE_RATE_LIMIT` — hard traces/sec ceiling per tracer instance
     (protects the agent under bursts).
   - **Remote Configuration** — Datadog can push sampling rule updates to
     tracers live; see §9.8.
2. **Retention filters** (backend) — decide which of the *already ingested*
   spans are kept for the standard 15-day search/analytics retention.
   Retention filters **cannot resurrect** spans that were dropped before
   ingestion.

Best practice for services under load:
- Set an explicit ingestion budget per service via **Ingestion Controls**
  in the Datadog UI, and let the trace-agent enforce it. Errors and rare
  spans are auto-preserved by the built-in reservoirs.
- Add tracer-side `DD_TRACE_SAMPLING_RULES` when you need endpoint- or
  tag-specific policy (e.g. always keep `/checkout`).
- Configure **retention filters** to keep specific ingested traces
  long-term (all errors, high-latency, specific tenants).
- **Trace metrics** (`trace.<span>.hits`, `errors`, `duration`) are computed
  from 100% of spans at the tracer *before* sampling, so RED metrics stay
  accurate regardless of what is retained.

### 9.4 Context propagation
Spans propagate context across process boundaries via HTTP headers, message
attributes, or gRPC metadata. Supported wire formats:
- **Datadog** (`x-datadog-trace-id`, `x-datadog-parent-id`,
  `x-datadog-sampling-priority`, `x-datadog-origin`).
- **W3C Trace Context** (`traceparent`, `tracestate`) — required for
  OTel interop.
- **B3** (`x-b3-*`, `b3`) — Zipkin ecosystem.

Configure per direction:
```
DD_TRACE_PROPAGATION_STYLE_EXTRACT=tracecontext,datadog
DD_TRACE_PROPAGATION_STYLE_INJECT=tracecontext,datadog
```
Accept multiple, inject one primary + one interop for smooth migrations.

### 9.5 Custom instrumentation
- `@Trace` annotation (`datadog.trace.api.Trace`) on methods.
- Manual span API for finer control:
  ```java
  Tracer t = GlobalTracer.get();
  Span span = t.buildSpan("checkout.compute_total").start();
  try (Scope s = t.activateSpan(span)) {
      span.setTag("customer_tier", tier);
      // ...
  } catch (Throwable e) {
      span.setTag(Tags.ERROR, true);
      span.log(Map.of("event", "error", "error.object", e));
      throw e;
  } finally {
      span.finish();
  }
  ```
- **OpenTelemetry interop**: ship OTel spans to the Datadog Agent's OTLP
  ingress (`4317` gRPC, `4318` HTTP). The agent converts them to Datadog
  spans. Use this to consolidate on OTel SDK without losing Datadog UX.

### 9.6 Runtime metrics
When `DD_RUNTIME_METRICS_ENABLED=true`, the tracer emits JVM metrics
(GC pauses, thread counts, heap by pool) with the *same* service/env/version
tags as your traces — enabling one-click jumps between them. Overlaps with
JMX; prefer runtime metrics for USG correlation, keep JMX only for beans
the tracer does not cover.

### 9.7 Multi-language quick reference

| Language | Install | Key env |
| --- | --- | --- |
| Python | `pip install ddtrace`, run `ddtrace-run <cmd>` | `DD_SERVICE`, `DD_ENV`, `DD_TRACE_AGENT_URL` |
| Node.js | `npm i dd-trace`, `require('dd-trace').init()` as first import | Same |
| Go | `go get gopkg.in/DataDog/dd-trace-go.v1`, `tracer.Start()` | Same |
| .NET | `dd-trace ci install` or NuGet, wrap with `dd-trace` | Same |
| Ruby | `gem 'ddtrace'`, `Datadog.configure` | Same |
| PHP | Install extension, load in `php.ini` | Same |

USG (`env`, `service`, `version`) and UDS trace ingress are the same across
all languages.

### 9.8 Remote Configuration
The tracer and agent can subscribe to **Remote Configuration**: Datadog
pushes config updates (sampling rules, ASM rules, log patterns, dynamic
instrumentation probes) to running processes without a restart.

Operator considerations:
- **Enablement**: `DD_REMOTE_CONFIGURATION_ENABLED=true` on tracer/agent
  (default is `true` on recent versions — verify per language).
- **Precedence**: Remote Config **overrides** static local config for the
  keys it manages (notably sampling rules). Someone changing a rule in
  the UI *will* affect prod immediately. Restrict who can edit via
  **Roles and Permissions** (`apm_remote_config_write`).
- **Auditability**: every Remote Config change is recorded in Datadog
  **Audit Trail** — subscribe a monitor to sensitive changes.
- **Air-gapped / restricted egress**: Remote Config polls the same
  intake domains as normal telemetry — no new egress required, but
  disable if your governance forbids dynamic config updates in prod.

### 9.9 OpenTelemetry (OTel) in production
Two consumption patterns for OTel-instrumented apps:

**A. OTLP → Datadog Agent** (recommended for most)
- Enable the OTLP receiver on the agent (`otlp_config.receiver` in
  `datadog.yaml`, or Operator `features.otlp`): gRPC `4317`, HTTP `4318`.
- Apps use the vanilla OTel SDK pointed at `http://localhost:4318`
  (or UDS via the collector — the agent's OTLP receiver does not do UDS).
- The agent converts OTLP spans → Datadog spans, applying resource
  attributes as tags and honoring `service.name`, `deployment.environment`,
  and `service.version` as USG.

**B. OTel Collector → Datadog Exporter**
- Run the **OpenTelemetry Collector** as a DaemonSet (or sidecar), with
  the `datadogexporter`.
- Use when you need OTel-native features the agent's OTLP receiver
  doesn't support (tail-based sampling, non-Datadog sinks, complex
  filtering pipelines).
- Tail-based sampling caveat: it requires all spans of a trace to arrive
  at the *same* collector instance — use load-balancing collectors
  (`loadbalancingexporter`) in front of the sampling tier.
- Resource attribute → Datadog tag mapping:
  - `service.name` → `service`
  - `deployment.environment` → `env`
  - `service.version` → `version`
  - `host.name` → `host`
  - other resource attrs → tags, subject to allowlists in the exporter
    config (`resource_attributes_as_tags: true`, but curate to avoid
    cardinality blowups).
- HA: run ≥ 2 collector replicas behind a service; enable
  `sending_queue` with disk-backed persistence
  (`filestorage` extension) so a Datadog outage doesn't lose data.

Do **not** run both the Datadog Agent and an OTel collector shipping the
same spans to Datadog — you'll get double-billed and double-graphed. Pick
one path per service.

---

## 10. Continuous Profiler

The Profiler samples CPU, wall time, allocations, locks, and file I/O in
production with low overhead. It ships as part of the tracer library
(Java, Python, Go, Node, .NET, Ruby).

Enable:
```
DD_PROFILING_ENABLED=true
DD_PROFILING_ALLOCATION_ENABLED=true    # JVM only, tiny extra overhead
```
For JVM the Profiler uses **JDK Flight Recorder (JFR)** under the hood; on
OpenJDK 11+ this is free of licence cost. Overhead is typically ≤ 2% CPU
in steady state; measure on your workload.

Use cases:
- Find the endpoint (or SQL statement, or lock) responsible for a CPU
  regression, correlated with a specific `version` tag.
- Compare "before vs after" profiles across deploys.
- Diagnose allocation pressure that causes GC storms.

---

## 11. Logs

### 11.1 Collection methods

| Method | When |
| --- | --- |
| **Agent file tail** | Log files on VMs; systemd/journald |
| **Container log tail** (`DD_LOGS_ENABLED=true`, `DD_CONTAINER_INCLUDE_LOGS`) | K8s DaemonSet, Docker |
| **Autodiscovery** (pod annotation `ad.datadoghq.com/<c>.logs`) | Per-container source/service tagging |
| **TCP/UDP socket** on the agent | Syslog / non-file emitters |
| **HTTP intake direct** (no agent) | Serverless, edge, third-party SaaS |
| **Fluent Bit / Fluentd** with Datadog output | Existing log pipeline you want to keep |
| **Cloud provider forwarders** (CloudWatch Log Group subscription → Datadog Forwarder Lambda; Azure Diagnostic Settings; GCP Pub/Sub) | Managed cloud logs |

### 11.2 Pipeline & processors
Every log enters a **pipeline** matched by tags/service, then flows through
ordered **processors**:
- **Grok parser** — regex-like extraction into structured attributes.
- **Remapper** — copy an attribute to a reserved field (`service`, `host`,
  `status`, `message`, `date`, `trace_id`, `span_id`).
- **Category processor** — bucket values (e.g. HTTP status → `2xx`/`4xx`/`5xx`).
- **Arithmetic / URL / User-Agent / GeoIP** — enrich.
- **Sensitive Data Scanner** — redact PII with rulesets.
- **Trace ID remapper** — enables log ↔ trace jump.

Bake a **log standard** into the codebase:
- JSON-structured logs.
- Reserved keys: `service`, `env`, `version`, `dd.trace_id`, `dd.span_id`,
  `message`, `status`, `error.kind`, `error.stack`.
- Never log secrets or PII; if you must, ensure a Sensitive Data Scanner
  rule catches it.

### 11.3 Log-trace correlation
With the tracer's `DD_LOGS_INJECTION=true`, `dd.trace_id` and `dd.span_id`
are injected into every log line via MDC. In the Datadog UI, opening any
log shows the associated trace and vice versa.

### 11.4 Indexes, exclusion filters, archives
- **Indexes** — retention buckets. Configure per-index quotas (daily volume
  cap) to prevent runaway costs.
- **Exclusion filters** — drop N% of matching logs from indexing (still
  Live Tail, still archived).
- **Archives** — S3/GCS/Azure Blob buckets owned by *you*. Datadog writes
  gzipped JSON. Rehydrate on demand for post-hoc investigation.
- **Flex Logs** — cheaper tier for logs you rarely query but want
  searchable without rehydration.

### 11.5 Live tail
An unbounded stream of every log arriving at Datadog for your org,
filterable by tags. Perfect for verifying deploys and debugging pipeline
processors.

---

## 12. Database Monitoring (DBM)

Supported engines: PostgreSQL, MySQL, SQL Server, Oracle, MongoDB.

What DBM adds beyond the standard integration:
- **Normalized query metrics** — latency, calls, IO, rows returned, keyed
  on query fingerprint (not raw SQL).
- **Query samples** — a sample of the exact SQL + bind values (bind values
  optional and redactable).
- **Execution plans** — captured on interesting samples (regressions, slow
  outliers).
- **Blocking sessions and wait events** — engine-specific.
- **Host-level DB metrics** (locks, replication lag, buffer pool, WAL).

Setup:
1. Create a dedicated read-only DB user with monitoring grants
   (`pg_monitor` on Postgres, `PROCESS` + `REPLICATION CLIENT` on MySQL, etc.).
2. Enable extensions where required (`pg_stat_statements` on Postgres,
   `performance_schema` on MySQL).
3. Configure the agent integration with `dbm: true` and the credentials
   via a secrets backend (never inline).
4. For managed databases (RDS/CloudSQL/Azure DB), run the agent on a
   nearby VM/pod that can reach the DB.

Correlation: DBM query metrics carry `service` and `env` tags matching
your app's USG, so slow queries surface directly in APM span views.

---

## 13. Network Performance & Universal Service Monitoring

Both features are powered by **system-probe**, an eBPF-based agent
process that requires:
- Linux kernel ≥ 4.14 (5.8+ recommended for USM).
- Ability to mount `/sys/kernel/debug` and load eBPF programs
  (`CAP_BPF`/`CAP_SYS_ADMIN`).
- On K8s: `hostPID`, `hostNetwork`, privileged security context.

### 13.1 Network Performance Monitoring (NPM)
Emits flow-level metrics between endpoints:
- Bytes/packets sent/received per (source, destination, protocol).
- Retransmits, RTT.
- DNS success/failure/latency.
- Dependency map annotated with these flows.

Use it to prove which service is talking to which DB, or to find the
service saturating an ENI or transit gateway.

### 13.2 Universal Service Monitoring (USM)
Auto-detects L7 protocols (HTTP/1.1, HTTP/2, gRPC, Kafka, Postgres, Redis)
from wire traffic — **no code instrumentation**. You get RED (rate, errors,
duration) per endpoint for every service without deploying a tracer. It is
complementary to APM, not a replacement (traces are still richer).

### 13.3 Rollout caution
System-probe is powerful but sensitive. Roll it out to a canary node pool
first; watch host CPU, `system-probe` memory, and kernel logs (`dmesg`)
for eBPF verifier failures on new kernels.

---

## 14. Live Process / Container

`DD_PROCESS_AGENT_ENABLED=true` turns on the process agent. It sends:
- **Live processes** — every process on every host, updated every ~10 s,
  with CPU/memory/IO/open FDs, refreshed via `/proc`.
- **Live containers** — same for containers via cgroups.
- **Orchestrator explorer** — K8s object state (deployments, pods, jobs,
  events) surfaced in the Datadog UI, computed by the DCA.

Cost: process agent adds minor CPU (typically <5% of one core per node)
and modest ingest volume. On very dense nodes tune
`process_config.expvar_port` and `container_source` for lower resolution
if needed.

---

## 15. RUM, Synthetics, Cloud Security (overview)

### 15.1 Real User Monitoring (RUM)
Browser and mobile SDKs that emit page loads, user actions, resource
timings, long tasks, and errors, sampled per session. Correlates with
APM through W3C trace context propagated from browser to backend
(requires CORS whitelisting the `traceparent`/`x-datadog-*` headers).

Sampling knobs:
- **Session sample rate** — % of sessions collected.
- **Session replay sample rate** — % of collected sessions recorded as
  replay (much heavier; keep low).

### 15.2 Synthetics
Datadog-managed (or self-hosted **Private Locations**) scripted tests:
- **API tests** — HTTP, gRPC, TCP, DNS, SSL, ICMP.
- **Multistep API tests** — chained calls with variable extraction.
- **Browser tests** — headless Chromium recording, with assertions.
- **Mobile app tests** — real device tests on Datadog's device farm.

Run from public locations for external monitoring, from Private Locations
inside your VPC for internal-only endpoints.

### 15.3 Cloud Security
- **CSPM (Cloud Security Posture Management)** — continuous config-scanning
  of AWS/Azure/GCP/Kubernetes against benchmarks (CIS, PCI, NIST).
- **CWS (Cloud Workload Security)** — runtime detection on hosts and
  containers (syscall monitoring, file integrity, privilege escalation).
- **Application Security Management (ASM)** — inside APM, detects
  suspicious traces (SQLi, SSRF, exploit attempts).

These are additive product SKUs; enable per compliance need.

---

## 16. Kubernetes Deep Dive

### 16.1 Operator vs Helm — decision matrix

| Criterion | Operator | Helm |
| --- | --- | --- |
| Declarative CR + reconciliation | ✅ | ❌ (imperative upgrades) |
| First-class per-feature toggles | ✅ | Partial |
| CRDs for `DatadogMonitor`, `DatadogSLO` | ✅ | ❌ |
| Requires cluster-scoped CRDs install | ✅ | ❌ |
| Upgrade automation | Operator handles | You handle |
| Fine-grained YAML overrides | Available | Available |
| Ecosystem maturity | Newer | Older |

**Rule**: new clusters → Operator. Existing Helm installations that work
→ don't rush migration; migrate when you next need a new feature.

### 16.2 The Cluster Agent (DCA)
A single logical DCA (usually 2+ replicas for HA) does cluster-scoped work
that would otherwise be duplicated across every node agent:

- **Leader election** — elects one node agent per cluster to run
  cluster-scoped checks (e.g. kube-state-metrics scrape).
- **Cluster checks** — schedules integration checks across nodes (or the
  dedicated `cluster-checks-runner` deployment) rather than pinning them
  to a node.
- **External Metrics Server** — implements the Kubernetes
  `external.metrics.k8s.io` API, so HPAs can scale on Datadog queries.
- **Admission controller** — mutating webhook that:
  - Injects `DD_ENV`, `DD_SERVICE`, `DD_VERSION` into pods from pod labels
    (`tags.datadoghq.com/env`, `.../service`, `.../version`).
  - Auto-instruments language runtimes by injecting a tracer init container
    (`admission.datadoghq.com/<lang>-lib.version` pod annotation, one of
    `java`, `js`, `python`, `dotnet`, `ruby`).
  - Injects agent connectivity vars (`DD_TRACE_AGENT_URL`,
    `DD_DOGSTATSD_URL`, `DD_ENTITY_ID`) so no app-side config is needed.
  - Chooses an **injection mode** for agent connectivity, set via
    `agent.features.apm.instrumentation.targets[].agentCommunicationMode`
    or the Operator `features.admissionController.agentCommunicationMode`:
    - **`socket`** — mount the node agent's DogStatsD & APM UDS via a
      `hostPath` volume. Lowest overhead, best origin-detection. Requires
      the node agent to be reachable at the standard socket path.
      *Recommended default* where a DaemonSet is present.
    - **`hostip`** — set `DD_AGENT_HOST` to the node IP
      (`status.hostIP`). Uses TCP `8125`/`8126` on the node. Works when
      UDS mounts are disallowed by policy.
    - **`service`** — target a ClusterIP `Service` in front of the
      DaemonSet. Simple for sidecar-less Fargate/Autopilot pods.
    - **`csi`** — use a CSI driver to mount the sockets without host
      volumes (works with restricted PodSecurity standards).
  - Opt-in per namespace/pod is controlled by:
    - `admission.datadoghq.com/enabled: "true"` (pod-level opt-in when
      `mutateUnlabelled: false`).
    - Namespace label `admission.datadoghq.com/enabled: "true"` for
      cluster-wide policy.
    - Pod annotation `admission.datadoghq.com/config.mode: "socket|hostip|service|csi"`
      to override the default mode for a specific pod.
- **Orchestrator explorer** — collects K8s object state.
- **Events collection** — feeds K8s events into the Datadog event stream.

Run **≥ 2 replicas** with a PodDisruptionBudget. Leader election ensures
only one is active for cluster checks at a time.

### 16.3 Autodiscovery on Kubernetes
Two mechanisms, in decreasing order of preference:

1. **Pod annotations** (`ad.datadoghq.com/<container>.*`) — self-contained,
   travel with the app manifest.
2. **Cluster-agent config** for services that don't own their pod spec
   (managed operators, third-party charts).

### 16.4 RBAC & security context (least privilege)
Node agent needs:
- `get`, `list` on `nodes`, `namespaces`, `endpoints`, `pods`, `services`,
  `configmaps`, `componentstatuses`.
- `get` on `nodes/proxy`, `nodes/metrics`, `nodes/spec`, `nodes/stats`.
- Cluster-scoped read on `events`.

Cluster Agent additionally needs:
- `create`, `update`, `get` on `leases` (leader election).
- `list`, `watch` on the K8s API objects it surfaces in Orchestrator
  Explorer.
- `create` on `admissionregistration.k8s.io/mutatingwebhookconfigurations`
  if it self-manages its webhook.

Security context:
- Non-root where possible (`runAsUser: 100`). system-probe & security-agent
  require privileged; keep them in a separate DaemonSet if your policy
  disallows privileged in the main one.
- `readOnlyRootFilesystem: true` for the core agent (write volumes for
  logs, checks, run dirs).
- Seccomp default profile; AppArmor `runtime/default`.
- Drop all capabilities on the core agent; grant only `CAP_NET_RAW`,
  `CAP_NET_ADMIN`, `CAP_SYS_ADMIN`, `CAP_BPF` selectively where required
  (NPM/USM).

### 16.5 Kubelet TLS
Set `DD_KUBELET_TLS_VERIFY=true` and mount the cluster CA into the agent
pod. Trusting kubelet blindly (the historical default) is a hardening gap
in shared/multi-tenant clusters.

### 16.6 Multi-cluster & multi-tenant patterns
- Tag every agent with `kube_cluster_name:<name>` and `env:<env>` — this
  is your primary filter across the org.
- One Datadog org per major boundary (business unit, region, compliance
  scope). Use **Child Organizations** if you want a single billing entity
  with strict data isolation.
- For platform teams operating shared clusters: enforce the admission
  controller with a policy engine (Kyverno/Gatekeeper) that requires
  `tags.datadoghq.com/env|service|version` labels on all Pods.

### 16.7 EKS Fargate & GKE Autopilot
- No DaemonSet allowed. Use the **sidecar** pattern; the Operator can
  generate this via `features.admissionController.agentSidecarInjection`.
- Set `DD_EKS_FARGATE=true` so the agent skips node-level checks that
  cannot succeed on Fargate.
- Log collection uses the **awsfirelens** log driver or the Datadog Log
  Forwarder Lambda.

---

## 17. Production-Grade Hardening

### 17.1 High availability
- **Cluster Agent**: ≥ 2 replicas + PDB (`minAvailable: 1`) + soft pod
  anti-affinity across nodes and zones. Leader election handles the
  singleton work; the follower is a hot standby.
- **Cluster Checks Runner**: ≥ 2 replicas for redundancy of endpoint
  checks. Sized based on total endpoints × scrape interval.
- **Node agent**: it's a DaemonSet — one per node is the HA model.
  Ensure `priorityClassName: system-node-critical` so the scheduler does
  not evict it under pressure.
- **Sidecar deployments**: set the agent as a Kubernetes **sidecar
  container** (K8s 1.29+ native sidecar) with `restartPolicy: Always`
  so the agent survives app restarts within the pod.

### 17.2 Sharding & scale
- Cluster checks are load-balanced across cluster-checks-runners. Tune
  `DD_CLUSTER_CHECKS_ADVANCED_DISPATCHING_ENABLED=true` for large
  clusters.
- For > 5k endpoints or > 500 nodes, run *dedicated* cluster-checks-runners
  rather than sharing node agents.
- Split **very large** clusters (> ~5k nodes) by workload domain and use a
  DCA per split — a single DCA is bound by its API server watch capacity.
- kube-state-metrics: enable the **kube_state_metrics_core** check
  (Go-native, no external KSM required); scales further than the Python
  KSM check.
- Autodiscovery templates evaluate on every pod add — keep per-container
  annotation payloads small.

### 17.3 Cost & cardinality controls

Custom metric cost is charged per **distinct time series** = metric × unique
tag combinations. Governance rules:

- **Cardinality budget per service** — publish a target (e.g. ≤ 10k
  series/service) and monitor with Datadog's own **Metrics Summary** page.
- **Denylist tags** on the agent: `dogstatsd_tag_cardinality: low|orchestrator|high`
  controls the tag cardinality the tagger attaches to DogStatsD metrics.
  `low` gives you `env`/`service`/`version` only — often plenty.
- **Include/exclude tags per metric** via `metric_filters:` in `datadog.yaml`
  or metric config in the UI ("Configure Metrics").
- **Cap unbounded values** — reject or bucket tag values (`status:2xx`,
  not `status:200,201,202,...`) at emit time.
- **Distributions vs histograms** — see §8.7; distributions cost more but
  are correct.

Log cost governance:
- **Daily quota per index**.
- **Exclusion filters** for chatty low-value log sources (health checks,
  debug logs from non-prod services accidentally indexed).
- **Flex Logs** for compliance-only retention (queried rarely).
- **Archive everything** to your own S3/GCS; you can rehydrate what you
  didn't index if you need to investigate later.

APM cost governance:
- **Retention filters** — one per service, keeping errors, high-latency
  spans, and a small % of successful traces.
- **Ingestion controls** — cap spans/sec ingested per service; the tracer
  head-samples the rest.
- **APM Investigator** — periodic review of top ingesting services.

**Usage telemetry to monitor** (do not fly blind on cost):
- **Estimated usage metrics** (`datadog.estimated_usage.*`) — near-real-time
  billable counters emitted by the backend for every product you use:
  - `datadog.estimated_usage.metrics.custom` — custom time series count.
  - `datadog.estimated_usage.apm.ingested_spans` /
    `.apm.indexed_spans` — APM ingestion vs retention.
  - `datadog.estimated_usage.logs.ingested_bytes` /
    `.logs.ingested_events` / `.logs.indexed_events`.
  - `datadog.estimated_usage.rum.sessions` / `.replay_sessions`.
  - `datadog.estimated_usage.synthetics.*` — API/browser test runs.
  - `datadog.estimated_usage.hosts` / `.containers`.
- Alert on **absolute** thresholds (`> $X/day equivalent`) *and* on
  **week-over-week deltas** (`> 25% growth`) so both plateaus and spikes
  are caught.
- Build a **Usage Overview dashboard** per team using these metrics, split
  by `service`, `env`, `team` — makes cost attribution self-serve.
- Enable **Usage Attribution** (Plan & Usage → Usage Attribution) to
  chargeback by tag (e.g. `team`, `cost_center`). Requires enabling and
  a lookback window before data appears.
- **Metrics Summary** page — per-metric cardinality, hit count, top tags;
  the primary triage tool when custom metrics grow unexpectedly.

### 17.4 Secrets management
The agent supports **external secret providers** via `secrets_backend_command`:
```yaml
# datadog.yaml
secrets_backend_command: /usr/local/bin/dd-secret-helper
secrets_backend_arguments: []
secrets_backend_timeout: 10
```
The command is invoked with a JSON payload of `ENC[<secret-id>]` handles
found in the config and must return the resolved values. Common wrappers:

- **HashiCorp Vault** — helper reads short-lived tokens from AppRole/K8s
  auth.
- **AWS Secrets Manager** / **SSM Parameter Store**.
- **GCP Secret Manager** / **Azure Key Vault**.
- **Kubernetes Secrets** (native, via env from secret) — acceptable if you
  use **Sealed Secrets**, **SOPS**, or **External Secrets Operator** so
  plaintext never sits in Git.

For API keys specifically:
- Use per-environment keys (prod key ≠ non-prod key).
- Rotate on a schedule (90 days is a reasonable default) via automation.
- Alert on `datadog.agent.api_key_invalid` in the agent's own telemetry.

### 17.5 Reliability & backpressure
- The agent has a **disk-backed forwarder buffer**
  (`forwarder_storage_path`, `forwarder_storage_max_size_in_bytes`). Enable
  it in production — an ingest outage shouldn't drop metrics accumulated
  in the last few minutes.
- DogStatsD ring buffer size: increase `dogstatsd_buffer_size` and
  `dogstatsd_queue_size` for spiky workloads.
- Monitor **agent self-telemetry** metrics:
  - `datadog.agent.running`
  - `datadog.dogstatsd.client.packets_dropped`
  - `datadog.trace_agent.trace_writer.errors`
  - `datadog.forwarder.transactions.dropped`
  - `datadog.forwarder.queue_size`

### 17.6 Security posture
- **Transport**: agent → intake is always TLS. Verify with a hard check
  during install; do not disable cert verification.
- **Private connectivity**: **AWS PrivateLink** endpoints are available for
  Datadog metrics/traces/logs (per-region). GCP Private Service Connect is
  similar. Use them to keep telemetry off the public internet.
- **Egress allowlists**: publish and pin Datadog intake CIDRs / hostnames
  (`instances.datadoghq.com/api/v1/ip-ranges`) in your egress firewalls.
- **Agent-to-DCA auth**: `DD_CLUSTER_AGENT_AUTH_TOKEN` — 32-byte shared
  secret. Rotate on a schedule.
- **Admission webhook `failurePolicy`**:
  - `Ignore` **= fail-open**: if the DCA webhook is unavailable, pods are
    admitted *without* Datadog mutations (missing tracer injection, missing
    USG env vars). App availability is preserved.
  - `Fail` **= fail-closed**: pods are rejected if the webhook is down.
    Choose only when instrumentation/tag enforcement must be on the
    critical path *and* the webhook is highly available (≥2 DCA replicas,
    PDB, monitored).
  - Default recommendation: `Ignore` for most orgs (avoid outages caused
    by observability tooling); `Fail` for regulated envs where missing
    telemetry is unacceptable.
- **Supply chain**: pin agent images by **digest** (`sha256:…`), mirror to
  your registry, sign with Cosign/Notation, verify at admission with
  Kyverno/Sigstore Policy Controller.
- **Non-root, read-only rootfs, seccomp, AppArmor** on every agent
  container that permits it (see §16.4).

### 17.7 Data residency & compliance
- Pick a `DD_SITE` in the required geography (US1/US3/US5, EU1, AP1,
  US1-FED).
- **PII/PHI**: enable **Sensitive Data Scanner** (logs, APM, RUM); write
  rulesets that match your regulator's schema.
- Log scrubbing at the agent as defense-in-depth:
  ```yaml
  logs_config:
    processing_rules:
      - type: mask_sequences
        name: mask_card_numbers
        pattern: '\d{13,19}'
        replace_placeholder: '[REDACTED_CARD]'
  ```
- HIPAA/PCI: enable **BAA / attestation** through Datadog Support; some
  features are restricted under BAA — verify per pillar.
- Enable **Audit Trail** (Datadog product) — logs every UI/API action for
  compliance evidence.


---

## 18. Dashboards, Monitors, SLOs — as Code

Datadog UI is fine for exploration; **prod-owned assets belong in Git**.

### 18.1 Terraform `datadog` provider
Manages: dashboards, monitors, SLOs, downtimes, notebooks, synthetic tests,
logs pipelines & indexes, metric metadata, service level catalog entries,
users, roles, restriction policies.

Provider bootstrap:
```hcl
terraform {
  required_providers {
    datadog = { source = "DataDog/datadog", version = "~> 3.50" }
  }
}
provider "datadog" {
  api_key = var.dd_api_key       # from your secret store
  app_key = var.dd_app_key
  api_url = "https://api.<your-site>/"
}
```

Generic monitor:
```hcl
resource "datadog_monitor" "error_rate" {
  name    = "[${var.env}] ${var.service} error rate >1% (5m)"
  type    = "metric alert"
  message = <<-EOT
    ${var.service} 5m error rate above 1%.
    Runbook: <link>
    Owner: @team-${var.team}
  EOT
  query   = "sum(last_5m):( sum:trace.servlet.request.errors{env:${var.env},service:${var.service}}.as_count() / sum:trace.servlet.request.hits{env:${var.env},service:${var.service}}.as_count() ) > 0.01"
  monitor_thresholds {
    critical          = 0.01
    warning           = 0.005
    critical_recovery = 0.005
  }
  notify_no_data    = false
  renotify_interval = 60
  priority          = 2
  tags              = ["env:${var.env}", "service:${var.service}", "team:${var.team}"]
}
```

Generic SLO:
```hcl
resource "datadog_service_level_objective" "availability" {
  name        = "${var.service} availability 99.9% (30d)"
  type        = "metric"
  description = "Successful requests / total requests"
  query {
    numerator   = "sum:trace.servlet.request.hits{env:${var.env},service:${var.service},!error:true}.as_count()"
    denominator = "sum:trace.servlet.request.hits{env:${var.env},service:${var.service}}.as_count()"
  }
  thresholds { timeframe = "30d"  target = 99.9  warning = 99.95 }
  tags = ["env:${var.env}", "service:${var.service}"]
}
```

Generic dashboard (skeleton):
```hcl
resource "datadog_dashboard" "service_overview" {
  title       = "${var.service} — overview"
  layout_type = "ordered"
  widget {
    timeseries_definition {
      title = "Requests / sec"
      request { q = "sum:trace.servlet.request.hits{service:${var.service},env:${var.env}}.as_rate()" }
    }
  }
  widget {
    timeseries_definition {
      title = "p95 latency"
      request { q = "p95:trace.servlet.request.duration{service:${var.service},env:${var.env}}" }
    }
  }
  # ... errors, saturation (CPU, memory, GC), dependencies, top endpoints
}
```

### 18.2 Datadog Operator CRDs
For teams that want app + monitors in the same manifest:
```yaml
apiVersion: datadoghq.com/v1alpha1
kind: DatadogMonitor
metadata:
  name: <service>-error-rate
spec:
  name: "[<env>] <service> error rate"
  type: metric alert
  query: "sum(last_5m):( ... ) > 0.01"
  message: "@team-<team> runbook: <url>"
  tags: ["env:<env>", "service:<service>"]
```
Reconciled by the Operator into Datadog via the API.

### 18.3 Conventions
- **Naming**:
  - Monitors: `[<env>] <service> — <SLI> <condition> (<window>)`.
  - Dashboards: `<domain> — <service>` (overview), or
    `<domain> — <capability>` (cross-service).
- **Ownership**:
  - Tag every resource with `team:<team>`, `service:<service>`, `env:<env>`.
  - Route notifications to `@team-<team>` handles (Slack channel, PagerDuty
    schedule, opsgenie team).
- **Priority levels** (P1–P5): reserve P1 for user-visible impact.
  Use monitor **Priority** so the incident tool knows to page vs email.
- **Recovery thresholds**: always set separately from trigger threshold
  (hysteresis) — else you get flapping.
- **No-data handling**: for user-facing SLOs, `notify_no_data = true`
  with a generous `no_data_timeframe` so a metrics outage doesn't page.
  For low-volume services, prefer `evaluation_delay` to avoid false alarms.

### 18.4 SLO methodology
- Prefer **metric-based** SLOs — they compose (multi-service, multi-region).
- Track **burn-rate** alerts, not raw SLO threshold. Classic multi-window
  multi-burn-rate:
  - Fast: 2% error budget burned in 1h → page.
  - Slow: 5% burned in 6h → ticket.
- Publish SLO status on the Service Catalog; make it visible to product
  teams to inform prioritization.

---

### 18A. Dashboards — UI walkthrough & structuring

Everything in this subsection is "click here, then here". The Terraform
equivalent for each artifact appears at the end so you can round-trip
UI work into Git.

#### 18A.1 Creating a dashboard

1. Left nav → **Dashboards** → **New Dashboard** (top right).
2. Enter a title following the naming convention
   (`<domain> — <service>` or `<domain> — <capability>`, see §24.3).
3. Choose a **layout mode**:
   - **Ordered** — auto-arranges widgets top-to-bottom; responsive; the
     default and best choice for most service dashboards.
   - **Free** — pixel-precise placement; use only for NOC-wall / TV
     displays where layout stability matters more than responsiveness.
   - **Powerpack** — a *reusable widget group* you can drop into any
     dashboard (created from the Powerpacks tab). Great for a canonical
     "RED metrics for a Java service" block.
4. Click **Create Dashboard**.
5. Add the mandatory metadata (right sidebar, "Configure"):
   - **Description** — one-paragraph purpose statement.
   - **Team** / **owner** — matches your ownership taxonomy.
   - **Tags** — `env`, `service`, `team`, `tier`, `runbook_url`.

#### 18A.2 Adding widgets

1. Click **+ Add Widgets** (top).
2. Filter the widget picker by pillar (Timeseries, Query Value, Top List,
   Heatmap, Distribution, Table, Log Stream, Trace/Service Map, SLO
   Summary, iframe, Note, Group, Powerpack, Free Text, Image).
3. In the widget editor:
   - **Graph your data** — pick the data source (Metrics, APM, Logs,
     RUM, Events, SLOs, Live Processes, Network, Watchdog).
   - Build the query. In metric widgets, the query builder gives you
     `<aggregator>:<metric>{<filters>} by {<grouping>}.<function>()`.
   - Add **template variable references** as filters (e.g.
     `env:$env, service:$service`, see §18A.4).
   - Add **formulas** and **functions** (rate, arithmetic, top N,
     forecast, anomaly, cumulative sum) in the right-hand panel.
   - Configure display: display type (line/area/bars), y-axis scale
     (linear/log/pow), thresholds, comparison to previous week/day.
   - Optionally add **markers** (horizontal SLO line at 99.9%) and
     **events overlay** (deploy markers via
     `sources:deploys tag:service:<svc>`).
4. **Save**.

#### 18A.3 Sections and grouping (the important part)

Datadog offers three ways to structure a dashboard into sections:

**a) Group widget (recommended default)**

A group is a container widget that holds other widgets and renders as a
collapsible section with its own header.

- Add via **+ Add Widgets → Group**.
- Give it a heading (e.g. `Latency`, `Traffic`, `Errors`, `Saturation`
  — the classic RED/USE breakdown).
- Choose a background color (`vivid`, `neutral`) — colors are a coarse
  signal, use them sparingly.
- Drag widgets into the group. Reorder by drag-and-drop.
- **Collapse** the group with the caret to hide detail when not needed.
  Collapsed state is per-user, not per-dashboard.

Recommended per-service dashboard structure:

```
[Group: Overview]           <- SLO summary, request rate, error rate, p95 latency
[Group: Traffic]            <- RPS by endpoint, top endpoints, request size
[Group: Errors]             <- error rate by endpoint, top errors, error log stream
[Group: Latency]            <- p50/p95/p99 by endpoint, DB & downstream latency
[Group: Saturation]         <- CPU, memory, GC, thread count, connection pools
[Group: Dependencies]       <- downstream service latency + error rate, service map embed
[Group: Deploys & versions] <- deploy events overlay, version comparison table
[Group: Runbooks & Links]   <- Note widgets linking to runbooks, dashboards, code
```

**b) Tabbed group**

A **Group** can be switched from **Expandable** to **Tabbed** mode
(gear icon on the group → **Display as Tabs**). Each child widget
becomes a tab. Useful when you have many high-cardinality views (e.g.
one tab per region) and want to save vertical space.

**c) Note / Header widgets**

- **Note widget** (`+ Add Widgets → Note`) — renders Markdown. Use it
  for section headings *outside* groups, links to runbooks, ownership
  banners, or a "What is this dashboard for?" paragraph at the top.
- Notes support **Markdown**, **variables** (`$env`), and background
  colors (`red`, `yellow`, `green`, `gray`, `white`, `blue`, `pink`,
  `orange`, `purple`, `vivid_*`).
- A red note at the top saying "**PROD — changes require review**" is a
  simple, effective guardrail.

**d) Powerpacks (reusable groups)**

- Build a group once (e.g. "Standard JVM saturation panel"), then
  **Save as Powerpack** (group menu → Save as Powerpack).
- Drop the Powerpack into any dashboard via
  **+ Add Widgets → Powerpack → <name>**.
- Bound template variables inside the Powerpack automatically hook to
  the host dashboard's variables.

#### 18A.4 Template variables

Template variables let one dashboard serve many services/envs.

1. Top of dashboard → **+ Add Variables**.
2. For each variable specify:
   - **Name** (e.g. `env`, `service`, `region`).
   - **Default value** (e.g. `prod`).
   - **Available values** — either "auto" (Datadog scans for the tag) or
     a fixed list.
3. Reference in widget queries as `$env`, `$service`, `$region`.
4. **Dependent variables**: set a variable's "Available values" filter to
   another variable (e.g. `service` list is scoped to `env:$env`) so
   pickers narrow correctly as the user drills in.
5. Persist the current selection to the URL for shareable deep-links.

#### 18A.5 Widget catalog — when to use what

| Widget | Best for | Avoid when |
| --- | --- | --- |
| **Timeseries** | Trends over time (rate, latency, saturation) | You need a single "current" number → use Query Value |
| **Query Value** | Big KPI at a glance (error rate now, RPS now) | You want history → use Timeseries or Sparkline |
| **Top List** | "Top 10 endpoints by latency" | Long-tail distributions → use Table with paging |
| **Table** | Multi-column comparison (endpoint × p50 × p95 × errors) | Only two columns → Top List is denser |
| **Heatmap** | Distribution of values across many series (e.g. latency across all hosts) | Low series count → Timeseries is clearer |
| **Distribution** | Percentile latency across a service (correct global percentiles from distribution metrics) | Metric is a histogram, not a distribution — percentiles will be wrong |
| **Log Stream** | Live tail of matching logs inside a dashboard | Long-term analysis → open Log Explorer |
| **Log / APM Query Value** | Count of matching logs/traces (e.g. errors last 5m) | You need a graph — use Timeseries |
| **SLO Summary** | Current SLO status and error budget on a service overview | You need SLO trend history → use the SLO alert query `error_budget("<slo_id>").over("30d")` in a Timeseries |
| **Service Map** | Dependency picture embedded in a service dashboard | Cross-org overview → use Service Catalog |
| **Hostmap** | Fleet health at a glance (color by CPU, size by mem) | You care about individual hosts → Table |
| **Change** | "This week vs last week" comparison for a KPI | Continuous trend needed → Timeseries |
| **Alert Graph / Alert Value** | Embed a specific monitor's evaluation graph | Alert isn't defined yet → build the monitor first |
| **Note** | Section headings, runbook links, ownership banners | Data content — Notes render Markdown only |
| **Iframe** | Embed an external URL (build status, external status page) | Sensitive content — iframe target is world-visible if the dashboard is shared |
| **Free Text** | Very short static labels | You need Markdown or links → use Note |
| **Image** | Team/service logo (optional cosmetics) | — |
| **Group** | Sectioning; collapsible/tabbed containers | Single widget — no group needed |
| **Powerpack** | Reusing a proven widget block across dashboards | One-off layout |

#### 18A.6 Sharing & consumption

- **Public read-only URL** — dashboard menu → **Share** → **Generate
  Public URL**. Anyone with the link can view (no PII/data should be on
  a publicly shared dashboard). Toggle **Allow selection of template
  variables** so viewers can filter.
- **Embed in wiki / Notion** — same as Public URL but scoped to an
  iframe URL.
- **Scheduled reports** — dashboard menu → **Schedule Report** → email
  PDF/PNG on a cron. Useful for weekly ops reviews without giving
  Datadog seats to every stakeholder.
- **Read-only role** — restrict edit rights with **Restriction Policies**
  (menu → Configure → Permissions) so a canonical dashboard cannot be
  accidentally modified.

#### 18A.7 UI → code round-trip

1. In the UI, dashboard menu → **Export Dashboard JSON**.
2. Copy JSON into a Terraform `datadog_dashboard_json` resource:
   ```hcl
   resource "datadog_dashboard_json" "service_overview" {
     dashboard = file("${path.module}/dashboards/service_overview.json")
   }
   ```
   `datadog_dashboard_json` accepts the raw exported JSON as-is,
   sidestepping the need to translate every widget block into HCL.
3. Alternatively use `datadog_dashboard` (typed HCL) for dashboards you
   want to review as code diffs (see §18.1). Rule of thumb: UI-designed
   → `datadog_dashboard_json`; code-first → `datadog_dashboard`.
4. Commit the JSON file to Git. Subsequent UI edits should be exported
   and PR'd back — or disable UI edit via a Restriction Policy.

---

### 18B. Monitors — UI walkthrough

#### 18B.1 Creating a monitor

1. Left nav → **Monitors** → **New Monitor**.
2. Pick a **monitor type** (matrix below).
3. Define the **query / condition** in the visual builder.
4. Set **thresholds** (critical, warning, and separate recovery
   thresholds — always).
5. Write the **notification message** (Markdown + variables + @-handles
   + conditional blocks).
6. Configure **advanced options** (evaluation delay, no-data handling,
   auto-resolve, renotification, priority).
7. **Tag** the monitor (`env`, `service`, `team`, `tier`).
8. **Test Notifications** to fire a sample; then **Save**.

#### 18B.2 Monitor types

| Type | Use when |
| --- | --- |
| **Metric** | Threshold on any metric (`sum:trace.…`, `avg:system.cpu.user`) — the workhorse |
| **APM** | Error rate / latency / hits on a service or endpoint |
| **Log** | Log line count matches (`status:error service:X`) |
| **Anomaly** | Value deviates from historical seasonal pattern |
| **Forecast** | Value will cross threshold in N hours (disk fill, license expiry) |
| **Outlier** | One host/instance behaves differently from its peers |
| **Composite** | Boolean of other monitors (`A && B`, `A && !C`) |
| **SLO** | Error budget burn (recommended: multi-window multi-burn-rate) |
| **Process** | Live Process count/state on a host |
| **Network / TCP** | Endpoint reachability, packet loss |
| **Event** | A specific event stream event appears (deploy, config change) |
| **Watchdog** | Datadog's ML-detected anomalies |
| **Real User (RUM)** | Frontend error/perf breach |
| **Synthetics** | Managed API/browser test failing from N locations |
| **CI Pipelines / Tests** | Pipeline duration / flaky test rate |
| **Audit Trail** | Sensitive Datadog action performed |
| **DBM** | Query regression on a normalized query |

#### 18B.3 Query builder patterns

Metric monitor evaluation string looks like:
```
<space aggregation>(<time window>):<query> <operator> <threshold>
```
- **Space aggregation**: `sum`, `avg`, `min`, `max` across the selected
  tag groupings.
- **Time window**: `last_5m`, `last_15m`, `last_1h`, or a custom range.
- **Operator**: `>`, `>=`, `<`, `<=`.
- **Threshold**: numeric.

Common templates:

```
# High-priority error rate
avg(last_5m):
  ( sum:trace.http.request.errors{env:prod,service:$service}.as_count()
  / sum:trace.http.request.hits{env:prod,service:$service}.as_count() ) > 0.01

# Absolute error spike
sum(last_5m):sum:trace.http.request.errors{env:prod,service:$service}.as_count() > 50

# p95 latency
avg(last_10m):p95:trace.http.request.duration{env:prod,service:$service} > 500

# Anomaly (Watchdog-style)
avg(last_1h):anomalies(sum:orders.checkout.attempts{env:prod}.as_rate(), 'agile', 3) >= 1

# Composite: only page if BOTH error rate high AND deploy in last hour
```

#### 18B.4 Notification message templating

The message field is Markdown with mustache-style variables and
conditional blocks. Anatomy of a good message:

```
{{#is_alert}}
**CRITICAL**: {{service.name}} error rate {{value}}% > {{threshold}}% (env: {{env.name}}).

**Impact**: user-facing checkout failures.
**Runbook**: https://runbooks.example/monitors/{{alert_id}}
**Dashboard**: https://app.datadoghq.com/dashboard/abc-123?tpl_var_service={{service.name}}
**APM Live**: https://app.datadoghq.com/apm/traces?query=env%3Aprod%20service%3A{{service.name}}%20status%3Aerror

@slack-ops-alerts @pagerduty-payments-p1
{{/is_alert}}

{{#is_warning}}
**WARNING**: {{service.name}} error rate {{value}}% (< critical {{threshold_critical}}%).
@slack-payments-team
{{/is_warning}}

{{#is_recovery}}
Recovered. {{service.name}} error rate back to {{value}}%.
@slack-payments-team
{{/is_recovery}}

{{#is_no_data}}
No data for {{service.name}} error rate in the last {{last_triggered_at_epoch}}.
Investigate agent or metric emission before assuming service is healthy.
@slack-payments-team
{{/is_no_data}}
```

Key mustache blocks:
- `{{#is_alert}}...{{/is_alert}}` — critical firing.
- `{{#is_warning}}...{{/is_warning}}` — warning firing.
- `{{#is_recovery}}...{{/is_recovery}}` — critical recovered.
- `{{#is_warning_recovery}}...{{/is_warning_recovery}}` — warning recovered.
- `{{#is_no_data}}...{{/is_no_data}}` — no data received.
- `{{#is_alert_to_warning}}...{{/is_alert_to_warning}}` — de-escalation.

Common variables:
- `{{value}}` — current metric value.
- `{{threshold}}`, `{{threshold_critical}}`, `{{threshold_warning}}`.
- `{{env.name}}`, `{{service.name}}`, `{{host.name}}`, `{{kube_namespace.name}}`
  — the tag value that triggered (available when grouped by that tag).
- `{{alert_id}}`, `{{alert_title}}`, `{{last_triggered_at}}`.
- `{{first_triggered_at_epoch}}` — for calculating incident duration.

**Rule**: every monitor message must include (a) a one-line human
summary, (b) impact, (c) a runbook link, (d) a dashboard link, (e)
`@-handles` scoped by severity.

#### 18B.5 Multi-alert (grouped) monitors

Toggle **Multi Alert** and pick tag(s) to group by (e.g. `service`,
`env`). One monitor definition then evaluates independently per tag
value and pages the right team. Preferred over defining N near-identical
monitors.

#### 18B.6 Advanced options

- **Evaluation delay** — wait N seconds before evaluating, to allow
  late-arriving points (metrics from far-away regions).
- **New host delay** — grace period before alerting on newly-tagged
  hosts (default 300s).
- **No-data timeframe** — window before firing a "no data" alert; set
  to `>= 2×` the metric flush interval.
- **Auto-resolve** — clear the alert after N hours if it stops
  evaluating (avoids stale alerts on decommissioned resources).
- **Renotification** — re-page every N minutes if not acknowledged
  (typical: 60 min for P1, off for P3).
- **Priority** (P1–P5) — feeds incident/paging tools' routing rules.
- **Include tags in message** — auto-appends triggering tags to the
  alert text.
- **Restriction Policies** — who can edit this monitor.

#### 18B.7 Downtimes and muting

- **Scheduled downtime** — Monitors → **Manage Downtime** → **Schedule
  Downtime**. Scope by tag (`env:staging`, `service:payments`,
  `deploy:in_progress`). Recurring downtimes for known maintenance
  windows.
- **Ad-hoc mute** — from a firing monitor's page, "Mute for 1h /
  4h / until fixed". Always attach a reason; audit trail keeps it.
- **Global tag-based downtime** — mute all monitors tagged
  `env:staging` during a load test.

Automate downtimes from CI: your deploy pipeline can call
`datadog-ci` or the Datadog API to mute a service's monitors during a
known-risky rollout window, then unmute.

---

### 18C. Notification channels (Slack, Teams, PagerDuty, OpsGenie, Email, Webhooks)

Notifications are addressed via `@`-handles in monitor messages. Every
handle maps to an *integration* installed at the org level. This section
walks you through each integration's setup.

#### 18C.1 Slack

**One-time integration install**:

1. Datadog UI → **Integrations** → search **Slack** → **Install**.
2. In the Slack tile, click **Add Slack Workspace** → you're redirected
   to Slack's OAuth screen.
3. In Slack, choose the workspace and click **Allow**. Datadog installs
   the **Datadog Slack app** into that workspace.
4. Back in Datadog, the workspace appears with a friendly name (e.g.
   `acme-corp`). This name becomes part of every handle.
5. Click **Add Channel** and pick the target Slack channels. Add
   *every* channel you plan to route to (public and private — for
   private channels, first invite the Datadog Slack app with
   `/invite @Datadog` inside Slack).
6. For each channel, configure display options:
   - **Show snapshot** — attach the monitor's graph image (recommended
     on for humans, off on very high-volume channels).
   - **Show tags** / **Show notified handles** / **Include @-mentions
     as native Slack mentions** — enable so `<!here>` / `<@user>` /
     `<!subteam^SUBTEAM>` in the message render correctly.
   - **Notify on Recovery / Re-notify / No Data** — usually all on.
7. Save.

**Handle syntax in monitor messages**:
```
@slack-<workspace-name>-<channel-name>
```
Examples:
```
@slack-acme-corp-ops-alerts
@slack-acme-corp-payments-team
@slack-acme-corp-payments-incidents
```

**Per-priority routing pattern** — use Datadog's built-in priority blocks
in the monitor message:
```
{{#is_alert}}
{{#is_priority 'P1'}}@slack-acme-corp-payments-incidents @pagerduty-payments{{/is_priority}}
{{#is_priority 'P2'}}@slack-acme-corp-payments-team{{/is_priority}}
{{#is_priority 'P3'}}@slack-acme-corp-payments-noise{{/is_priority}}
{{/is_alert}}
```
The monitor's **Priority** field (P1–P5) drives which block fires.

**Rich formatting inside Slack messages**:
- **`<!here>`** — pings currently active users in the channel.
- **`<!channel>`** — pings everyone (use sparingly).
- **`<@U0123ABC>`** — pings a specific user (Slack member ID).
- **`<!subteam^S0123XYZ>`** — pings a Slack user group (recommended:
  create a `payments-oncall` group and page it instead of individuals).
- Markdown: `*bold*`, `_italic_`, `~strike~`, `` `code` ``, code
  blocks, and Datadog auto-renders monitor-status colors.

**Multiple Slack workspaces**:
- Add each workspace to the Slack integration; handles are qualified
  by workspace name.
- If the same channel name exists in multiple workspaces, the
  workspace prefix disambiguates.

**When to use a Slack webhook instead**:
- You need to post to a workspace *outside* your Slack integration's
  scope, or you need very custom formatting. Create an **Incoming
  Webhook** in Slack, then wire it up as a **generic webhook**
  integration (§18C.5) and reference `@webhook-<name>`.

#### 18C.2 Microsoft Teams

1. Integrations → **Microsoft Teams** → Install.
2. In Teams, add the **Datadog** app to the target team.
3. Configure the connector; copy the generated **connector URL** into
   the Datadog Teams integration tile, mapped to a channel name.
4. Handle: `@teams-<channel-name>`.
5. Same message templating rules as Slack; Teams renders Datadog's
   MessageCard adaptive card.

#### 18C.3 PagerDuty

1. In PagerDuty → **Services** → your service → **Integrations** → add
   a **Datadog** integration → copy the **Integration Key**.
2. In Datadog → Integrations → **PagerDuty** → **Add New Service** →
   paste the key, give it a **Service Name** (e.g. `payments-p1`).
3. Handle: `@pagerduty-<service-name>` (e.g. `@pagerduty-payments-p1`).
4. Alert priority mapping: PagerDuty escalation policy on the service
   determines who gets paged. Keep separate services per priority:
   - `payments-p1` → 24/7 pager, immediate.
   - `payments-p2` → business hours pager.
   - `payments-p3` → ticket queue, no page.
5. **Auto-resolve** on recovery: enable per PagerDuty service if
   monitors are noisy; disable if you want humans to explicitly ack.

#### 18C.4 OpsGenie

1. In OpsGenie → **Teams** → target team → **Integrations** → **Datadog**
   → generate an **API Key**.
2. In Datadog → Integrations → **OpsGenie** → paste key, name the
   integration (e.g. `payments-oncall`).
3. Handle: `@opsgenie-<name>`.
4. OpsGenie routing rules on the team then decide who to page.

#### 18C.5 Email

- Handle: `@user@example.com` (plain email address).
- For teams: create a **distribution list** and page
  `@payments-team@example.com`.
- Rich HTML is rendered. Do not rely on email as the primary channel
  for P1 — inbox latency is real.

#### 18C.6 Generic webhooks (JIRA, ServiceNow, custom)

Useful for auto-creating tickets, posting to non-integrated ChatOps,
or triggering runbook automation.

1. Datadog → Integrations → **Webhooks** → **New**.
2. Fields:
   - **Name** — e.g. `jira-payments-create-ticket`.
   - **URL** — target endpoint.
   - **Payload** — JSON template with monitor variables:
     ```json
     {
       "summary": "$EVENT_TITLE",
       "description": "$EVENT_MSG\n\nAlert: $LINK",
       "priority": "$PRIORITY",
       "tags": $TAGS
     }
     ```
   - **Custom Headers** — auth headers (`Authorization: Bearer …`).
3. Retries: Datadog retries 5xx responses a few times; design your
   receiver to be idempotent (dedupe on `$ALERT_ID`).
4. Handle: `@webhook-<name>`.

Common targets:
- **JIRA / ServiceNow** — auto-open ticket on P2/P3 alerts.
- **Slack workspace outside main integration** — Slack Incoming Webhook.
- **CI/CD tool** — trigger a rollback pipeline on deploy-related alerts.
- **Runbook automation** (Rundeck / StackStorm / Ansible AWX) —
  self-healing playbooks (restart, scale up, drain).

#### 18C.7 Notification routing patterns

| Priority | User-visible impact | Route to |
| --- | --- | --- |
| **P1** | Customers affected now | `@pagerduty-<svc>-p1` + `@slack-<ws>-<svc>-incidents` + `@webhook-open-jira` |
| **P2** | SLO burning; user impact possible | `@pagerduty-<svc>-p2` + `@slack-<ws>-<svc>-team` |
| **P3** | Nuisance / capacity / hygiene | `@slack-<ws>-<svc>-noise` + `@webhook-open-jira` |
| **P4/P5** | Informational | `@slack-<ws>-<svc>-info` only |

Also: **do not page on staging/dev by default.** Make monitor scope
`env:prod` explicit, and use a wildcard "everything in staging goes to
`@slack-<ws>-staging-noise`" as a safety net.

#### 18C.8 Silencing storms

- **Composite monitors**: if X and Y always fire together, wrap them in
  a composite that pages once.
- **Renotification off** for anything that isn't a page (renotify pages
  users; it should never wake anyone up for a ticket-tier alert).
- **Priority-based routing** — the P1/P2/P3 split above prevents a P3
  from waking on-call.

---

### 18D. SLO widgets & Service Catalog surfaces

#### 18D.1 SLO widgets on dashboards

- **SLO Summary widget** — pick one or more SLOs, choose a timeframe
  (`7d`, `30d`, `90d`), display "Status" (compliant / warning /
  breached) with a big status color. Best placed at the top of a
  service dashboard's Overview group.
- **SLO List widget** — grid of many SLOs across services; use on a
  team-level dashboard for a portfolio view.
- **Error budget trend** — build a Timeseries widget using the SLO alert
  query language: `error_budget("<slo_id>").over("30d")` to see budget
  burn over time. This is the same expression used by SLO alerts.
- **Burn-rate as Query Value** — `burn_rate("<slo_id>").over("1h")` for
  short-window fast-burn, and `.over("6h")` for slow-burn (see §18.4).

Publish SLO IDs and dashboard URLs alongside the SLO definition in Git
so the wiring is discoverable.

#### 18D.2 Service Catalog

The **Service Catalog** (Datadog nav → Service Catalog) is the source
of truth per service. For each service, populate:

- **Owner / Team** — routes ownership across UI features.
- **Tier** — `0`/`1`/`2` — priority for SLO reviews.
- **On-call** — link to PagerDuty/OpsGenie schedule.
- **Runbooks** — URLs.
- **Dashboards** — pin the primary service dashboard.
- **Documentation** — Confluence/Notion pages.
- **Repositories** — source code links.
- **Contacts** — Slack channel, email list.

Define this as a `service.datadog.yaml` file in each repo (Schema v2.2+):

```yaml
schema-version: v2.2
dd-service: <service-name>
team: <team>
application: <domain>
tier: "1"
lifecycle: production
contacts:
  - type: slack
    contact: https://acme-corp.slack.com/archives/C0123456
  - type: email
    contact: payments-team@example.com
links:
  - name: Runbooks
    type: runbook
    url: https://runbooks.example/services/<service-name>
  - name: Repository
    type: repo
    url: https://github.com/acme/<service-name>
  - name: Overview Dashboard
    type: dashboard
    url: https://app.datadoghq.com/dashboard/abc-123
integrations:
  pagerduty:
    service-url: https://acme-corp.pagerduty.com/service-directory/PXYZ123
tags:
  - "env:prod"
  - "team:<team>"
```

Commit to each service's repo; Datadog picks it up via the GitHub
integration or via `datadog-ci service definition upload` in CI. From
that point on, every APM/log/metric surface for the service shows the
right on-call, runbook, and owner.

#### 18D.3 Embedding catalog data in dashboards

- **Service Catalog widget** (widget picker → **Service Summary**) —
  drop a service card into a dashboard; renders owner, tier, on-call,
  linked dashboards.
- **Note widget templated with variables** — e.g. include a
  `{{service.name}} — owned by team-{{team.name}} — [Runbook](…)` header
  at the top of a service dashboard that uses `service` as a template
  variable.

The result: any first responder opening a dashboard sees, above the
graphs, *who owns this, where the runbook is, and who is on-call right
now.*



## 19. CI/CD Integration

### 19.1 CI Visibility
Datadog CI Visibility ingests test and pipeline data:
- **Pipeline visibility**: install the CI provider integration (GitHub
  Actions, GitLab CI, Jenkins, CircleCI, Buildkite, Azure Pipelines) or
  wrap each step with `datadog-ci`. You get pipeline duration trends,
  flaky step detection, cost attribution.
- **Test optimization**: language SDKs (`ddtrace` for Python/JS/Java/etc.)
  instrument the test runner and emit per-test spans → detect flakes,
  slow tests, and coverage regressions.
- **Intelligent Test Runner**: skip tests unaffected by a diff (requires
  code coverage upload).

Wire commands (generic):
```bash
datadog-ci trace --no-fail -- <build-command>
datadog-ci junit upload --service <service> ./test-results/**/*.xml
datadog-ci sourcemaps upload --service <service> --release-version $VERSION ./dist
```

### 19.2 Deployment tracking
Post a deploy marker on every prod release:
```bash
datadog-ci deployment mark \
  --service <service> --env prod \
  --revision <git-sha> --tags "team:<team>"
```
Deploy markers overlay dashboards (vertical lines) and feed the
**Deployment Tracking** view — indispensable for "did that deploy cause
the regression?"

Set `DD_VERSION` on the runtime to the same revision; APM will show a
**Version comparison** widget out of the box.

### 19.3 Source code integration
Configure the **GitHub/GitLab/Bitbucket integration** with a repo + branch
mapping. Datadog then rewrites APM stack traces into clickable links to
the exact commit/file/line.

### 19.4 Change failure alerting
Automated pipeline that:
1. Watches for a spike in error rate / latency SLO burn within N minutes of
   a deploy marker.
2. Correlates by service + version.
3. Auto-creates an incident with the offending commit in the timeline.

Wire via a Datadog Workflow (Datadog product) or a Monitor + webhook to
your CD tool triggering rollback.

---

## 20. Observability Workflow & Runbooks

### 20.1 The alert-to-remediation path
Every alert must resolve to an action. The standard journey:

1. **Monitor fires** (e.g. burn-rate on availability SLO).
2. **Runbook link** in the monitor message opens.
3. **Service overview dashboard** for `service:X env:prod` shows RED
   metrics + saturation, with the deploy marker overlaid.
4. **APM Live Search** or **Retention filter** shows the failing traces;
   flame graph pinpoints the slow/erroring span.
5. **Correlated logs** open one click from the span (log-trace correlation).
6. **Profiler** (if enabled) shows CPU/allocation regression by
   endpoint + version.
7. **Runbook** contains the remediation steps (rollback, feature flag,
   scale, restart, config change).

Design monitors and dashboards around this journey. Anything that costs
more than 2 clicks in an incident should be rebuilt.

### 20.2 Incident management
Datadog Incidents (or a companion tool like PagerDuty/OpsGenie/FireHydrant)
should:
- Auto-open on P1/P2 monitors.
- Pull in related monitors, dashboards, deploy markers, and recent config
  changes automatically.
- Have a status page hook.
- Enforce a postmortem template (Datadog **Notebooks** work well as the
  living document).

### 20.3 Runbook standard
Runbooks are Markdown pages (in Confluence, Notion, or Git). Minimum
schema:
```
# <Alert name>

## Summary
What this alert means in one sentence.

## Impact
Who/what is affected; user-visible symptoms.

## Diagnosis
- Dashboard: <link>
- Common causes: 1) …, 2) …, 3) …
- Queries: <APM / Logs / Metrics links>

## Mitigation
Ordered steps to restore service. Include exact commands.

## Post-incident
- Metrics to verify recovery
- Postmortem template link
```

Every monitor's `message` links to its runbook. Every runbook link is
tested in a monthly game-day.

---

## 21. Multi-Region & Disaster Recovery

### 21.1 Regional isolation of agents
- Agents in region A ship to the same Datadog site as agents in region B —
  Datadog is regionally hosted, not multi-region-active-active from your
  side.
- Tag every agent with `region:<r>` and `availability_zone:<az>` so
  dashboards can split by region.

### 21.2 Cross-region telemetry consistency
Standardize `env`/`service`/`version` tags across regions so a single
monitor query aggregates correctly. Avoid region-scoped service names
(`payments-eu` vs `payments-us`) — use `service:payments`, `region:eu-1`.

### 21.3 Datadog backend outage — fail-open behavior
- Agents buffer to **disk** during intake outages (see §17.5).
- Alerts you care about during a Datadog outage must have a **secondary
  path**: a synthetic HTTP monitor from CloudWatch/Stackdriver hitting a
  known-good service endpoint and paging via a different provider is
  common.
- Publish a "Datadog degraded" runbook: which alerts are silenced, what
  compensating dashboards exist, how long the buffer will hold before
  data loss.

### 21.4 Disaster recovery for the Datadog install itself
- **Everything as code** (agents, monitors, SLOs, dashboards, pipelines,
  indexes) — a full org can be re-provisioned into a fresh org from Git.
- **Archives** in your own object storage — you own historical logs
  regardless of what happens to your Datadog subscription.
- **Metric backup** is not a thing on the Datadog side; if your business
  requires it, dual-emit critical metrics to Prometheus/InfluxDB via a
  secondary registry.
- **Access recovery**: at least two org admins with hardware MFA, plus a
  documented break-glass account owned by security.

### 21.5 Region migration
Migrating from one Datadog site to another is a re-ingestion problem:
- Stand up new agents pointing to the new site (dual-emit for cutover).
- Rebuild dashboards/monitors via Terraform (change `api_url`).
- Rehydrate archived logs into the new site if you need continuity.
- Retire the old site once teams have moved and no dashboards reference it.

---

## 22. Troubleshooting

### 22.1 First-response commands
| Situation | Command |
| --- | --- |
| General health | `agent status` |
| One check failing | `agent check <name>` |
| Config not taking effect | `agent configcheck`; then restart |
| Package for support | `agent flare <ticket-id>` |
| Cluster Agent status | `datadog-cluster-agent status` |
| Cluster checks distribution | `datadog-cluster-agent clusterchecks` |
| Trace agent stats | `curl http://localhost:8126/info` |
| Live DogStatsD stats | `agent dogstatsd-stats` |
| Live agent config | `agent config` |
| Increase log level | `agent config set log_level debug` (revert with `unset`) |

### 22.2 Common failure modes

**"Metrics not appearing"**
- `agent status` — is the forwarder submitting? Any 4xx from intake?
- Wrong `DD_SITE`? Metrics land in an org you can't see.
- Wrong API key? Look for `API Key ending in ... is invalid` in agent log.
- Metric name filtered out by `metric_filters` or by an org-level metric
  restriction.

**"High agent CPU / memory"**
- Check number of scheduled checks (`agent status`) — a runaway
  autodiscovery template can multiply.
- Container tag cardinality via `agent tagger-list` — huge tag counts on
  short-lived pods indicate a labelling bug.
- On JMX: too many beans in `conf`. Prune.

**"DogStatsD dropping packets"**
- If UDP: switch to UDS. Full stop.
- If UDS: increase `dogstatsd_queue_size`,
  `dogstatsd_pipeline_count`, and per-client buffer. Enable
  `dogstatsd_metrics_stats_enable` for diagnostic detail.

**"Traces missing / connection refused on 8126"**
- Prefer UDS end-to-end. On the **agent**: enable
  `DD_APM_RECEIVER_SOCKET=/var/run/datadog/apm.socket` (or Operator
  `features.apm.unixDomainSocketConfig.enabled: true`). On the **app
  tracer**: `DD_TRACE_AGENT_URL=unix:///var/run/datadog/apm.socket`.
  Do **not** put a socket path in `DD_AGENT_HOST` — it's host/IP only.
- If TCP: set `DD_APM_NON_LOCAL_TRAFFIC=true` on the agent when the
  application is in a different network namespace.

**"Log lines mis-parsed"**
- Live Tail with the raw filter to see what arrived.
- Test the grok pattern in the Pipeline UI (dry-run).
- Order matters — remappers must run after parsers that extract the field.

**"Autodiscovery not matching"**
- Pod annotation keys are case-sensitive and must include the exact
  container name (`ad.datadoghq.com/<container>.check_names`).
- `agent configcheck` will show whether AD scheduled the template.
- `kubectl get pod <p> -o yaml | grep ad.datadoghq.com` to verify
  annotations survived any mutating webhooks.

**"HPA not scaling on Datadog metric"**
- `datadog-cluster-agent status` — is the external metrics server healthy?
- Check RBAC: HPA controller needs `get` on `external.metrics.k8s.io/*`.
- Metric query must return a finite value in the last query window.
  Use `sum:...` with a time window to avoid NaN.

**"Clock skew"**
- Agent flags timestamps far in the past/future. Ensure NTP/chrony is
  healthy on every host.

**"DNS resolution to intake failing"**
- Datadog intake hostnames are dynamic; egress rules by hostname require a
  proxy that resolves at request time. Prefer PrivateLink or a wide CIDR
  allowlist refreshed from Datadog's IP ranges API.

### 22.3 Agent self-observability
Install the **Datadog Agent** dashboard from the integration tile. It
tracks:
- Forwarder queue depth, dropped payloads, retries.
- DogStatsD packets received, parsed, dropped.
- Trace agent traces/spans/errors sent + sampling decisions.
- Container agent scan latency.
- eBPF probe load status.

Set a monitor on `datadog.forwarder.transactions.dropped` and
`datadog.dogstatsd.client.packets_dropped` — these are early warnings
that data is being lost silently.

---

## 23. Upgrade & Lifecycle

### 23.1 Version compatibility
- **Agent minor versions** are backward-compatible for at least the
  documented support window (typically N-2).
- **Tracer ↔ Agent**: the tracer's protocol version must be supported by
  the agent. Datadog publishes a compatibility matrix per language.
- **Integration checks** are shipped inside the agent; upgrading the agent
  upgrades them.
- **Datadog Operator ↔ Agent**: the Operator manages a specific set of
  agent versions per Operator version. Upgrade Operator first, then the
  managed agent.

### 23.2 Rollout strategy
- **Canary a node pool** or a single cluster first. Watch:
  - Agent CPU/memory before/after.
  - Metric count delta (unexpected drops or explosions).
  - Trace hit-count delta.
  - Log ingest volume delta.
- Progress to the rest of production only after 24–48h of clean canary.
- **Rollback**: pin previous image digest; ensure both versions coexist
  briefly (they will).

### 23.3 Deprecations
- Datadog announces deprecations in the Release Notes at least one minor
  ahead. Subscribe.
- Track deprecated metric names in a **Log Restriction Query** or an
  internal linter (`metrics-summary` API + a script) so services can
  migrate before removal.

### 23.4 Tracer upgrades
- Coupled to app deploys — never a fleetwide "upgrade the tracer" event.
- Canary at the app level; use `DD_VERSION` to see the delta cleanly.
- Test in a lower environment first; some tracer versions change span
  operation names or default tags, which will break dashboards/monitors
  that filtered on the old names.

### 23.5 EOL & LTS
- Follow Datadog's published **agent LTS** cadence. LTS agents get
  security fixes for extended periods and are the correct target for
  regulated environments.
- For Kubernetes: the Operator itself has a version support policy; do
  not run more than one major behind.

---

## 24. Appendix

### 24.1 `DD_*` environment variable cheat sheet

| Var | Purpose |
| --- | --- |
| `DD_API_KEY` | API key (required) |
| `DD_SITE` | Backend site (`datadoghq.com`, `datadoghq.eu`, …) |
| `DD_HOSTNAME` | Override auto-detected hostname |
| `DD_TAGS` | Space-separated tags for all telemetry |
| `DD_ENV` / `DD_SERVICE` / `DD_VERSION` | Unified Service Tagging |
| `DD_LOG_LEVEL` | `debug` / `info` / `warn` / `error` |
| `DD_LOGS_ENABLED` | Enable log collection |
| `DD_APM_ENABLED` | Enable trace agent |
| `DD_APM_NON_LOCAL_TRAFFIC` | Accept traces from other hosts (K8s inter-pod) |
| `DD_APM_RECEIVER_SOCKET` | **Agent side** — UDS path for trace ingress |
| `DD_TRACE_AGENT_URL` | **App/tracer side** — `unix://<path>` for UDS, or `http://<host>:<port>` for TCP |
| `DD_DOGSTATSD_SOCKET` | UDS path for DogStatsD |
| `DD_DOGSTATSD_NON_LOCAL_TRAFFIC` | Accept DogStatsD from other hosts |
| `DD_DOGSTATSD_ORIGIN_DETECTION` | Enable per-container tagging on UDS |
| `DD_PROCESS_AGENT_ENABLED` | Live processes/containers |
| `DD_SYSTEM_PROBE_ENABLED` | Enable system-probe (NPM/USM/CWS) |
| `DD_KUBELET_TLS_VERIFY` | Verify kubelet cert (recommended) |
| `DD_CLUSTER_NAME` | Sets `kube_cluster_name` tag |
| `DD_CLUSTER_AGENT_ENABLED` | Node agent talks to DCA |
| `DD_CLUSTER_AGENT_AUTH_TOKEN` | Shared auth for agents ↔ DCA |
| `DD_ORCHESTRATOR_EXPLORER_ENABLED` | K8s object collection (DCA) |
| `DD_EXTERNAL_METRICS_PROVIDER_ENABLED` | HPA external metrics API |
| `DD_LOGS_CONFIG_FORCE_USE_HTTP` | Force HTTPS intake for logs (default is already HTTPS on modern agents) |
| `DD_LOGS_CONFIG_COMPRESSION_LEVEL` | 0–9 gzip level |
| `DD_TRACE_PROPAGATION_STYLE_EXTRACT` / `_INJECT` | Wire format(s) |
| `DD_TRACE_SAMPLE_RATE` | Head sampling percentage |
| `DD_TRACE_RATE_LIMIT` | Spans/sec ceiling per instance |
| `DD_PROFILING_ENABLED` | Continuous Profiler |
| `DD_RUNTIME_METRICS_ENABLED` | JVM/Node/Python runtime metrics via tracer |
| `DD_ECS_TASK_COLLECTION_ENABLED` | ECS metadata endpoint tags |
| `DD_EKS_FARGATE` | Adjust for Fargate constraints |

### 24.2 Reference tag taxonomy
Mandatory on every emitted datapoint / trace / log:
- `env`, `service`, `version`

Set by the agent/tagger (do not duplicate in code):
- `host`, `container_id`, `container_name`, `image_name`, `image_tag`,
  `kube_cluster_name`, `kube_namespace`, `kube_deployment`,
  `kube_stateful_set`, `pod_name`, `pod_phase`, `region`,
  `availability_zone`, `cloud_provider`, `account_id`.

Set by governance/ownership:
- `team`, `owner`, `tier` (`0`|`1`|`2`), `cost_center`,
  `data_classification` (`public`|`internal`|`confidential`|`restricted`).

Application-scoped (per operation):
- `operation`, `resource`, `endpoint`, `outcome`
  (`success`|`error`|`timeout`), `error_type`, `status_code_group`
  (`2xx`|`4xx`|`5xx`).

**Never** as tags: user IDs, emails, IPs, request/session IDs, full URLs.

### 24.3 Naming conventions
- **Metrics**: `<domain>.<subject>.<measurement>` — lowercase,
  dot-delimited, singular subject, unit suffix if not implicit
  (`_ms`, `_bytes`, `_count`).
- **Services**: kebab-case, stable over the service's lifetime.
- **Monitors**: `[<env>] <service> — <SLI> <condition> (<window>)`.
- **Dashboards**: `<domain> — <service>` or `<domain> — <capability>`.
- **SLOs**: `<service> <SLI> <target>% (<window>)`.
- **Tags**: lowercase keys, colon-separated values, no spaces, no
  unbounded values.

### 24.4 Sample DogStatsD Java snippet (generic)
```java
StatsDClient dsd = new NonBlockingStatsDClientBuilder()
    .prefix("orders")
    .hostname("/var/run/datadog/dsd.socket")
    .port(0)
    .constantTags(
        "env:" + System.getenv("DD_ENV"),
        "service:" + System.getenv("DD_SERVICE"),
        "version:" + System.getenv("DD_VERSION"))
    .enableTelemetry(true)
    .originDetectionEnabled(true)
    .aggregationFlushInterval(3000)
    .errorHandler(e -> LOGGER.warn("dogstatsd error", e))
    .build();

// Business event
dsd.increment("checkout.attempts", "outcome:success", "payment_method:card");
// Latency percentile
long start = System.nanoTime();
try { doWork(); }
finally {
    long ms = (System.nanoTime() - start) / 1_000_000;
    dsd.distribution("checkout.latency_ms", ms, "endpoint:/orders");
}
```

### 24.5 Sample Datadog Operator `DatadogAgent` (generic)
See §5.2 for the full example. Key production defaults:
- `unixDomainSocketConfig.enabled: true` for DogStatsD + APM.
- `admissionController.enabled: true` with `mutateUnlabelled: false`.
- `externalMetricsServer.enabled: true` if any HPA needs Datadog metrics.
- `priorityClassName: system-node-critical` on the node agent.

### 24.6 Sample Terraform (generic)
See §18.1 for monitor, SLO, and dashboard skeletons. Bundle per-service
via a Terraform module so a new service ships with a canonical set of
monitors (error rate, latency, saturation, deploy-freshness) and an
overview dashboard on day one.

### 24.7 Sample JMX config (generic)
See §7.3 for a full JVM `jmx` check that covers heap, non-heap, GC,
threads, and OS attributes. Store as a JSON file mounted into the agent
or inline as a pod annotation.

### 24.8 Glossary
- **Agent** — process(es) collecting telemetry in your environment.
- **APM** — Application Performance Monitoring (traces, service map).
- **AD** — Autodiscovery.
- **BAA** — Business Associate Agreement (HIPAA).
- **CSPM / CWS** — Cloud Security Posture Mgmt / Cloud Workload Security.
- **DBM** — Database Monitoring.
- **DCA** — Datadog Cluster Agent.
- **DSD / DogStatsD** — Datadog's StatsD-compatible metric protocol.
- **JMX Fetch** — Datadog's JMX-based Java bean collector.
- **NPM / USM** — Network / Universal Service Monitoring (eBPF).
- **PDB** — Kubernetes PodDisruptionBudget.
- **RED** — Rate / Errors / Duration.
- **RUM** — Real User Monitoring (browser/mobile).
- **SLI / SLO** — Service Level Indicator / Objective.
- **UDS** — Unix Domain Socket (preferred DSD/APM ingress).
- **USG** — Unified Service Tagging (`env`, `service`, `version`).

### 24.9 Further reading
- Official docs: `docs.datadoghq.com`
- Agent GitHub: `github.com/DataDog/datadog-agent`
- Datadog Operator: `github.com/DataDog/datadog-operator`
- Java tracer: `github.com/DataDog/dd-trace-java`
- DogStatsD Java client: `github.com/DataDog/java-dogstatsd-client`
- Terraform provider: `registry.terraform.io/providers/DataDog/datadog`

---

*End of guide.*
