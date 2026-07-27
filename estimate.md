# Infra Capacity Plan — Bus Booking Platform @ 5,000 bookings/sec

## 1. Problem Statement
Size CPU, memory, pod counts, DB, cache, broker, and network infra for the microservices architecture to sustainably handle a **peak of 5,000 confirmed bookings/second** with headroom, HA, and cost-awareness.

---

## 2. Traffic Model (Derive Before Sizing Anything)

You cannot size services from "5k bookings/sec" alone. Derive the full request mix:

| Traffic Type | Ratio (typical) | RPS @ peak |
|---|---|---|
| Search requests | 50× bookings | 250,000 rps |
| Trip detail / seat layout | 10× bookings | 50,000 rps |
| Seat lock attempts | 3× bookings (retries, abandonment) | 15,000 rps |
| Payment init | 1.5× bookings | 7,500 rps |
| Payment confirm (webhook) | 1× | 5,000 rps |
| Booking confirm | 1× | 5,000 rps |
| Notification fan-out | 3× (email+SMS+push) | 15,000 events/sec |
| Operator dashboard | Low | ~500 rps |

**Peak-to-average ratio:** assume 3–5× (evening surge, holiday spikes) → design for **1.5–2× peak** headroom.

**Data volume per day:** 5k × 86,400 ≈ **432M bookings/day theoretical**; realistically peak lasts hours → ~50–100M bookings/day.

---

## 3. Sizing Methodology (Little's Law + Load Testing)

For each service:

```
Concurrency = RPS × avg latency (sec)
Pods needed = Concurrency / (threads-per-pod × utilization target)
CPU per pod = benchmark under load
Memory per pod = heap + off-heap + cache + buffer
```

**Utilization target:** 60–70% at peak (leaves burst headroom, GC room, rolling deploy capacity).
**Always add:** +N pods for rolling updates, +1 AZ worth for zone failure.

---

## 4. Per-Service Sizing (Starting Estimates)

Assumptions: Java/Spring Boot or Node.js, pods on Kubernetes, 4 vCPU / 8 GB nodes as baseline.

### 4.1 Search Service (heaviest read path)
- **RPS:** 250k
- **Latency target:** p99 < 200 ms (Elasticsearch-backed)
- **Per pod throughput:** ~1,000 rps (with cache hit >70%)
- **Pods:** 250k / 1k / 0.65 util ≈ **~380 pods**
- **CPU/mem per pod:** 2 vCPU, 4 GB
- **Cache:** Redis in front (5-min TTL on popular routes) → drops ES load 5–10×

### 4.2 Booking Service (write-critical, stateful locking)
- **RPS:** ~15k (locks + confirms)
- **Latency:** p99 < 300 ms
- **Per pod:** ~300 rps (DB + Redis writes)
- **Pods:** 15k / 300 / 0.6 ≈ **~85 pods**
- **CPU/mem:** 2 vCPU, 4 GB
- Critical: idempotency, distributed locks, saga state persistence

### 4.3 Payment Service
- **RPS:** ~12.5k (init + webhook)
- **External calls dominate latency** (300–800 ms to gateway)
- **Concurrency:** 12.5k × 0.6 s = 7,500 concurrent
- **Per pod:** 100 concurrent (async I/O) → **~125 pods**
- **CPU/mem:** 1 vCPU, 2 GB (I/O bound)

### 4.4 Bus & Route Service
- **RPS:** ~50k (seat layouts, mostly cache hits)
- **Pods:** ~60
- **CPU/mem:** 2 vCPU, 4 GB

### 4.5 Auth Service
- **RPS:** ~30k (token validate; move to gateway if possible)
- **Pods:** ~30 (stateless JWT validation)
- **CPU/mem:** 1 vCPU, 2 GB

### 4.6 Notification Service (async consumer)
- **Throughput:** 15k events/sec
- **Per pod:** 500 events/sec
- **Pods:** ~40
- **CPU/mem:** 1 vCPU, 2 GB

