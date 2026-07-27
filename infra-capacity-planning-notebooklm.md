# Infrastructure Capacity Planning — A Complete Guide
### From First Principles to a Real-World Case Study (Bus Booking Platform @ 5,000 bookings/second)

> **Audience:** Software engineers, SREs, tech leads, and engineering managers who need to size and operate large-scale distributed systems.
> **Goal:** After reading (or watching a video derived from this), you should be able to independently size any large system — from a napkin sketch to production-ready numbers — and defend every decision.

---

## Table of Contents

1. What Is Capacity Planning and Why It Matters
2. The Core Vocabulary (You Cannot Skip This)
3. The Universal Laws of Sizing (Little's Law and Friends)
4. Understanding Latency — Averages Lie, Percentiles Tell the Truth
5. CPU-Bound vs I/O-Bound Workloads
6. Stateless vs Stateful Services
7. Scaling Strategies — Vertical, Horizontal, Sharding, Replication
8. High Availability and Failure Domains
9. The Infrastructure Building Blocks
10. The 8-Step Capacity Planning Framework
11. End-to-End Case Study — Bus Booking Platform
12. Observability — Sizing Is Nothing Without Measurement
13. Common Pitfalls and Lessons from Production
14. Glossary
15. Final Recap

---

## 1. What Is Capacity Planning and Why It Matters

**Capacity planning** is the discipline of answering three questions before your users ever hit your system:

1. **How much load will we get?** (Traffic model)
2. **How much infrastructure do we need to handle it safely?** (Sizing)
3. **What happens when things fail or surge?** (Reliability + headroom)

Get it wrong in two directions:

- **Under-provisioned** → users see timeouts, error pages, abandoned carts, lost revenue, viral outages on social media.
- **Over-provisioned** → your cloud bill balloons, engineering leadership questions the team, and you still don't know your real limits.

Capacity planning is the bridge between **business expectations** (bookings per second, DAU, revenue targets) and **engineering reality** (pods, CPUs, gigabytes, IOPS). The best engineers make this bridge explicit, measurable, and defensible.

### Why it is hard

- Real systems have dozens of components; a bottleneck in one cascades into others.
- Traffic is not uniform — evenings, holidays, marketing campaigns, and viral events cause spikes 5–20× baseline.
- Cloud resources look infinite but have hidden limits (API rate limits, network throughput per instance, IOPS per volume).
- People often size for **average**, but systems die at the **peak of the peak**.

---

## 2. The Core Vocabulary (You Cannot Skip This)

Before any math, we agree on units. Sloppy vocabulary produces sloppy estimates.

### 2.1 RPS — Requests Per Second
The number of incoming requests a service handles every second. Also seen as QPS (queries per second) or TPS (transactions per second). This is the primary input to sizing.

### 2.2 Latency
The time a single request takes, measured end-to-end from client's perspective (or between two well-defined points). Reported in milliseconds (ms). Always ask: **latency at what percentile?** (See Section 4.)

### 2.3 Throughput
Requests completed per unit of time. Related to but not the same as RPS — RPS is the arrival rate; throughput is the completion rate. In steady state they equal each other. If throughput < RPS, requests queue and eventually fail.

### 2.4 Concurrency
Number of requests **in flight simultaneously**. A service that takes 100 ms per request handling 1,000 RPS has ~100 concurrent requests at any moment. This is what determines thread pools, connection pools, and memory footprint.

### 2.5 vCPU (Virtual CPU)
One hardware thread as exposed to your virtual machine or container. On Hyper-Threaded Intel/AMD chips, one physical core = 2 vCPUs. On ARM (AWS Graviton), one core = 1 vCPU. In Kubernetes, measured in millicores: `1000m = 1 vCPU`.

### 2.6 Memory
RAM allocated to a process. Split into:
- **Heap** — where your app allocates objects (JVM heap, V8 heap).
- **Off-heap** — direct byte buffers, native libraries, thread stacks.
- **Page cache** — OS-level file cache (invisible to your app but useful for DBs).
- **Overhead** — container runtime, sidecars, GC metadata.

### 2.7 IOPS (Input/Output Operations Per Second)
How many read/write operations a disk can perform. Critical for databases. A gp3 SSD on AWS defaults to 3,000 IOPS; NVMe local disks can do 500,000+. Distinct from **throughput** (MB/sec).

### 2.8 Utilization
Fraction of a resource's capacity being used. **Target for production: 60–70%**, never 100%. You always leave headroom for spikes, GC pauses, rolling deployments, and failure of one Availability Zone.

### 2.9 Pod, Node, Cluster (Kubernetes terms)
- **Pod** — one or more containers sharing network and storage; the deployment unit.
- **Node** — a virtual machine that runs pods.
- **Cluster** — the whole set of nodes managed by a control plane.

### 2.10 Availability Zone (AZ) and Region
- **Region** — a geographic area (e.g., `us-east-1`, `ap-south-1`).
- **AZ** — physically isolated data center within a region (typically 3 per region). Cross-AZ latency ≈ 1–2 ms; cross-region ≈ 50–200 ms.

### 2.11 SLI, SLO, SLA
- **SLI (Service Level Indicator)** — a metric you measure (e.g., "% of requests with latency < 300ms").
- **SLO (Service Level Objective)** — the internal target (e.g., "99.9% of requests under 300ms").
- **SLA (Service Level Agreement)** — the contractual promise to customers (usually weaker than the SLO; if you break it you pay).

---

## 3. The Universal Laws of Sizing

### 3.1 Little's Law (The Most Important Formula in Systems Engineering)

```
L = λ × W
```

Where:
- **L** = concurrent requests in the system
- **λ** (lambda) = arrival rate (RPS)
- **W** = average time each request spends in the system (latency)

**Why it matters:** given any two, you can compute the third. It lets you translate between RPS, latency, and required parallelism.

**Example:** A payment service receiving 10,000 rps where each call takes 500 ms:
```
L = 10,000 × 0.5 = 5,000 concurrent in-flight requests
```
You must have enough threads/pods to hold 5,000 requests open, or requests queue.

### 3.2 The Sizing Formula

For any horizontally scaled stateless service:

```
Pods = (Peak RPS) / (RPS per pod at target latency) / (target utilization)
```

- **Peak RPS** — highest expected load (not average).
- **RPS per pod** — measured via load test, not guessed.
- **Target utilization** — 0.6 to 0.7 (leaves headroom).

Then add:
- **+1 AZ worth of pods** (so losing an AZ doesn't tip you over).
- **+ N pods for rolling updates** (so a deploy doesn't degrade capacity).

### 3.3 The USE Method (for Resources)

For every resource (CPU, memory, disk, network, DB connections), watch:
- **U**tilization — how busy is it?
- **S**aturation — how much queued work is waiting?
- **E**rrors — how many failures?

### 3.4 The RED Method (for Services)

For every service, watch:
- **R**ate — requests per second
- **E**rrors — failed requests per second
- **D**uration — latency distribution

---

## 4. Understanding Latency — Averages Lie

If a service has average latency of 50 ms, users can still be furious. Why? Because averages hide the tail.

### Percentiles

- **p50 (median)** — half of requests are faster than this. "Typical user."
- **p95** — 95% of requests are faster. 1 in 20 users see worse.
- **p99** — 99% are faster. 1 in 100 see worse.
- **p99.9** — 1 in 1,000. At 5,000 rps, that's 5 users per second having a bad experience.

### Why tail latency dominates user experience

A single page might make 20 backend calls. If each has p99 = 300 ms, the probability the page is fully fast is only `0.99^20 ≈ 82%`. So **18% of page loads are slow** even though every individual service looks "99% fine."

**Rule:** always size and monitor by **p99 or p99.9**, not average.

---

## 5. CPU-Bound vs I/O-Bound Workloads

This distinction determines pod shape.

### CPU-bound
The service spends most of its time computing (JSON parsing, encryption, image processing, ML inference).
- Give it **more vCPUs per pod** (2–4).
- Threads = number of vCPUs (adding more just causes context switching).
- Scales linearly with vCPU up to a point.

### I/O-bound
The service spends most of its time **waiting** — on databases, external APIs, disk, network.
- Give it **fewer vCPUs** (0.5–1) but **more concurrency** (async I/O, many open sockets).
- One vCPU can juggle thousands of open connections with `epoll`/`kqueue`.
- Payment services calling Stripe are the classic example: 95% waiting.

### Mixed
Most real services are mixed. Benchmark to find the breakpoint.

---

## 6. Stateless vs Stateful Services

### Stateless
- Holds no client-specific data between requests.
- Any pod can serve any request.
- Scaling is easy: add more pods, done.
- Examples: Search, Auth (JWT validation), Notification workers.

### Stateful
- Holds data that must persist and be consistent.
- Requires coordination: replication, leader election, consensus.
- Scaling is hard: sharding, quorum reads/writes, careful failover.
- Examples: PostgreSQL, MongoDB, Redis, Kafka, Elasticsearch.

**Design principle:** push state to a small number of specialized stateful systems; keep everything else stateless.

---

## 7. Scaling Strategies

### 7.1 Vertical Scaling ("Scale Up")
Make one machine bigger — more CPU, RAM, disk. Simple but has a hard ceiling and single-point-of-failure risk.
- Good for: databases, single-node bottlenecks.
- Bad for: stateless services (waste).

### 7.2 Horizontal Scaling ("Scale Out")
Add more identical machines behind a load balancer.
- Good for: stateless services.
- Requires: no local state, sticky sessions avoided, health checks.

### 7.3 Sharding (Partitioning)
Split data across multiple nodes by a **shard key** (e.g., `userId % N`, or a hash of `bookingId`).
- Enables horizontal scaling of stateful systems.
- Trade-off: cross-shard queries are expensive; picking a bad shard key causes hotspots.

### 7.4 Replication
Copy the same data to multiple nodes.
- **Primary + read replicas** — writes to one, reads spread across many.
- **Multi-primary** — writes anywhere (complex, prone to conflicts).
- Improves read throughput and provides failover.

### 7.5 Caching
Store frequently accessed data closer to consumers.
- Levels: CDN → API cache (Redis) → in-process cache (Caffeine, LRU).
- Trade-off: staleness, cache invalidation ("one of the two hard problems").

---

## 8. High Availability and Failure Domains

### The failure hierarchy
- **Process failure** — a pod crashes. Handled by Kubernetes restarts.
- **Node failure** — a VM dies. Handled by rescheduling on other nodes.
- **AZ failure** — an entire data center loses power/network. Handled by multi-AZ deployment.
- **Region failure** — extremely rare but real (natural disaster, provider outage). Handled by multi-region.

### Rules of thumb
- Deploy across **at least 3 AZs** so losing one leaves 66% capacity.
- Use **anti-affinity rules** so replicas of the same service don't land on one node.
- Use **Pod Disruption Budgets (PDBs)** to prevent Kubernetes from evicting too many pods at once.
- Practice **chaos engineering** — kill pods/AZs regularly so failures are boring.

---

## 9. The Infrastructure Building Blocks

Every large system is composed of these categories. Each has its own sizing rules.

### 9.1 Compute (Kubernetes)
- **Pods** for stateless services (elastic, cheap to start/stop).
- **StatefulSets** for stateful workloads with stable identity.
- **HPA (Horizontal Pod Autoscaler)** scales pods on CPU or custom metrics.
- **Cluster Autoscaler / Karpenter** scales nodes.

### 9.2 Relational Databases (PostgreSQL, MySQL, Aurora)
- Strong consistency, transactions, joins.
- Scale reads via replicas; scale writes via sharding.
- Sizing driven by: writes/sec, IOPS, working set fitting in RAM, connection count.

### 9.3 NoSQL / Document DBs (MongoDB, DynamoDB, Cassandra)
- Flexible schema, easy sharding.
- Trade-offs on consistency (eventual by default in many).
- Good for high-write, semi-structured data (bookings, events).

### 9.4 In-Memory Caches (Redis, Memcached)
- Sub-millisecond latency.
- Also used for distributed locks, rate limiting, pub/sub.
- Sizing driven by: hot dataset size + growth headroom.

### 9.5 Search Engines (Elasticsearch, OpenSearch)
- Full-text search, faceted queries, geo, aggregations.
- Sizing driven by: index size, query rate, refresh frequency.

### 9.6 Message Brokers (Kafka, RabbitMQ, SQS)
- Decouple producers from consumers, absorb bursts, enable event-driven architecture.
- Kafka: partitions = parallelism; replication factor 3 for durability.

### 9.7 Object Storage (S3, GCS)
- Cheap, effectively infinite.
- Good for images, videos, PDFs, backups, analytics dumps.
- Not for hot transactional data.

### 9.8 API Gateway and Load Balancer
- TLS termination, JWT validation, rate limiting, request routing.
- Sizing driven by: peak RPS and connection count.

### 9.9 CDN (CloudFront, Cloudflare)
- Cache static assets and cacheable API responses at global edge.
- Massively reduces origin load and latency for global users.

---

## 10. The 8-Step Capacity Planning Framework

Follow this every time you size a new system.

### Step 1 — Understand the Business Ask
Talk to product. Get numbers: users, transactions/day, peak hour multiplier, launch geographies, growth curve.

### Step 2 — Build the Traffic Model
Break down all request types and their ratios to the primary business metric. Example: every booking triggers ~50 searches, ~10 seat views, ~1.5 payment attempts, ~3 notifications.

### Step 3 — Set SLOs
Define target latency percentiles and availability per endpoint. Sizing without SLOs is aimless.

### Step 4 — Estimate Initial Sizes
Use Little's Law + industry benchmarks + heuristics to get a first cut. This is what our bus booking numbers are.

### Step 5 — Build a Load Test Harness
Use k6, Gatling, or Locust. Reproduce the full traffic mix, not just one endpoint.

### Step 6 — Benchmark Each Service in Isolation
Find real RPS-per-pod and latency curve. Identify the knee where latency explodes.

### Step 7 — Run End-to-End Load Tests
Ramp to 25%, 50%, 100%, 150% of target. Find the actual bottleneck (usually DB, cache, or a shared dependency).

### Step 8 — Tune, Right-Size, Establish Autoscaling
Tune GC, connection pools, thread pools. Set HPA thresholds from observed curves. Then run for two weeks in prod and right-size again — most first estimates are 30–50% off in one direction.

---

## 11. End-to-End Case Study — Bus Booking Platform

Now we apply everything above to a concrete example.

### 11.1 Business Context

A bus booking platform (think RedBus, BusBud) with:
- **Peak load target:** 5,000 confirmed bookings per second (holiday festival peaks).
- **User base:** millions of daily users across India and Southeast Asia.
- **Two personas:**
  - **Customer** — searches, selects, pays, receives ticket.
  - **Operator** — adds buses, defines routes, monitors bookings and revenue.
- **Architecture:** microservices on AWS EKS.

### 11.2 Deriving the Traffic Model

The single number "5,000 bookings/sec" is not enough. Every user action produces multiple backend calls. Based on industry data from travel platforms:

| Traffic Type | Ratio to Bookings | Peak RPS |
|---|---|---|
| Search requests | 50× | 250,000 |
| Seat layout views | 10× | 50,000 |
| Seat lock attempts | 3× | 15,000 |
| Payment init | 1.5× | 7,500 |
| Payment webhook | 1× | 5,000 |
| Booking confirmations | 1× | 5,000 |
| Notifications (email + SMS + push) | 3× | 15,000 events/sec |
| Operator dashboard | Low | ~500 |
| Auth (JWT validate) | 6× | 30,000 |

**Data volume:** at peak, ~5,000 × 3,600 = 18 million bookings per peak hour. Realistically 50–100 million bookings/day during holiday weeks.

### 11.3 Per-Service Sizing Walk-Through

We'll walk through the two most instructive services in detail, then summarize the rest.

---

#### 11.3.1 Search Service (CPU-Bound, Read-Heavy) — Full Derivation

**Load:** 250,000 rps.
**SLO:** p99 latency < 200 ms.
**Backend:** Elasticsearch, fronted by Redis cache.

**Step A — Estimate cache hit ratio.**
Users search the same popular routes repeatedly (BLR→MUM, DEL→JAI). Realistic hit rate with 5-minute TTL: **70%**.

**Step B — Latency budget per request.**
- Cache hit: ~2 ms
- Cache miss (goes to ES): ~60 ms
- Blended: `0.7 × 2 + 0.3 × 60 = 19.4 ms`

**Step C — Concurrency needed.**
Little's Law: `L = 250,000 × 0.02 = 5,000 concurrent requests`.

**Step D — RPS per pod.**
Benchmark shows a 2-vCPU pod (Java + Netty + local caffeine cache) sustains **~1,000 rps** at p99 = 180 ms before latency climbs.

**Step E — Pod count.**
```
Pods = 250,000 / 1,000 / 0.65 (utilization) = 385 pods
```
Round to **380**, plus 5 pods per AZ for headroom → deploy **400**.

**Step F — Per-pod resources.**
- 2 vCPU (CPU-bound blend of parse/serialize/cache)
- 4 GB RAM (JVM heap 2 GB + off-heap buffers + local cache + overhead)

**Step G — Cluster impact.**
`400 pods × 2 vCPU = 800 vCPU` just for search. On `c6i.4xlarge` (16 vCPU) nodes, that's ~50 nodes worth.

---

#### 11.3.2 Payment Service (I/O-Bound) — Full Derivation

**Load:** 12,500 rps (init + webhook).
**Latency dominated by external gateway:** Stripe/Razorpay call = 300–800 ms.

**Step A — Concurrency needed.**
Average latency ≈ 600 ms. `L = 12,500 × 0.6 = 7,500 in-flight requests`.

**Step B — Why fewer vCPUs?**
CPU is idle 95% of the time (waiting on the gateway). Using async I/O (Netty/WebFlux), one pod can hold thousands of open connections cheaply.

**Step C — RPS per pod.**
Realistic concurrent connections per pod: **100** (conservative for isolation). So each pod handles `100 / 0.6 = 166 rps`.

**Step D — Pod count.**
```
Pods = 12,500 / 166 / 0.6 = 125 pods
```

**Step E — Per-pod resources.**
- 1 vCPU (mostly waiting)
- 2 GB RAM (in-flight request state is small)

**Step F — Why not just huge async event loop?**
- Blast radius: one crashed pod affects fewer requests.
- Deployment safety: rolling updates work better with more small pods.
- PCI-DSS isolation: this service lives in a separate VPC anyway.

---

#### 11.3.3 The Other Services — Summary

| Service | Peak RPS / Events | Pods | vCPU | RAM | Rationale |
|---|---|---|---|---|---|
| Search | 250,000 | 380 | 2 | 4 GB | CPU-bound, cache-heavy |
| Booking | 15,000 | 85 | 2 | 4 GB | Write path with distributed locks, saga state |
| Payment | 12,500 | 125 | 1 | 2 GB | I/O-bound, external gateway |
| Bus & Route | 50,000 | 60 | 2 | 4 GB | Mostly cache hits |
| Auth | 30,000 | 30 | 1 | 2 GB | Stateless JWT check |
| Notification | 15,000 events/sec | 40 | 1 | 2 GB | Async Kafka consumer |
| Pricing / Review / Analytics / Operator | ~5,000 combined | 50 | 1–2 | 2–4 GB | Low volume, HA-driven minimums |
| Saga workers (Temporal) | 5,000 workflows/sec | 60 | 2 | 4 GB | State (de)serialization is CPU work |

**Cluster totals:** ~850 pods, ~1,800 vCPU, ~3,600 GB RAM. At 60% node utilization, that fits on ~120 EC2 `c6i.4xlarge` nodes.

### 11.4 Data Tier Sizing

#### 11.4.1 PostgreSQL (Aurora) — Users, Buses, Routes, Payments
- Writes: ~10k/sec. Reads: ~30k/sec (after cache offload).
- **Strategy:** primary + 2–3 read replicas per shard; shard by `operatorId` or `region`.
- **Instance:** `db.r6g.8xlarge` (32 vCPU / 256 GB).
- **Connection pooling:** PgBouncer (2,000 app connections → 200 DB connections).

#### 11.4.2 MongoDB / DocumentDB — Bookings
- Write throughput: 5k/sec sustained.
- **3 shards × 3 nodes** = 9 nodes, each 16 vCPU / 64 GB.
- **Storage:** 50M docs/day × 2 KB × 90 days = ~9 TB hot storage.

#### 11.4.3 Redis (ElastiCache Cluster Mode)
- 200k+ ops/sec (cache reads + `SETNX` seat locks).
- **6 shards × (1 primary + 1 replica)** = 12 nodes, 32 GB each.
- Deploy same-AZ as consumers to minimize latency.

#### 11.4.4 Elasticsearch (OpenSearch Service)
- Post-cache query load: ~50k/sec.
- **3 masters + 12 data nodes**, each 16 vCPU / 64 GB / SSD.
- Refresh interval bumped from 1s (default) to 30s to reduce load.

#### 11.4.5 Kafka (MSK)
- ~50k messages/sec across all topics.
- **6 brokers**, 8 vCPU / 32 GB, 2 TB NVMe each.
- **Partitions per hot topic:** 30–60 (partitions = max consumer parallelism).
- **Replication factor 3**, `min.insync.replicas=2`.
- Retention: 7 days hot, tiered to S3 for longer.

### 11.5 Network and Edge

- **API Gateway (Kong/Envoy):** 20 pods, 4 vCPU / 8 GB.
- **Load Balancer:** ALB (HTTP) + NLB (gRPC), cross-zone.
- **CDN (CloudFront):** cache static assets + cacheable API responses.
- **Ingress bandwidth peak:** `250,000 rps × 5 KB avg ≈ 10 Gbps`.
- **NAT Gateway per AZ:** for outbound calls (payment gateways).

### 11.6 High Availability

- Every tier spans **3 AZs**.
- Pod anti-affinity rules keep replicas on different nodes and AZs.
- PDBs set `minAvailable = 80%` per service.
- Circuit breakers on all external calls (Resilience4j / Polly).
- Kafka consumer lag alerts + gateway backpressure at threshold.

### 11.7 Cost-Awareness

- **Spot / preemptible nodes** for stateless async workers (Notification, Analytics).
- **Reserved instances** or Savings Plans for DBs, cache, always-on services.
- **Tiered storage:** Kafka older segments → S3; ES cold indices → warm nodes; MongoDB archival → S3.
- **Right-size after 2 weeks** — expect 30–50% oversizing on some services, 20% undersizing on 1–2 hotspots (usually Booking + Payment).

---

## 12. Observability — Sizing Is Nothing Without Measurement

Every capacity number is a hypothesis until measured. Instrument first, size later.

### 12.1 Metrics (Prometheus + Grafana)
Every service exposes at minimum:
- Requests/sec, errors/sec, latency histograms (p50/p95/p99).
- CPU/memory usage.
- Downstream call metrics (DB latency, cache hit ratio, Kafka lag).

### 12.2 Logs (Loki / ELK)
Structured JSON with correlation IDs. Roughly 500 GB/day at this scale — plan hot/cold retention.

### 12.3 Distributed Tracing (Jaeger / Tempo)
Trace requests end-to-end across services. Sample 1% on hot paths, 100% on errors.

### 12.4 SLO-based Alerting
Alert on **error budget burn rate**, not on raw thresholds. Reduces alert fatigue and focuses attention on user-impacting problems.

### 12.5 Dashboards Per Service
Use RED (Rate, Errors, Duration) for services and USE (Utilization, Saturation, Errors) for resources. Every service owner should be able to see their SLO health at a glance.

---

## 13. Common Pitfalls and Lessons

1. **Sizing off the primary metric only.** "5k bookings/sec" tells you nothing about search load. Always build the full traffic model first.
2. **Ignoring the tail.** Averages are for status reports; percentiles are for engineering.
3. **Skipping load tests.** Every "we don't need to load test, we scaled it based on math" story ends the same way.
4. **CPU limits equal to requests.** Causes CFS throttling and mysterious latency spikes. Set requests to steady state, allow burst.
5. **Cache stampede.** When a hot key expires, thousands of requests hit the DB at once. Fix with request coalescing / probabilistic early refresh.
6. **Single-shard hot key.** A popular route or celebrity user overloads one DB shard. Fix by adding a second dimension to the shard key.
7. **Under-provisioning connection pools.** DB says 200 conns available but pool is set to 20; latency spikes at moderate load.
8. **No backpressure.** When a downstream slows down, upstream keeps queueing until it OOMs. Always fail fast at edges.
9. **Not testing failure modes.** First AZ outage in prod is a bad time to learn what breaks.
10. **Sizing once and never revisiting.** Traffic evolves; sizing must evolve with it. Quarterly capacity reviews are non-negotiable.

---

## 14. Glossary

- **Availability Zone (AZ):** isolated data center within a cloud region.
- **Backpressure:** signaling upstream to slow down when a downstream is overloaded.
- **CFS throttling:** Linux CPU scheduler pausing a container that hits its CPU limit.
- **Circuit breaker:** pattern that stops calling a failing dependency to avoid cascading failure.
- **Cluster Autoscaler:** adds/removes Kubernetes nodes based on pending pods.
- **CDN:** globally distributed cache of content at network edge.
- **Consumer lag:** in Kafka, how far behind a consumer is from the latest message.
- **HPA (Horizontal Pod Autoscaler):** scales pod count based on metrics.
- **Idempotency:** repeating an operation produces the same result — critical for retries.
- **IOPS:** disk read/write operations per second.
- **Little's Law:** L = λ × W (concurrency = arrival rate × time in system).
- **Outbox pattern:** writes an event to a DB table in the same transaction as data, then a poller publishes it — avoids dual-write inconsistency.
- **PDB (Pod Disruption Budget):** guarantees minimum available pods during voluntary evictions.
- **Percentile latency (p95/p99):** the value below which that % of measurements fall.
- **Region:** geographic cluster of AZs.
- **Saga pattern:** long-running distributed transaction via local steps + compensations.
- **Sharding:** splitting a dataset across multiple servers by a key.
- **SLI / SLO / SLA:** what you measure / what you target / what you promise.
- **SMT / Hyper-Threading:** one physical CPU core presenting 2 logical threads.
- **Utilization:** fraction of resource capacity in use.
- **vCPU:** one hardware thread as exposed to VM/container.

---

## 15. Final Recap

Capacity planning is not guesswork. It is:

1. **A traffic model** derived from business inputs.
2. **A latency budget** grounded in SLOs.
3. **A sizing formula** grounded in Little's Law.
4. **Benchmarks and load tests** replacing assumptions with measured numbers.
5. **Headroom** for spikes, deploys, and failure.
6. **HA design** across AZs (and sometimes regions).
7. **Observability** to detect drift and course-correct.
8. **Continuous right-sizing** as the system and traffic evolve.

Apply this framework to any system — a payment platform, a video streaming service, an e-commerce site — and the specifics change but the discipline does not.

For the bus booking platform at 5,000 bookings/second, the answer is roughly:
- **~850 application pods** across 12 services.
- **~1,800 vCPU** and **~3,600 GB RAM** on ~120 EC2 nodes.
- **Sharded Aurora + DocumentDB + ElastiCache + OpenSearch + MSK** as the data tier.
- **Multi-AZ deployment** with automated failover.
- **Load-tested, observable, and continuously right-sized.**

Every one of those numbers is a starting hypothesis to be validated with real load. That is the honest truth of production sizing — the goal is not perfection on day one; the goal is a defensible, safe estimate and the instrumentation to correct it fast.

---

*End of document. Prepared as source material for a NotebookLM-generated explainer video on infrastructure capacity planning.*
