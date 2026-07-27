# Infrastructure Capacity Planning — Concepts Deep Dive
### A Practical, Technical Reference for Engineers Who Size Production Systems

> **Audience:** Software engineers, SREs, and tech leads who need to deeply understand the concepts, laws, and mechanisms behind capacity planning — not just recipes.
>
> **Scope:** This document is **concepts only**. No case studies, no specific product architectures. Every idea is illustrated with realistic numbers, real Linux commands, and practical guidance that generalizes across any large system (payments, streaming, e-commerce, ads, gaming, IoT).
>
> **Depth promise:** Every concept below is treated with the technical detail an engineer needs to actually apply it — including how to measure it, common gotchas, and what production incidents look like when you get it wrong.

---

## Table of Contents

1. What Capacity Planning Really Is (and What It Is Not)
2. Measuring Load: RPS, Throughput, and Arrival Patterns
3. Measuring Time: Latency, Response Time, Service Time
4. Percentiles and Tail Latency — The Deep Truth
5. Concurrency, Parallelism, and Little's Law
6. Queueing Theory Essentials (Kingman's Formula, Utilization Trap)
7. CPU: vCPU, Cores, SMT, and CFS Scheduling
8. Memory: Heap, Off-Heap, Page Cache, OOM
9. Disk I/O: IOPS, Throughput, Latency, Queue Depth
10. Network I/O: Bandwidth, PPS, Connection Limits
11. Blocking vs Non-Blocking I/O and Event Loops
12. CPU-Bound vs I/O-Bound — How to Actually Tell
13. Stateless vs Stateful Services
14. Vertical Scaling, Horizontal Scaling, and Their Limits
15. Sharding (Partitioning) in Depth
16. Replication and Consistency Models
17. Caching Layers and Cache Pathologies
18. High Availability: Failure Domains and Redundancy Math
19. Autoscaling: HPA, VPA, Cluster Autoscaler, and Their Traps
20. Resource Management in Kubernetes (Requests, Limits, QoS)
21. Load Testing Methodology
22. Observability: RED, USE, SLIs, SLOs, Error Budgets
23. Failure Patterns: Cache Stampede, Thundering Herd, Retry Storms, Hot Shards
24. Backpressure, Circuit Breakers, Bulkheads, Timeouts
25. Cost Awareness as an Engineering Discipline
26. The Sizing Workflow (Putting It All Together)
27. Common Pitfalls and Anti-Patterns
28. Glossary

---

## 1. What Capacity Planning Really Is (and What It Is Not)

Capacity planning is the discipline of ensuring a system can serve its expected load **safely, reliably, and cost-effectively** — with enough headroom to survive spikes, failures, and gradual growth.

It answers three coupled questions:
1. **How much load will we get?** (traffic modeling)
2. **How much infrastructure do we need?** (sizing)
3. **How much headroom do we need?** (reliability + risk)

### What it is NOT

- **Not a one-time exercise.** Sizing decays as traffic evolves; quarterly reviews are mandatory.
- **Not prediction.** You cannot predict traffic exactly. You produce a defensible hypothesis and instrument to correct it.
- **Not just adding servers.** Wrong resource type (CPU vs memory vs IOPS) means you can add hundreds of nodes and still fail.
- **Not a benchmark.** A single-endpoint benchmark tells you nothing about system behavior under realistic mixed load.
- **Not a spreadsheet.** Spreadsheets are the starting point. Production truth comes from measurement.

### The two failure modes

- **Under-provisioned:** timeouts, error pages, dropped requests, cascading failure, revenue loss, viral outage.
- **Over-provisioned:** cloud bill balloons, engineering leadership skeptical, real limits never discovered until the first big spike.

Both are engineering failures. Neither is safer than the other.

---

## 2. Measuring Load: RPS, Throughput, and Arrival Patterns

### RPS (Requests Per Second)
The **arrival rate** — how many requests hit your system per second. Also QPS (queries) or TPS (transactions). This is the primary input to sizing.

**Gotcha:** "average RPS" is nearly useless. A service averaging 1,000 RPS but peaking at 10,000 RPS for 15 seconds every hour needs to be sized for 10,000, not 1,000.

### Throughput vs RPS
- **RPS** = arrival rate (what comes in)
- **Throughput** = completion rate (what gets served)
- In steady state, they are equal.
- If throughput < RPS, requests queue and eventually time out.

### Traffic patterns you must characterize

- **Diurnal** — day/night cycle. Ratio 3–10× peak to trough.
- **Weekly** — weekends vs weekdays (some products invert).
- **Seasonal** — holiday spikes, festivals, tax season, Black Friday.
- **Event-driven** — marketing campaign, celebrity tweet, product launch. Can be 100×.
- **Bursty microsecond-scale** — traffic isn't smooth even within a second. A "1,000 RPS" service may see 50 requests in one 10 ms window.

### Why microbursts matter
Load balancers report per-second numbers, but requests arrive in bursts. A system sized to average 1,000 RPS may hit 5,000 RPS bursts within a single second — enough to overflow connection queues.

**Measurement:** capture arrival timestamps at millisecond resolution and compute burstiness (peak-1s / avg-60s ratio). Typical value: 2–5×.

### Peak-to-average ratio
A common heuristic:
- Consumer apps: peak = 3–5× average
- B2B / enterprise: peak = 1.5–2× average
- Event-driven (ticketing, drops): peak = 10–50× average

**Always size for peak, not average.** Then add 20–50% headroom.

---

## 3. Measuring Time: Latency, Response Time, Service Time

These get confused constantly. They are not the same.

### Service time
Time the server spent actively working on the request. Excludes queueing.

### Wait time (queueing time)
Time the request sat in a queue before being processed.

### Response time
**Wait time + service time.** What the server observes for the full request lifecycle.

### Latency
Often used interchangeably with response time, but strictly: **round-trip time from the client's perspective**, including network. Includes DNS, TCP handshake, TLS handshake, request transmission, server response time, response transmission.

### Why the distinction matters
You can have low service time (server is fast) and terrible latency (client experience bad) if:
- Requests queue on the server (wait time high)
- Network is slow or congested
- Client is geographically far
- TLS handshakes are expensive and not resumed

**Practical rule:** always measure at multiple points — client-observed latency, load balancer response time, server processing time. Diff between them exposes hidden slowness.

---

## 4. Percentiles and Tail Latency — The Deep Truth

### Averages lie
A service with p50 = 20 ms and p99 = 2,000 ms has an average around 50–80 ms. The average hides the fact that **1 in 100 users waits 100× longer**.

### Common percentiles
- **p50 (median):** typical user
- **p95:** 1 in 20 users see worse
- **p99:** 1 in 100
- **p99.9:** 1 in 1,000 — at 5,000 RPS, that's 5 users per second
- **p99.99:** 1 in 10,000

### The multiplication problem (tail amplification)
A single web page usually looks like one request to the user, but the server makes many small calls behind the scenes — user profile, cart, recommendations, ads, reviews, etc. The page only appears when **all** of those calls finish. If even one is slow, the whole page feels slow.

Suppose each backend service is "99% fast" (p99 = 200 ms → 1% of responses are slow). For your page to feel fast, **every one** of the calls must land in the fast 99%.

Think of each call as rolling a 100-sided die where "100" means slow. Rolling 20 dice, the chance none rolls a 100 is:
```
0.99²⁰ ≈ 0.82  →  82% of pages fully fast, 18% slow
```

The chain is only as fast as its worst link on any given request. As service count grows, the tail dominates:

```
1 service    →  99% pages fast
5 services   →  95% pages fast
20 services  →  82% pages fast
50 services  →  61% pages fast
100 services →  37% pages fast
```

Same "99% fast" claim on each service; wildly different user experience depending on how many services are in the chain. **A modern page with 50+ backend calls has acceptable tail behavior only if every backend call is at p99.9 or better** — which is why large platforms (Google, Amazon, Netflix) don't stop at p99; they engineer to p99.9 and p99.99.

### Coordinated omission (a subtle killer)
Most load testers open a connection, send a request, wait for response, then send the next. This **hides latency**: if the server pauses for 5 seconds, the tester also pauses for 5 seconds and never records a slow request.

**Correct methodology:** open-loop testing. Requests are generated at a target rate regardless of previous responses. Any pause on the server side causes a pile-up of pending requests, correctly attributing high latency.

Tools that get this right: `wrk2`, `HdrHistogram`-based tools. Tools that historically didn't: naive JMeter setups, ab.

### The measurement window — a percentile is meaningless without one
A statement like "p99 < 200 ms" is incomplete. It must specify **over what window** the percentile is computed. The same latency data produces different p99 values depending on the window:

| Window | Typical p99 | What it tells you |
|---|---|---|
| Last 1 min | Jumpy, noisy | Real-time health |
| Last 5 min | Balanced | Standard alerting window |
| Last 1 hour | Smoothed | Operational trends |
| Last 30 days | Very stable | SLO compliance |

**Window choices in practice:**
- **Short (1–5 min):** real-time dashboards and alerting. Reacts fast; noisy on low-traffic services.
- **Medium (1 hour):** operational trends, smoother than 5-min.
- **Long (30 days rolling):** SLO compliance and error budgets. Standard Google SRE practice.

**Time-based vs count-based windows:** almost always prefer time-based. "Last 100 requests" means 100 seconds at 1 RPS and 0.1 seconds at 1,000 RPS — the semantic changes with traffic. Time-based windows keep the meaning constant.

**Rolling vs calendar windows:**
- **Rolling** ("last 30 days from now") is fair and standard for SLOs.
- **Calendar** ("January 1–31") aligns with billing but causes awkward resets and false-hope cliffs at boundaries. Usually avoided for engineering SLOs.

### Multi-window, multi-burn-rate alerting
Mature teams monitor several windows simultaneously:

| Window | Purpose |
|---|---|
| 1 min | Detect acute failure fast |
| 5 min | Confirm sustained problem (reduces flapping) |
| 1 hour | Slow degradation |
| 30 days | SLO compliance / error-budget burn |

This is the modern SRE standard: fast detection without noisy pages.

### Sample size matters
Percentiles need enough samples to be statistically meaningful:
- **p99:** at least ~1,000 samples in the window
- **p99.9:** at least ~10,000
- **p99.99:** at least ~100,000

At 10 RPS, a 1-minute window has only 600 samples — **p99.9 is nonsense at that volume**. Either widen the window or drop to a lower percentile.

### A complete SLO statement
```
99% of GET /search requests
complete in under 200 ms
measured over any rolling 30-day window
```
Three components — percentile, threshold, and window — never omit any.

### How different tools express the window
- **Prometheus:** `histogram_quantile(0.99, rate(http_request_duration_seconds_bucket[5m]))` — `[5m]` is the rolling window.
- **DataDog / New Relic:** configurable per query (1 min, 5 min, 1 hour, etc.).
- **CloudWatch:** metric period, typically 1–5 minutes for percentiles.
- **SLO platforms (Sloth, Nobl9):** typically 28- or 30-day rolling windows.

### Recommended defaults for a typical production service
```
Alerting SLO:    p99 < 300 ms over rolling 5-minute window
Compliance SLO:  99.5% of requests < 300 ms over rolling 30-day window
Dashboard:       p50, p95, p99 over rolling 5-minute window
Error budget:    computed against the 30-day SLO
```

### How to report latency
- Always give the percentile **and the window**: "p99 = 200 ms over 5 min," not "latency = 200 ms."
- Log full histograms (HdrHistogram), not averages, so percentiles can be recomputed after aggregation.
- **Never average percentiles across servers.** Average of two servers' p99 is not the fleet p99. Merge histograms instead.

---

## 5. Concurrency, Parallelism, and Little's Law

### Concurrency
Number of tasks **in progress** at the same time. They may be interleaved (single core) or actually running (multiple cores).

### Parallelism
Number of tasks **actually executing** at the same instant. Bounded by physical cores.

You can have high concurrency (10,000 in-flight requests) with low parallelism (1 CPU core) — because most are waiting on I/O.

### Little's Law
The most important formula in systems performance:
```
L = λ × W
```
- **L** = average number of concurrent requests in the system
- **λ** = arrival rate (RPS)
- **W** = average time in the system (response time)

### Worked examples

**Example 1:** Service handles 1,000 RPS with 50 ms response time.
```
L = 1,000 × 0.05 = 50 concurrent requests
```
You need at least 50 worker threads or connections to sustain this.

**Example 2:** Payment service calls Stripe (500 ms external latency), handling 2,000 RPS.
```
L = 2,000 × 0.5 = 1,000 concurrent in-flight requests
```
This is why async I/O is critical here — 1,000 blocking threads is expensive; 1,000 async connections is cheap.

**Example 3:** Reverse — you have 500 threads, target response time is 100 ms. Maximum throughput?
```
λ = L / W = 500 / 0.1 = 5,000 RPS
```
Beyond that, requests queue and latency grows.

### When Little's Law breaks
Little's Law is **exact** in steady state. It breaks down when:
- System is not in steady state (during a spike or startup)
- Requests have wildly different service times (better use per-class analysis)
- Feedback loops exist (retries increase λ under stress)

Still, it's the essential mental model.

---

## 6. Queueing Theory Essentials

### Utilization is a trap
Common belief: "80% utilization is fine, plenty of room." Reality: **response time grows nonlinearly with utilization.**

Kingman's approximation for M/G/1 queues:
```
E[W] ≈ (ρ / (1-ρ)) × (Cv² + 1) / 2 × E[S]
```
Where:
- **ρ** = utilization (0 to 1)
- **Cv** = coefficient of variation of service time
- **E[S]** = mean service time

The **ρ / (1 − ρ)** term is what matters:
```
ρ = 0.5  → factor of 1     (wait time = 1× service time)
ρ = 0.8  → factor of 4     (wait time = 4× service time)
ρ = 0.9  → factor of 9
ρ = 0.95 → factor of 19
ρ = 0.99 → factor of 99    (wait time = 99× service time — disaster)
```

### The 70% rule
Practical operational target: **60–70% utilization at peak**. Not because CPUs can't do more, but because the queueing math falls off a cliff beyond it.

### Variance amplifies queueing
If service time varies (some requests fast, some slow), waiting time grows even more. Two servers at same utilization: the one with more variance has worse tail latency. This is why **timeouts on slow requests** are protective — they cap variance.

### Head-of-line blocking
In a FIFO queue, one slow request blocks all requests behind it. Mitigations:
- Multiple queues per priority class
- Short timeouts on the head
- **LIFO** in some cases (Facebook's approach in load spikes — prevents oldest requests, most likely already gone, from blocking fresh ones)

---

## 7. CPU: vCPU, Cores, SMT, and CFS Scheduling

### vCPU vs physical core
- **Intel/AMD x86 with SMT (Hyper-Threading):** 1 physical core = 2 vCPUs
- **ARM (AWS Graviton, Ampere):** 1 physical core = 1 vCPU
- **Bare metal without SMT:** 1 physical core = 1 vCPU

### What SMT actually gives you
Two hardware threads share the physical core's execution units, cache, and memory bandwidth. Realistic performance gain from the second thread:
- CPU-bound workloads: ~20–30% extra throughput
- I/O-bound workloads: closer to 100% (threads mostly waiting)
- Cache-heavy workloads: **can be negative** (cache thrash between siblings)

### When SMT hurts
- In-memory databases (Redis, Memcached) — L1/L2 cache thrash
- AVX-512 SIMD workloads — share vector units
- Memory-bandwidth-bound analytics (ClickHouse, Spark) — no more DRAM bandwidth to give
- Latency-critical (HFT, real-time bidding) — introduces jitter
- Security-sensitive (side-channel attacks: L1TF, MDS, PortSmash)

**Detection:** run benchmark with SMT on and off; compare p99. Turn SMT off:
```bash
echo off | sudo tee /sys/devices/system/cpu/smt/control
```

### CFS (Completely Fair Scheduler) and container CPU limits
Linux CFS enforces CPU limits in **100 ms quanta**. If a container's limit is `500m` (0.5 vCPU), it gets **50 ms of CPU per 100 ms period**. If it uses that up in the first 20 ms, it is **frozen for the next 80 ms** — even if the CPU is otherwise idle.

**Symptom:** low reported CPU usage, huge latency spikes at random intervals. Metric to watch: `container_cpu_cfs_throttled_seconds_total`.

### Practical advice
- **Set CPU requests = observed p95 usage.** This is what the scheduler reserves.
- **Set CPU limits high or omit them** for critical latency-sensitive services. Bursts are OK; throttling is not.
- **JVM in containers:** ensure `-XX:+UseContainerSupport` (default in Java 10+) and consider `-XX:ActiveProcessorCount` to match vCPU limit — else JVM sees host cores and creates too many GC threads.

### Cost of context switching
Every context switch costs ~1–10 microseconds plus cache pollution. A thread pool of 10,000 threads on 8 cores is spending significant CPU just switching. Prefer async I/O for I/O-bound work.

---

## 8. Memory: Heap, Off-Heap, Page Cache, OOM

### Categories of memory a service uses
1. **Heap** — where the application allocates objects (JVM heap, V8 heap, Go managed memory).
2. **Off-heap** — direct byte buffers, native library allocations, thread stacks.
3. **Page cache** — OS-level file cache. Invisible to your app but crucial for DB throughput.
4. **Shared / mapped memory** — memory-mapped files (mmap), shared segments.
5. **Overhead** — container runtime, sidecars, kernel.

### JVM heap sizing
Rule of thumb:
- **Heap size (`-Xmx`) = ~60% of container memory limit** for JVMs
- Rest goes to metaspace, code cache, direct buffers, thread stacks (default 1 MB × threads), GC overhead

Example: 4 GB container → `-Xmx2500m` is safer than `-Xmx3800m`.

### Garbage collection considerations
- **G1GC** (default modern): good balance, pause targets ~200 ms
- **ZGC / Shenandoah:** sub-10 ms pauses, more CPU overhead — pick if p99 latency matters
- **Parallel GC:** high throughput, long pauses — batch jobs only

Larger heaps = longer GC pauses (with older collectors). Don't reflexively increase heap; measure GC first.

### OOMKilled (Out Of Memory Killed)
The Linux kernel kills a process when the cgroup exceeds its memory limit. Kubernetes reports this as `OOMKilled`. Common causes:
- Memory leak
- Heap tuned larger than container limit
- Native allocations (DirectByteBuffer, native libs) not counted in heap
- Sudden traffic spike allocating more session data

**Detection:** `kubectl describe pod` → look for `Reason: OOMKilled`. Also watch `container_memory_working_set_bytes` vs limit.

### Page cache and databases
Postgres, MySQL, Elasticsearch rely heavily on the OS page cache. If your DB's working set is 100 GB and the machine has 128 GB of RAM (with 32 GB reserved for the DB process), the page cache holds most of the hot data — reads are effectively free.

**Corollary:** RAM is the cheapest performance you can buy for a database. Right-size to fit working set + 20% headroom.

### Memory bandwidth
DRAM bandwidth is finite (~50–100 GB/s per socket). At high load, multiple threads compete for it. Sign of saturation: high `stalled-cycles-backend` in `perf stat`, CPU usage plateaus below 100%.

---

## 9. Disk I/O: IOPS, Throughput, Latency, Queue Depth

### The three axes
- **IOPS** — operations per second (small random reads/writes)
- **Throughput** — MB/sec (sequential reads/writes)
- **Latency** — time per operation

You cannot maximize all three; they trade off.

### Disk latency reality
- NVMe SSD: ~100 µs random read, ~20 µs sequential
- SATA SSD: ~500 µs random read
- HDD: ~10 ms random read (spinning platters)
- Network-attached (EBS gp3): ~1 ms typical, can spike to 10 ms

### IOPS vs throughput trade
- Small random 4 KB reads → IOPS-bound
- Large sequential 1 MB reads → throughput-bound
- Databases: mostly small random → **IOPS is the bottleneck**
- Kafka, batch analytics: sequential → **throughput matters**

### AWS EBS specifics
- **gp3** — baseline 3,000 IOPS, up to 16,000; 125 MB/s baseline, up to 1,000 MB/s
- **io2** — up to 256,000 IOPS
- **Instance store (NVMe local):** massive IOPS, no persistence

### Queue depth
Number of I/O requests submitted but not completed. Higher queue depth = more parallelism = higher throughput (up to a limit). Databases tune this heavily.

```bash
iostat -x 1
# Look at:
#   %util   — how busy the device is
#   aqu-sz  — average queue depth
#   await   — average time per I/O
#   r/s w/s — reads and writes per second
```

### fsync and durability
When a DB commits, it calls `fsync()` to force data to disk. This is expensive — ~1 ms even on NVMe. High-write DBs batch commits (group commit) to amortize.

### Write amplification
Every logical write becomes multiple physical writes due to:
- WAL / redo log
- Index updates
- Compaction (LSM trees like Cassandra, RocksDB)
- Filesystem journal

A 10 GB/day logical write rate can produce 50 GB/day of physical writes. Consider this when sizing SSDs (write endurance in TBW).

---

## 10. Network I/O: Bandwidth, PPS, Connection Limits

### Bandwidth
Bits per second. Cloud VMs advertise limits (e.g., AWS `c6i.4xlarge` = 12.5 Gbps peak, ~5 Gbps sustained).

### Packets per second (PPS)
Often the real limit before bandwidth. A VM might handle 500k PPS. Small requests (< 1 KB) hit PPS limit before bandwidth.

Formula:
```
Effective bandwidth = min(bandwidth, PPS × packet_size)
```

### Latency in the network
- Same-AZ: ~0.5 ms round trip
- Cross-AZ: ~1–2 ms
- Cross-region (same continent): ~30–80 ms
- Cross-region (intercontinental): ~100–300 ms
- Public internet: highly variable, 50–500 ms

### TCP overhead
- **Handshake:** 1 round trip (3 packets)
- **TLS handshake:** 1–2 additional round trips (TLS 1.3 = 1 RTT)
- **Connection reuse (keep-alive) is essential.** A new TCP+TLS connection for each request can add 50 ms latency and 5× the CPU cost.

### Connection limits
- **File descriptors:** each socket = 1 fd. Default Linux limit is 1,024; raise to 1M for servers with `ulimit -n` and `/etc/security/limits.conf`.
- **Ephemeral ports:** outbound connections use 32,768–60,999 by default (~28k ports). If you exhaust, new connections fail. Fix: raise range, use connection pooling.
- **TIME_WAIT sockets:** closed connections linger 60 seconds; can pile up on high-churn clients. Tune `net.ipv4.tcp_tw_reuse=1` (with caution).

### Load balancer limits
- ALB: no hard connection cap, but limits per LCU
- NLB: 55,000 simultaneous connections per target per listener (undocumented but real)
- Ingress controllers (Nginx, Envoy): configurable, defaults often too low

### Bandwidth-delay product
```
BDP = bandwidth × RTT
```
For 10 Gbps × 50 ms = 62.5 MB. Your TCP window and socket buffers must be at least this large to fully use the link. Default Linux buffers are often too small for high-BDP paths; tune `net.ipv4.tcp_rmem` and `tcp_wmem`.

---

## 11. Blocking vs Non-Blocking I/O and Event Loops

### Blocking (synchronous) I/O
```python
data = db.query("SELECT ...")   # thread stops here
process(data)
```
- Simple to write
- **One thread per in-flight request**
- To handle 10,000 concurrent requests: need 10,000 threads
- Each thread has an 8 KB–1 MB stack → **memory dominates** at scale

### Non-blocking (asynchronous) I/O
```javascript
const data = await db.query("SELECT ...");   // yields to event loop
process(data);
```
- One thread handles thousands of connections
- OS mechanisms:
  - **epoll** (Linux) — level or edge triggered
  - **kqueue** (BSD, macOS)
  - **IOCP** (Windows)
  - **io_uring** (Linux 5.1+) — newer, batched, faster

### Event loop mechanics
1. Register interest in file descriptors (sockets, pipes, disk).
2. Call `epoll_wait()` — kernel returns list of ready FDs.
3. For each ready FD, execute the callback / resume the coroutine.
4. Loop.

### The C10k / C10M problem
- **C10k** (1999) — can we handle 10,000 concurrent connections on one machine? Solved by epoll/kqueue.
- **C10M** (2013) — 10 million connections. Requires bypassing kernel networking (DPDK, XDP) or careful tuning.

### When async I/O doesn't help
- CPU-bound work in an async handler **blocks the event loop** — every other request waits.
- Fix: offload CPU-heavy work to a worker thread pool.
- This is why Node.js "explodes" under crypto or image processing without worker threads.

### Language ecosystems
- **Java:** Netty, Vert.x, Project Reactor, virtual threads (Java 21+ Loom)
- **Node.js:** libuv, native async
- **Python:** asyncio, uvloop
- **Go:** goroutines + built-in scheduler on top of epoll
- **Rust:** tokio, async-std

Virtual threads (Java 21 Loom) blur the line — code looks blocking, runtime multiplexes onto few OS threads.

---

## 12. CPU-Bound vs I/O-Bound — How to Actually Tell

### The distinction
- **CPU-bound:** most time computing. CPU is busy. Adding CPU helps.
- **I/O-bound:** most time waiting. CPU is idle. Adding CPU is wasted; add concurrency.
- **Mixed:** most real services.

### How to measure

**CPU usage:**
```bash
top             # %CPU per process
mpstat -P ALL 1 # per-core utilization
```
- Sustained > 70% → CPU-bound
- Low CPU but high latency → I/O-bound

**Per-thread breakdown:**
```bash
top -H -p <pid>
pidstat -t 1 -p <pid>
```

**What's the CPU doing (compute vs stalled)?**
```bash
perf stat -p <pid> sleep 10
# Look for:
#   instructions per cycle (IPC) — high (>1.5) = doing real work
#                                  low (<0.5) = memory-stalled
#   stalled-cycles-frontend/backend
```

**Where is the wait?**
```bash
iostat -x 1     # disk-bound?
sar -n DEV 1    # network-bound?
ss -s           # socket stats
```

**Async runtime specifics:**
- Node.js: event loop lag → `perf_hooks.monitorEventLoopDelay`
- JVM: GC time as % of wall time → `-verbose:gc` or JFR
- Go: `runtime/pprof` — goroutine states

### Practical decision tree
1. Is `%CPU` high (>70%)? → CPU-bound. Scale vCPU or optimize hot paths.
2. Is `%CPU` low but latency high?
   - Is disk `%util` high? → Disk I/O bound. Add IOPS, cache, or shard.
   - Is network saturated? → Network I/O bound. Compress, reduce chatter.
   - Is downstream service slow? → External I/O bound. Add async concurrency, circuit-break.
3. Is memory near limit? → Might be swap thrash or GC pressure.

---

## 13. Stateless vs Stateful Services

### Stateless
- Holds **no client-specific data** between requests
- Any pod can serve any request
- **Trivial to scale horizontally** — add more pods, no data migration
- Examples: JSON APIs, authentication (with JWT), search fronting a DB

### Stateful
- Holds durable data that must be consistent and available
- Requires replication, leader election, consensus
- Scaling requires sharding + rebalancing (hard)
- Examples: databases, caches, brokers

### The design rule
**Push state into a small number of specialized stateful systems (DB, cache, broker). Keep all business logic stateless.** This is the foundation that makes cloud-native scaling possible.

### Sticky sessions — an antipattern
Routing a user always to the same server is stateful-at-the-edge. It complicates:
- Load balancing (uneven distribution)
- Deployment (session loss on pod restart)
- Failure recovery

Use externalized sessions (Redis, JWT) instead.

### Stateful workloads in Kubernetes
- Use `StatefulSet` for stable pod identity + persistent volumes
- Use `PodDisruptionBudget` aggressively
- Never trust automatic rebalancing — plan migrations explicitly
- Consider managed services (RDS, ElastiCache) unless you have specific reasons to self-manage

---

## 14. Vertical Scaling, Horizontal Scaling, and Their Limits

### Vertical (scale up)
Bigger machine — more CPU, RAM, disk.
- **Pros:** simple; some workloads only scale vertically (single-writer DBs)
- **Cons:** hard ceiling (largest instance available); single point of failure; downtime to resize; cost curve becomes exponential at the top end

### Horizontal (scale out)
More identical machines behind a load balancer.
- **Pros:** effectively unlimited; fault-tolerant; matches cloud pricing curve
- **Cons:** requires stateless design or sharding; distributed complexity (partial failure, network partitions)

### Amdahl's Law — the limit of parallelism
```
Speedup = 1 / ((1 − P) + P/N)
```
- **P** = fraction of work that can be parallelized
- **N** = number of processors
- If P = 0.95 (95% parallelizable), max speedup even with infinite processors = 20×
- **Serial bottlenecks dominate** — a shared DB, a single leader, a global lock all cap horizontal scaling

### Universal Scalability Law (USL)
Refines Amdahl by adding coordination cost:
```
Speedup = N / (1 + α(N − 1) + β × N × (N − 1))
```
- **α** = contention
- **β** = coherence / coordination cost
- Past a certain N, adding more nodes **reduces** throughput (coordination overhead exceeds gain). Classic in distributed DBs.

### Practical implication
Test horizontal scaling curves. Plot throughput vs pod count. If curve flattens or turns down, you've hit contention (shared DB, lock, cache) — solve that before adding more pods.

---

## 15. Sharding (Partitioning) in Depth

### What sharding solves
When one node can no longer hold the data or handle the write load, split it across multiple nodes by a **shard key**.

### Shard key selection — the most important decision
A good shard key has:
- **High cardinality** — many distinct values
- **Even distribution** — no hotspots
- **Query alignment** — most queries can be answered from one shard
- **Immutable** — changing shard key of a row = data migration

Bad shard keys:
- `country` — one country dominates
- `created_at` — all new writes go to newest shard (write hotspot)
- `status` — few values, uneven
- `user_id` for a B2B system where one enterprise user has 90% of data

Good shard keys:
- Hash of user_id (even distribution, but cross-user queries are cross-shard)
- Composite (tenant_id, entity_id) for multi-tenant systems

### Sharding strategies
- **Range-based:** contiguous ranges per shard (e.g., A–F, G–M). Easy scans but prone to hotspots on new inserts.
- **Hash-based:** hash(key) mod N. Even distribution, no efficient range scans.
- **Consistent hashing:** ring of hash values, nodes take arcs. Minimizes data movement when adding/removing nodes.
- **Directory-based:** lookup service maps key → shard. Flexible but adds a lookup hop.

### Cross-shard operations
- **Queries:** must scatter-gather across shards (slower)
- **Transactions:** require distributed transactions (2PC, Percolator) — expensive
- **Joins:** avoid; denormalize instead

### Resharding pain
Adding shards means moving data. Approaches:
- **Consistent hashing:** minimizes movement (~1/N of data)
- **Presharding:** create many logical shards upfront, distribute across fewer physical nodes; add physical nodes without resharding
- **Online resharding:** dual-write during migration, then cut over

### Hot shards
Even with a good shard key, real traffic is skewed. Celebrity users, viral products, or popular tenants create hot shards. Mitigations:
- Add a random suffix to hot keys (splits them across shards)
- Cache the hot data separately
- Dedicated shard for whales

---

## 16. Replication and Consistency Models

### Why replicate
- **Availability:** survive node failure
- **Read scaling:** spread reads across replicas
- **Geo-locality:** replicas near users
- **Backup:** replicas double as hot standby

### Replication topologies
- **Single-leader (primary-replica):** all writes to leader, async or sync replication to followers. Simple, most SQL DBs.
- **Multi-leader:** writes to multiple nodes, conflict resolution required. Complex.
- **Leaderless (Dynamo-style):** quorum reads/writes (N, R, W). Cassandra, DynamoDB.

### Sync vs async replication
- **Sync:** primary waits for replica ack before returning. Zero data loss on failover, higher latency.
- **Async:** primary returns immediately, replica catches up. Fast, but replica can lag → data loss on primary failure.
- **Semi-sync:** wait for at least one replica ack. Common middle ground.

### Consistency models (weakest to strongest)
1. **Eventual consistency:** replicas converge given enough time; reads may return stale data.
2. **Read-your-writes:** you always see your own writes (may not see others').
3. **Monotonic reads:** if you saw a value, you never see an older one.
4. **Causal consistency:** operations with a causal relationship are seen in order.
5. **Sequential consistency:** all clients see operations in same order (not necessarily real-time).
6. **Linearizable (strong):** operations appear instantaneous in real time. Most expensive.

Choose the weakest model that meets business needs — stronger = more coordination = higher latency / lower availability.

### CAP theorem
In a network partition, you must choose:
- **CP** (consistency + partition tolerance): become unavailable to preserve consistency. Examples: etcd, ZooKeeper, most SQL DBs in synchronous replication.
- **AP** (availability + partition tolerance): keep serving; accept stale/conflicting data. Examples: Cassandra (tunable), DynamoDB (in some modes).

**CAP is often misapplied.** In practice, partitions are brief; CAP applies during them. Most of the time you also need to reason about:

### PACELC — the more useful framework
- If **Partition (P)**: choose **A**vailability or **C**onsistency
- Else (E): choose between **L**atency and **C**onsistency

Every DB has a PACELC profile. DynamoDB is PA/EL by default. Traditional SQL is PC/EC.

### Replication lag
Async replicas trail the primary by milliseconds to seconds. Serving reads from replicas gives scale but risks stale data. Mitigations:
- Read from primary for critical / read-your-writes operations
- Session-consistent routing (stick to a lagging replica for a session)
- Bounded staleness (only serve if lag < threshold)

---

## 17. Caching Layers and Cache Pathologies

### Cache hierarchy
- **CPU cache (L1/L2/L3):** managed by hardware, nanoseconds
- **Application-local cache (Caffeine, Guava, in-process):** microseconds, small
- **Distributed cache (Redis, Memcached):** ~1 ms, shared across pods
- **CDN edge cache:** ~10–50 ms, geographically distributed

### Cache hit ratio is everything
Latency of a cache system is roughly:
```
avg_latency = hit_ratio × cache_latency + (1 − hit_ratio) × miss_latency
```
Miss latency is typically 10–100× cache latency. Small changes in hit ratio have huge impact.

### Eviction policies
- **LRU (Least Recently Used):** default, good general purpose
- **LFU (Least Frequently Used):** better for skewed access patterns
- **TinyLFU / W-TinyLFU:** modern combined policies (used by Caffeine)
- **FIFO:** simple, often bad
- **TTL-based:** time-bound freshness

### Cache invalidation
"There are only two hard things in Computer Science: cache invalidation and naming things." — Phil Karlton

Approaches:
- **Write-through:** update cache and DB on write. Consistent but slower writes.
- **Write-behind:** update cache immediately, DB async. Fast but risks loss.
- **Cache-aside (lazy):** app checks cache first, populates on miss. Most common.
- **TTL-only:** never explicitly invalidate; rely on expiration. Simple but stale.

### Cache pathologies

**Thundering herd / dog-pile / stampede:**
A popular key expires. Thousands of concurrent requests miss the cache and hit the DB simultaneously.
- **Fix 1:** request coalescing (singleflight) — only one request goes to DB; others wait.
- **Fix 2:** probabilistic early expiration — some requests refresh before TTL to avoid synchronized expiry.
- **Fix 3:** background refresh — never let it expire cold; refresh on schedule.

**Cache penetration:**
Requests for keys that don't exist bypass cache and hit DB. Attackers can exploit.
- Fix: cache negative results (with short TTL); use bloom filter.

**Cache avalanche:**
Many keys expire simultaneously (e.g., all set with same TTL at startup). DB gets flooded.
- Fix: randomize TTLs (jitter).

**Cache pollution:**
One-off scans (e.g., analytics) evict hot data.
- Fix: separate cache regions or reserved-frequency policies.

### Hot key problem
One popular key gets more traffic than a single Redis shard can serve.
- Fix: replicate to multiple keys; read-through with local cache in front.

---

## 18. High Availability: Failure Domains and Redundancy Math

### Failure domains (concentric)
1. **Process:** crash → restarted by orchestrator
2. **Node:** VM dies → rescheduled on another node
3. **Rack / row:** power or ToR switch fails → mitigated by rack diversity
4. **Availability Zone:** data center loses power → mitigated by multi-AZ
5. **Region:** entire cloud region outage (rare but real) → mitigated by multi-region
6. **Provider:** cloud provider outage → mitigated by multi-cloud (expensive, rarely worth it)

### Redundancy math

**N+1:** one extra unit beyond required.
- Need 10 pods for load → deploy 11.
- Survives one failure, not two simultaneously.

**N+2:** two spares.
- Better; survives a failure during maintenance.

**Cross-AZ math:**
- 3 AZs, deploy evenly. Losing one AZ = lose 33% of capacity.
- **Must size to handle full traffic on 2 AZs.**
- So if you need 100 pods for peak, deploy 150 (50 per AZ, so losing one leaves 100).

### Availability arithmetic
Multiple components in series (all must be up):
```
Availability = A₁ × A₂ × A₃ × ...
```
Three components each at 99.9% → 99.7% combined.

Multiple components in parallel (any one is enough):
```
Availability = 1 − (1 − A)ⁿ
```
Three replicas each at 99% → 99.9999% combined.

**Implication:** critical paths should minimize serial dependencies. Every additional hop costs 9s of availability.

### Nines and downtime budgets
| SLO | Downtime/year | Downtime/month |
|---|---|---|
| 99% | 3.65 days | 7.2 hours |
| 99.9% | 8.77 hours | 43.8 min |
| 99.95% | 4.38 hours | 21.9 min |
| 99.99% | 52.6 min | 4.4 min |
| 99.999% | 5.26 min | 26 sec |

Each 9 costs roughly 10× more to achieve.

---

## 19. Autoscaling: HPA, VPA, Cluster Autoscaler, and Their Traps

### HPA (Horizontal Pod Autoscaler)
Scales pod count based on metrics.
- CPU/memory (default)
- Custom metrics (RPS per pod, queue depth, latency)
- External metrics (Kafka lag, SQS depth)

### HPA math
```
desiredReplicas = ceil(currentReplicas × (currentMetricValue / desiredMetricValue))
```

### HPA traps
- **Slow to react.** Metrics scrape interval + control loop = 30–60 second lag. Not fast enough for sudden spikes.
- **Oscillation.** Aggressive scale-down can cause thrashing. Use `stabilizationWindowSeconds` and `behavior` policies.
- **Cold-start problem.** New pods take 30–60 seconds to become ready (JVM warmup, JIT, connection pool init). Real capacity trails HPA decisions.
- **Wrong metric.** Scaling on CPU when bottleneck is DB connections just adds pods that all wait on the same DB.

### VPA (Vertical Pod Autoscaler)
Adjusts CPU/memory requests based on observed usage.
- Useful for right-sizing over time
- **Does not play well with HPA on the same metric** — conflict.
- Requires pod restart to apply changes (unless in-place update supported).

### Cluster Autoscaler / Karpenter
Adds/removes nodes when pods are pending or nodes underutilized.
- Node startup: 60–180 seconds (image pull, kubelet init)
- **Pre-provision buffer nodes** for burst absorption

### Predictive vs reactive scaling
- **Reactive (HPA):** responds to observed load. Slow.
- **Predictive:** scales up ahead of known patterns (business hours, known sales). Faster, requires forecasting.
- **Scheduled:** static schedule (scale to 100 pods at 6 PM). Simple, effective for predictable diurnal patterns.

### The right autoscaling architecture
- Start with sufficient base capacity for baseline traffic.
- HPA absorbs moderate spikes.
- Scheduled scale-up for known events.
- Cluster autoscaler adds nodes when HPA runs out.
- Reserve headroom equal to biggest reasonable failure domain (1 AZ).

---

## 20. Resource Management in Kubernetes (Requests, Limits, QoS)

### Requests vs limits
- **Request:** guaranteed floor. Scheduler places pod on a node with at least this much free capacity.
- **Limit:** ceiling. Container is throttled (CPU) or killed (memory) if it exceeds.

### QoS classes
Kubernetes assigns each pod one of three QoS classes based on requests/limits:
- **Guaranteed:** requests == limits for all containers. Last to be evicted.
- **Burstable:** requests < limits. Can burst but risks eviction.
- **BestEffort:** no requests or limits. First to be evicted, unpredictable.

**Production rule:** critical services should be **Guaranteed** or carefully **Burstable**. Never BestEffort for user-facing services.

### CPU request/limit strategy
- **Requests = p95 usage** (based on measurement)
- **Limits = 1.5–2× request** OR omit for critical services
- Setting request == limit for CPU triggers CFS throttling on any spike → latency spikes

### Memory request/limit strategy
- Memory is not compressible (unlike CPU). Exceeding limit = OOMKilled.
- **Set memory request = limit** to avoid overcommit surprises.
- Size based on max observed working set + 20% headroom.

### Overcommit and node density
Sum of requests can exceed node capacity if you set limits > requests. Great for cost but risks eviction during spikes.

### Common resource anti-patterns
- No requests set → BestEffort → random evictions
- Memory limit == request but with a Java heap leak → OOMKilled every N hours
- CPU limit for latency-critical service → CFS throttling causes latency spikes
- Requests set based on max observed → wastes headroom, low node density

---

## 21. Load Testing Methodology

### Why load test
Every capacity estimate is a hypothesis until validated under realistic load. Assumptions about RPS per pod, latency, connection reuse, GC behavior, cache warmup — all wrong until measured.

### Types of tests
- **Baseline:** normal expected load. Verifies functional correctness under real conditions.
- **Stress:** ramp until something breaks. Finds the bottleneck.
- **Soak:** hold moderate load for hours or days. Finds leaks, GC drift, cert issues.
- **Spike:** sudden jump. Tests autoscaling, warm-up behavior.
- **Chaos:** load + injected failures. Tests resilience patterns.

### Realistic load requires realistic traffic mix
Testing one endpoint at 10× load tells you almost nothing about system behavior. Real traffic is a **mix** — 60% GETs, 25% POSTs, 10% search, 5% checkout, with realistic think times.

### Closed-loop vs open-loop
- **Closed-loop:** N virtual users, each sends a request, waits for response, sends next. Rate is bounded by response time — server slowdown reduces rate, masking latency.
- **Open-loop:** requests generated at a target rate regardless of responses. Correctly attributes latency; can pile up requests.

**Use open-loop for latency measurement.** Tools: `wrk2`, `k6` (with constant-arrival-rate executor), `Gatling` (throttle strategies).

### Test environment considerations
- **Ideal:** production-scale test environment. Rare; expensive.
- **Realistic:** scaled-down (e.g., 10%) with proportional load; extrapolate carefully.
- **Production traffic shadowing:** duplicate real production traffic to test environment. Best signal, no user impact.
- **Canary:** send small % of real traffic to new version.

### What to measure
- Latency percentiles (p50/p95/p99/p99.9) — from open-loop generator
- Throughput sustained without error rate rising
- Resource utilization (CPU, memory, network, disk) at target load
- Downstream impact (DB CPU, cache hit rate, error rates)
- **Time to recovery** after load is removed

### The knee curve
Plot latency vs load. Latency stays flat until a knee, then explodes. **Safe operating capacity is well below the knee.** The knee is your real max, minus safety margin.

---

## 22. Observability: RED, USE, SLIs, SLOs, Error Budgets

### Three pillars
1. **Metrics:** numeric time-series (Prometheus, DataDog). Cheap, aggregatable.
2. **Logs:** structured events (Loki, ELK). Detailed, expensive to store.
3. **Traces:** request paths across services (Jaeger, Tempo). Debugging distributed calls.

### RED method (for services)
For every service:
- **R**ate — requests per second
- **E**rrors — failed requests per second
- **D**uration — latency distribution

### USE method (for resources)
For every resource (CPU, memory, disk, network, DB connections):
- **U**tilization — how busy
- **S**aturation — queued work
- **E**rrors — failures

### SLIs, SLOs, SLAs
- **SLI:** metric you measure (% of requests <300 ms)
- **SLO:** internal target (99.9% of requests <300 ms over 30 days)
- **SLA:** contractual promise (usually weaker than SLO; breaking it costs money)

### Error budget
```
Error budget = 100% − SLO
```
If SLO is 99.9%, error budget is 0.1% (≈ 43 min/month of downtime).

**Usage:**
- Ship fast when budget is healthy.
- Slow down and prioritize reliability work when budget is burning.
- **Objective, blame-free way to balance velocity and stability.**

### Burn rate alerts
Alert on the **rate at which error budget is being consumed**, not on raw thresholds. A 30-day SLO burned at 10× normal rate → alert immediately. Burned at 2× → alert in a few hours. Reduces noise.

### Distributed tracing
- Every request assigned a trace ID; every service call is a span.
- Sample 1% on healthy traffic; 100% on errors.
- Reveals the actual latency contribution of each service — often uncovers a surprise slow dependency.

### Cardinality traps
Prometheus and similar systems store one time-series per unique label combination. Labels like `user_id` or `request_id` explode series count → memory and cost blow up.
- Keep label cardinality < ~10 unique values per label.
- Use logs/traces for high-cardinality diagnostics.

---

## 23. Failure Patterns: Cache Stampede, Thundering Herd, Retry Storms, Hot Shards

### Cache stampede (dog-pile)
Hot key expires; thousands of concurrent misses hit DB.
- **Fix:** singleflight (coalesce concurrent misses into one DB call).
- **Fix:** background refresh before expiry.
- **Fix:** stale-while-revalidate — return stale value, refresh async.

### Thundering herd
Many processes wake up simultaneously and contend for a resource. Classic case: N workers watch a queue; new item arrives, all wake, one succeeds, others sleep.
- **Fix:** exponential backoff with jitter.
- **Fix:** distributed locks with limited concurrency.

### Retry storm
Downstream is slow. Every caller retries. Traffic to downstream **increases** exactly when it's struggling. Positive feedback loop; downstream stays down.
- **Fix:** exponential backoff with **jitter** (adds randomness to prevent synchronized retries).
- **Fix:** retry budget (cap total retries across the system).
- **Fix:** circuit breaker (stop calling failing dependency).
- **Fix:** load shedding at the entry point.

### Hot shard / hot partition
One shard receives disproportionate traffic (celebrity user, viral item, sequential ID).
- **Fix:** add randomness to shard key (`hash(id + salt) mod N`).
- **Fix:** duplicate hot items across shards.
- **Fix:** cache hot items separately.
- **Fix:** rate-limit per-shard rather than per-cluster.

### Head-of-line blocking
One slow request blocks a queue. Common in single-threaded event loops.
- **Fix:** timeouts.
- **Fix:** priority queues.
- **Fix:** HTTP/2 multiplexing (removes HoL blocking at HTTP layer, but not TCP).
- **Fix:** QUIC / HTTP/3 (removes at transport layer).

### Metastable failure
System reaches a state where the failure sustains itself even after the original trigger is removed. Example: retry storm continues after initial slow query resolves, because retry backlog keeps DB overloaded.
- **Fix:** load shedding to break the feedback loop.
- **Fix:** kill the retry backlog manually if needed.

### Configuration change cascading failure
A config change (routing, feature flag, DNS) rolls out globally and something breaks in a way the change enabled.
- **Fix:** gradual rollout with automatic rollback on SLO burn.
- **Fix:** kill switches.
- **Fix:** review workflows for global-effect changes.

---

## 24. Backpressure, Circuit Breakers, Bulkheads, Timeouts

### Timeouts
- Every network call needs a timeout. Default (no timeout) means resources leak until process dies.
- Timeout budget should decrease down the call chain: if service A gives you 1s, you give service B 800ms, which gives service C 600ms.

### Circuit breakers
State machine wrapping a dependency:
- **Closed:** normal operation, requests flow through.
- **Open:** dependency is failing, requests fail fast (no call attempted).
- **Half-open:** periodic probe to test recovery.

**Purpose:** protect yourself and the downstream. Stop making things worse.

### Bulkheads
Isolate resource pools per dependency. A slow downstream shouldn't consume all your threads.
- Example: 20 threads for calls to Service A, 20 for Service B. If A is slow, B keeps working.

### Backpressure
Signal upstream to slow down when downstream is overloaded.
- **HTTP 429 (Too Many Requests):** explicit backpressure.
- **TCP flow control:** built-in at transport layer.
- **Reactive streams (Reactor, RxJava, Akka Streams):** demand-driven — consumer requests N items, producer sends N.

### Load shedding
When over capacity, deliberately drop requests to protect the healthy fraction. Better than serving everyone slowly and timing out.
- Priority-based: shed low-priority (background) traffic first.
- At the entry point (API gateway) is cheapest.

### Retry policies
- Always with exponential backoff and jitter.
- Idempotent operations only (retrying a non-idempotent operation risks duplicate side effects).
- Bounded (max retries, max total time).
- Distinguish transient vs permanent errors; don't retry 400s.

### Fallbacks
Graceful degradation when a dependency fails:
- Return cached / stale data
- Return default / empty response
- Skip the feature (recommendations)
- **Never** return silent errors that look like success.

---

## 25. Cost Awareness as an Engineering Discipline

### The cost hierarchy (typical cloud spend)
1. Compute (EC2, GKE nodes) — often 40–60%
2. Databases (managed RDS, Aurora, DynamoDB) — 15–25%
3. Network (data transfer, especially cross-AZ / egress) — 10–20%
4. Storage (EBS, S3) — 5–15%
5. Managed services (Kafka, ES, cache) — 10–20%

### Cost levers
- **Right-sizing:** most first estimates are 30–50% oversized. Measure and shrink.
- **Reserved / Savings Plans:** 30–70% discount for 1–3 year commitments. Use for baseline capacity.
- **Spot / preemptible instances:** 60–90% discount, can be reclaimed with ~2 min notice. Use for stateless async workers.
- **Storage tiering:** hot → warm → cold → archive. S3 lifecycle policies.
- **Data transfer:** cross-AZ costs money; keep chatty services co-located. Egress to internet is expensive; use CDN.
- **Idle resource cleanup:** unused EBS volumes, ELBs, RDS snapshots.

### FinOps discipline
- Tag every resource by team/service/environment.
- Weekly cost review dashboards per team.
- Cost per business transaction as a metric (e.g., $ per booking).
- Set budgets and alerts.

### The "cost is a bug" mindset
Excess spend is a latent bug. A 3× oversized service isn't safer — it hides real utilization and traffic patterns, and delays the tuning that reveals real limits.

---

## 26. The Sizing Workflow (Putting It All Together)

An end-to-end methodology any engineer can follow.

### Step 1 — Business inputs
Interview product / ops:
- Users (peak concurrent, DAU)
- Primary transactions per unit time
- Growth trajectory
- Launch geographies
- Known upcoming events / campaigns

### Step 2 — Traffic model
Derive every request type from primary metric:
- Read/write ratio
- Fan-out per user action
- Peak-to-average multiplier
- Burstiness

### Step 3 — SLOs
Set target latency percentiles and availability per endpoint:
- Interactive: p99 < 300 ms typical
- Batch: p99 < a few seconds
- Async: measured by lag, not latency

### Step 4 — Initial sizing
Little's Law + heuristics:
- RPS per pod (industry ranges by workload type)
- Concurrency per pod
- Utilization target 60–70%
- Headroom for AZ failure + rolling updates
- **This is a hypothesis, not truth.**

### Step 5 — Data tier sizing
Independent from app tier:
- Writes/sec → IOPS + WAL bandwidth
- Reads/sec → cache hit rate + replica count
- Working set → RAM sizing
- Connection count → pool sizing (PgBouncer, ProxySQL)

### Step 6 — Load test harness
- Reproduce full traffic mix
- Open-loop generator
- Realistic think times, session behavior

### Step 7 — Benchmark each service in isolation
- Sweep from 10% to 200% of target RPS
- Plot latency knee curve
- Identify bottleneck resource (CPU, DB, network)

### Step 8 — End-to-end load tests
- Ramp to 25%, 50%, 100%, 150% of expected peak
- Watch for cascading effects (DB CPU, cache hit rate)
- Fix bottlenecks, iterate

### Step 9 — Tune runtimes
- JVM: GC choice, heap size, ergonomics
- Connection pools: DB, HTTP, Redis
- Thread pools sized to underlying resource
- OS: file descriptors, TCP tuning, ephemeral ports

### Step 10 — Autoscaling
- HPA on the right metric (rarely CPU alone)
- Stabilization windows to prevent thrash
- Baseline capacity for burst absorption

### Step 11 — Chaos + failover drills
- Kill pods, nodes, AZs
- Simulate downstream failure
- Verify circuit breakers, retries, fallbacks

### Step 12 — Production observation and right-sizing
- First 2 weeks: observe actual behavior
- Expect surprises (usually 1–2 services are undersized, others oversized)
- Adjust; repeat quarterly

---

## 27. Common Pitfalls and Anti-Patterns

1. **Sizing off average instead of peak.** Systems die at the peak of the peak.
2. **Sizing off primary metric only.** Every user action fans out to many backend calls.
3. **Ignoring tail latency.** Averages are for status reports; p99 is for engineering.
4. **Testing with closed-loop generators.** Hides latency; you'll be surprised in production.
5. **Testing one endpoint at a time.** Real load is mixed; interactions dominate.
6. **CPU limits equal to requests.** CFS throttling causes silent latency spikes.
7. **Same TTL for all cache keys.** Synchronized expiry → avalanche.
8. **Retrying without jitter.** Synchronized retries → retry storm.
9. **No timeouts on network calls.** Hangs propagate; resources leak.
10. **No circuit breakers.** One dependency's failure becomes your failure.
11. **Ignoring cardinality in metrics.** Prometheus goes OOM at scale.
12. **Autoscaling on CPU when bottleneck is elsewhere.** Adds pods that all wait on the same DB.
13. **Single-shard hot key.** Celebrity user or viral item overloads one node.
14. **No read-your-writes consistency where users need it.** Users see "your comment posted" then it disappears.
15. **DB connection pool too small.** DB is idle, app is starved.
16. **DB connection pool too large.** DB context-switches itself to death.
17. **Sizing once and never revisiting.** Traffic evolves faster than assumptions.
18. **Confusing IOPS with throughput.** A gp3 volume with 3,000 IOPS doesn't mean 3,000 MB/s.
19. **Trusting cloud instance labels without measuring.** "Up to 10 Gbps" ≠ sustained 10 Gbps.
20. **Deploying stateless services with sticky sessions.** Fights the design; complicates every scaling decision.
21. **No load shedding.** Overload leads to full outage instead of degraded service.
22. **Chasing five 9s everywhere.** Cost is exponential; usually only a few flows need it.
23. **Not distinguishing cost of failure vs cost of latency.** Different SLOs for different flows.
24. **Building for 100× current scale prematurely.** YAGNI applies to architecture too.
25. **Building for 1× current scale.** You'll be re-architecting in 6 months.

---

## 28. Glossary

- **Amdahl's Law:** ceiling on parallel speedup, limited by serial fraction.
- **Availability Zone (AZ):** isolated data center within a cloud region.
- **Backpressure:** signaling upstream to slow down under overload.
- **BestEffort / Burstable / Guaranteed:** Kubernetes QoS classes based on request/limit config.
- **CAP theorem:** during a network partition, choose Consistency or Availability.
- **CFS throttling:** Linux scheduler pausing a container that exceeds CPU limit.
- **Circuit breaker:** pattern that stops calling a failing dependency to prevent cascading failure.
- **Closed-loop testing:** load generator that waits for response before sending next request; hides latency.
- **Concurrency:** number of tasks in progress simultaneously.
- **Consistent hashing:** ring-based sharding that minimizes data movement when adding/removing nodes.
- **Cv (coefficient of variation):** measure of service time variance; higher = worse tail latency at same utilization.
- **Error budget:** allowed unreliability (100% − SLO); consumed by outages.
- **epoll:** Linux kernel mechanism for scalable non-blocking I/O.
- **Failure domain:** blast radius of a failure (process, node, AZ, region).
- **HPA (Horizontal Pod Autoscaler):** Kubernetes controller that scales pods based on metrics.
- **Idempotency:** repeating an operation yields the same result — required for safe retries.
- **IOPS:** disk operations per second.
- **Kingman's formula:** approximation for queueing delay; explains why utilization > 80% is dangerous.
- **Linearizability:** strongest consistency model; operations appear instantaneous globally.
- **Little's Law:** L = λ × W; concurrency = arrival rate × time in system.
- **OOMKilled:** kernel-terminated container that exceeded memory limit.
- **Open-loop testing:** load generator sends at target rate regardless of responses; correctly measures latency.
- **PACELC:** extension of CAP that also considers latency vs consistency in normal operation.
- **PDB (Pod Disruption Budget):** guarantees minimum available pods during voluntary evictions.
- **Percentile latency (p95/p99):** value below which that fraction of requests fall.
- **Retry storm:** amplifying feedback loop of retries overwhelming a failing dependency.
- **SLI / SLO / SLA:** indicator (measurement) / objective (internal target) / agreement (contract).
- **SMT (Simultaneous Multi-Threading):** presenting one physical core as two logical threads; called Hyper-Threading by Intel.
- **Sharding:** splitting data across nodes by a key.
- **Singleflight:** pattern that coalesces concurrent identical requests into one.
- **Thundering herd:** many processes waking simultaneously and contending for a resource.
- **Universal Scalability Law (USL):** refines Amdahl by adding coordination cost; predicts throughput can decrease past a scale threshold.
- **Utilization:** fraction of capacity in use; target 60–70% to keep queueing delay manageable.
- **vCPU:** one hardware thread as exposed to VM/container.
- **VPA (Vertical Pod Autoscaler):** adjusts container CPU/memory requests over time.
- **Write amplification:** ratio of physical writes to logical writes (WAL + indexes + compaction).

---

*End of document. This is a self-contained conceptual reference intended as a source for NotebookLM audio or video generation. It deliberately excludes any specific product architecture or case study — the goal is durable, transferable concepts.*