### 4.7 Pricing / Review / Analytics / Operator
- Combined: ~50 pods, 1–2 vCPU / 2–4 GB each

### 4.8 Saga Orchestrator (Temporal workers)
- **Workflows/sec:** 5k
- **Workers:** ~60 pods, 2 vCPU / 4 GB
- Temporal server cluster: 5 nodes, 8 vCPU / 16 GB

**Cluster-wide totals (rough):**
- **~850 application pods**
- **~1,800 vCPU, ~3,600 GB RAM** for app tier
- Node pool: ~120 nodes @ 16 vCPU / 32 GB (with 60% util)

---

## 5. Data Tier Sizing

### 5.1 PostgreSQL (Users, Buses, Routes, Payments)
- **Writes:** ~10k/s (bookings + payments + audit)
- **Reads:** ~30k/s (with cache offload)
- **Strategy:** Primary + 2–3 read replicas per shard, shard by `operatorId` or `region`
- **Instance:** 32 vCPU / 128 GB / NVMe SSD, 10k IOPS
- **Connection pooling:** PgBouncer (max ~2k app conns → ~200 DB conns)

### 5.2 MongoDB (Bookings)
- **Write throughput:** 5k/s sustained
- **Replica set + sharding** on `bookingId` hash
- **3 shards × 3 nodes** = 9 nodes, 16 vCPU / 64 GB each
- **Storage:** 50M docs/day × 2 KB × 90 days retention → ~9 TB hot

### 5.3 Redis (Cache + Seat Locks + Rate Limit)
- **Ops/sec:** 200k+ (cache reads + lock SETNX)
- **Cluster:** 6 shards × (1 primary + 1 replica) = 12 nodes
- **Memory:** 32 GB per node (cache + locks + sessions)
- **Latency-critical:** deploy in same AZ as consumers

### 5.4 Elasticsearch (Search)
- **Query load:** ~50k/s (post-cache)
- **Cluster:** 3 masters + 12 data nodes (16 vCPU / 64 GB / SSD)
- **Index size:** trips × 30 days future → tens of GB, easily cached in RAM
- **Refresh interval:** 30s (not 1s default) to reduce load

### 5.5 Kafka (Events + Outbox)
- **Throughput:** ~50k msgs/sec (booking events, saga, notifications, audit)
- **Brokers:** 6 brokers, 8 vCPU / 32 GB, 2 TB NVMe each
- **Partitions:** 30–60 per hot topic (parallelism = consumer count)
- **Replication factor:** 3, `min.insync.replicas=2`
- **Retention:** 7 days hot, tiered to S3 for longer

### 5.6 Object Storage (S3)
- Bus images, tickets PDFs, invoices — negligible sizing concern

---

## 6. Network & Edge

- **API Gateway:** Kong/Envoy — 20 pods, 4 vCPU / 8 GB (handles TLS, JWT, rate limit)
- **Load Balancer:** Cloud LB (ALB/NLB) with cross-zone
- **CDN:** CloudFront/Cloudflare for static + search result caching
- **Egress:** Payment gateway calls — ensure NAT gateway/PrivateLink bandwidth (~100 Mbps sustained)
- **Ingress bandwidth:** 250k rps × 5 KB avg ≈ **10 Gbps peak**

---

## 7. Kubernetes / Platform Considerations

| Concern | Recommendation |
|---|---|
| Node type | Mixed: compute-optimized for app, memory-optimized for cache/DB |
| Autoscaling | HPA on CPU + custom metrics (RPS, queue depth, p99 latency) |
| Cluster autoscaler | Yes; overprovision by 1 node per AZ |
| PDB (PodDisruptionBudget) | minAvailable = 80% per service |
| Anti-affinity | Spread pods across AZs and nodes |
| Resource requests | Set = 70% of limit; don't overcommit critical services |
| Namespaces | Per domain (booking, payment, ops) for quota + RBAC |
| Service mesh | Istio/Linkerd for mTLS, retries, circuit breaking |

---

## 8. Reliability & Failure Design

- **Multi-AZ:** every tier across ≥3 AZs
- **Multi-region:** active-passive with DB replication (RPO ~1 min, RTO ~15 min) — optional at this scale
- **Circuit breakers:** Resilience4j on all external calls
- **Bulkheads:** separate thread pools per downstream
- **Backpressure:** Kafka consumer lag alerts; reject at gateway if saga queue depth > threshold
- **Chaos testing:** run pod/AZ kill drills

---

## 9. Observability Stack

- **Metrics:** Prometheus (federated) + Grafana; scrape interval 15s
- **Logs:** Loki or ELK; ~500 GB/day estimated → plan retention (7d hot, 30d cold)
- **Tracing:** Jaeger/Tempo, 1% sampling on hot paths, 100% on errors
- **APM:** Datadog / New Relic (optional)
- **Alerting:** SLO-based (error budget), not threshold spam
- **Dashboards per service:** RPS, p50/p95/p99 latency, error rate, saturation (RED + USE)

---

## 10. Security & Compliance Overhead

- WAF at edge
- Secrets: Vault / AWS Secrets Manager
- PCI-DSS scope isolation for Payment Service (separate VPC/namespace)
- Encryption in transit (mTLS) + at rest (KMS)
- Audit log pipeline → immutable storage

---

## 11. Cost Levers to Discuss

- Spot/preemptible nodes for stateless workers (Notification, Analytics)
- Reserved instances for DB/cache
- Right-size after 2 weeks of prod metrics (most first estimates are 30–50% oversized)
- Tiered storage for Kafka, ES cold indices, MongoDB archival

---

## 12. What We Actually Need to Do (Todos)

1. Confirm traffic mix assumptions with product/data team
2. Build a load test harness (k6/Gatling) that reproduces the request mix
3. Benchmark each service in isolation to get real RPS/pod and CPU/RPS numbers
4. Run end-to-end load test at 25%, 50%, 100%, 150% of target
5. Tune JVM/GC, connection pools, thread pools per service
6. Size DBs based on measured write amplification & index bloat
7. Set HPA thresholds from observed curves
8. Establish SLOs and error budgets
9. Capacity review + cost model sign-off
10. Chaos + failover game day before go-live

---

## 13. AWS-Specific Choices (Confirmed)

| Component | AWS Service / Instance |
|---|---|
| Kubernetes | EKS with managed node groups + Karpenter |
| App nodes | `c6i.4xlarge` (16 vCPU / 32 GB) compute-optimized |
| Cache/DB nodes | `r6i.2xlarge` (8 vCPU / 64 GB) memory-optimized |
| PostgreSQL | Aurora PostgreSQL, `db.r6g.8xlarge`, 2–3 read replicas, cross-AZ |
| MongoDB | MongoDB Atlas on AWS OR DocumentDB (sharded cluster) |
| Redis | ElastiCache Redis cluster mode, `cache.r7g.2xlarge` × 12 |
| Elasticsearch | OpenSearch Service, 3 masters + 12 data (`r6g.2xlarge.search`) |
| Kafka | MSK (Managed Streaming for Kafka), `kafka.m5.2xlarge` × 6, EBS gp3 2TB |
| Object storage | S3 (Standard + IA tiering) |
| Load Balancer | ALB (app) + NLB (gRPC/websocket) |
| CDN | CloudFront |
| Secrets | AWS Secrets Manager + KMS |
| Observability | Managed Prometheus (AMP) + Managed Grafana (AMG) + X-Ray (or self-hosted Loki/Tempo) |
| CI/CD | CodePipeline or GitHub Actions + ArgoCD on EKS |
| Networking | VPC with private subnets, NAT GW per AZ, PrivateLink for payment gateway |
| PCI isolation | Separate VPC + EKS namespace for Payment Service |

## 14. Key Unknowns (Still Need Answers)

- Geographic distribution (single region vs multi-region)
- Read/write ratio confirmation from analytics
- Budget ceiling
- Regulatory constraints (data residency, PCI scope)
- Existing platform (are we greenfield or migrating?)
