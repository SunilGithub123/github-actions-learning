# Infrastructure Capacity Planning — Self-Test (20 Questions)

> Mix of conceptual, calculation, and scenario questions covering the concepts-only reference.
> Answers and full explanations are at the bottom. Try each question before looking.

---

## Questions

### Q1 — Little's Law (calculation)
A service receives **4,000 RPS** with an average response time of **250 ms**. How many concurrent in-flight requests are in the system at any moment? How many worker threads do you minimally need across your pod fleet if each thread handles one request at a time?
-1,000 concurrent requests, 1,000 threads
Little's Law: L = λ × W
•
λ = 4,000 req/sec
•
W = 0.250 sec
•
L = 4,000 × 0.25 = 1,000 concurrent in-flight requests
Minimum threads = 1,000 (since each thread handles one request at a time, you need at least one thread per in-flight request).
But in practice, never provision exactly 1,000
That's the theoretical floor at 100% utilization — which is a trap (Kingman's formula: as ρ → 1, queue time explodes).
Add headroom:
Factor                                  Multiplier                  Why
Target utilization ~65%                 ÷ 0.65 → ~1,540           Keep queueing delay bounded  
Traffic burstiness (peak/avg ~1.5×)     × 1.5 → ~2,300          Absorb spikes without saturating
AZ failure headroom (lose 1 of 3 AZs)   × 1.5 → ~3,450          Survive AZ outage at full load
Latency variance (p99 ≫ avg)           small buffer             Slow requests hold threads longer

Realistic provisioning: ~3,000–3,500 threads across the fleet.
Then translate to pods
If each pod runs, say, 200 threads (tuned to CPU count and blocking behavior):
3,500 / 200 ≈ 18 pods minimum, then round up for HPA headroom → ~22–25 pods.
Gotcha
This assumes each request actually needs a dedicated thread (classic blocking I/O model — Tomcat, servlet, sync JDBC). If the service is async / reactive (Netty, WebFlux, Node.js, Go goroutines), one OS thread can multiplex thousands of in-flight requests, and the bottleneck shifts to CPU and connection pool size, not thread count.

Putting it together — decision formula
minReplicas = MAX(
trough_pods × 1.5,           // AZ failure
trough_pods × 2,             // spike absorption
quorum_minimum,              // 2 or 3
trough_pods / 0.75           // rolling deploy safety
)

Worked example (our booking service)
• Peak: 4,000 RPS → 22 pods steady-state
• Trough: 400 RPS (10% of peak) → 2 pods raw
• AZ headroom: 2 × 1.5 = 3
• Spike absorption: 2 × 2 = 4
• Quorum: n/a (stateless) → 2
• Deploy safety: 2 / 0.75 = 3

minReplicas = max(3, 4, 2, 3) = 4
I'd probably set it to 5 for a cushion, and 10 if the service is critical revenue path (booking, payments) — the extra $$ is cheap insurance vs. a paged engineer at 3 AM.
Gotchas
1.Don't set min = 1. Ever, for production. One pod = one bug = full outage during restart.
2.Watch your DB connections. Every min pod holds idle connections. 50 min pods × 20 conns = 1,000 idle DB connections doing nothing.
3.Cost vs. availability tradeoff. Higher min = higher baseline cost but faster spike response and better resilience. For revenue-critical paths, always err high.
4.Reconsider quarterly. Traffic patterns change — a min that was right 6 months ago may be over- or under-provisioned now.

---

### Q2 — Reverse Little's Law (calculation)
You have **200 worker threads** across your fleet. Target response time is **100 ms**. What is the maximum sustainable throughput before requests start queueing?

> 2000 rps

Little's Law rearranged: λ = L / W = 200 / 0.1 = 2,000 RPS
That's the theoretical ceiling at 100% utilization.
But "sustainable" ≠ "ceiling"
At 2,000 RPS you're running at ρ = 1.0 — the danger zone. Kingman's formula says queue wait time explodes as ρ → 1:
Utilization (ρ)   Effective throughput What happens
0.5         1,000 RPS   Wait ≈ service time. Comfortable.
0.7         1,400 RPS   Wait ≈ 2.3× service time. Healthy target.
0.8         1,600 RPS   Wait ≈ 4× service time. Getting warm.
0.9         1,800 RPS   Wait ≈ 9× service time. Fragile.
0.95        1,900 RPS   Wait ≈ 19× service time. One hiccup = meltdown.
1.0         2,000 RPS   Infinite queue growth. System collapses.

The right answer depends on what "sustainable" means
•"Before queueing starts at all" → strictly, any ρ > 0 has some queueing. Practically: ~1,400 RPS (ρ = 0.7).
•"Before p99 blows past SLO" → ~1,600–1,800 RPS, depending on variance (CV²).
•"Absolute max before collapse" → 2,000 RPS — but you'll never actually hit it sustainably. Any burst, GC pause, or slow query pushes you over.
Rule of thumb
Plan capacity at 65–70% of theoretical max. So for 200 threads at 100 ms:
• Design target: ~1,400 RPS
• Alert at: ~1,600 RPS (80%)
• Hard ceiling: 2,000 RPS (don't ever operate here)
Gotcha — variance matters more than average
Little's Law uses average W. If your latency has high variance (some requests take 500 ms), those slow ones hold threads longer and effective capacity drops. A service with p50=50ms, p99=500ms behaves worse than one with flat 100ms even at the same average.
So "2,000 RPS" is right for the exam question, but in production you'd say "~1,400 RPS sustainable, 2,000 is the cliff."

Great — ρ (rho) is one of the most important concepts in capacity planning. Let me break it down completely.
What is ρ?
ρ = utilization = the fraction of time a server (or thread, or CPU) is busy doing work.
ρ = arrival rate / service rate
ρ = λ / μ
ρ = (work coming in) / (work you can do)
Range: 0 to 1 (0% to 100%).
Simple example
You have 1 barista. She makes 1 coffee per minute (μ = 1/min).
Customers arrive at
ρ
What happens
0.3/min
0.3 (30%)
She's idle 70% of the time. No queue.
0.5/min
0.5 (50%)
Idle half the time. Occasional 1-person queue.
0.7/min
0.7 (70%)
Busy most of the time. Small steady queue.
0.9/min
0.9 (90%)
Barely keeping up. Long queue builds during bursts.
1.0/min
1.0 (100%)
Exactly at capacity. Queue grows forever.
1.1/min
1.0
Impossible steady state — queue → ∞, collapse.
Why ρ = 1.0 is catastrophic (not "perfectly efficient")
Intuition says: "100% busy = maximum efficiency, right?"
Wrong. Here's why:
1. Real traffic isn't smooth — it's bursty
   Even if the average arrival rate equals service rate, bursts happen. When 3 customers arrive in the same minute (instead of 1), the barista falls 2 minutes behind. With no idle time to catch up, she never recovers.
   At ρ < 1, idle periods drain the queue. At ρ = 1.0, there are no idle periods — every burst adds to a permanent backlog.
2. Kingman's formula — the math of pain
   Average wait time in queue:
   W_q ≈ (ρ / (1 - ρ)) × service_time × variance_factor
   Plug in ρ values:
   ρ
   ρ / (1-ρ)
   Wait multiplier
   0.5
   1
   1× service time
   0.8
   4
   4× service time
   0.9
   9
   9×
   0.95
   19
   19×
   0.99
   99
   99×
   1.0
   ∞
   Infinite
   At ρ = 1.0, the denominator (1 - ρ) becomes 0 → queue and wait time explode to infinity.
3. Graphical intuition — the "hockey stick"
   Wait time
   ↑
   │                              ▲
   │                            ╱ │
   │                          ╱   │  ← cliff
   │                       ╱      │
   │                    ╱         │
   │              ___╱            │
   │      _______╱                │
   │_____╱                        │
   └──────────────────────────────┴──→ ρ
   0    0.5    0.7   0.8  0.9  1.0
   Below 70%: latency barely moves. Between 70–90%: latency doubles/quadruples. Above 95%: latency explodes. At 100%: system dies.
   Back to your question — "running at ρ = 1.0"
   In our thread example:
   •
   200 threads, each takes 100ms per request → each thread does 10 req/sec
   •
   Fleet service rate μ = 200 × 10 = 2,000 req/sec
   •
   If arrival λ = 2,000 → ρ = 2,000/2,000 = 1.0
   What "ρ = 1.0" means physically:
   •
   Every thread is busy every millisecond
   •
   No thread ever gets a free moment to pick up a queued request faster than one arrives
   •
   The moment ANY perturbation happens (GC pause, slow DB query, network blip), the queue starts growing
   •
   Because ρ = 1.0, there's no spare capacity to drain that queue → it grows forever
   •
   Request wait times climb → threads held longer → effective ρ > 1 → death spiral
   This is called metastable failure: system runs "fine" at ρ = 1.0 for a while, then a tiny trigger causes total collapse and it can't self-recover even after the trigger goes away.
   Why we target ρ = 0.6–0.7
   That gap between your operating point and 1.0 is called headroom. It exists to absorb:
1.
Traffic bursts (real traffic has CV² ≈ 1 or higher)
2.
Latency spikes (slow query = thread held 10× longer = temporarily higher ρ)
3.
Failure of some capacity (lose 1 AZ = lose 33% capacity → ρ jumps from 0.65 to ~0.97)
4.
HPA reaction time (need to survive 60s before new pods come online)
At ρ = 0.65, all four can happen simultaneously and you'd still land at ρ ≈ 0.95 — bad but recoverable. Start at ρ = 0.9 and any one of them puts you at ρ > 1.
Analogy: highway traffic
•
ρ = 0.3 — Sunday morning. 65 mph. Smooth.
•
ρ = 0.7 — Weekday off-peak. Still 60 mph. Occasional slowdowns.
•
ρ = 0.85 — Rush hour approaching. 40 mph. One brake tap causes a wave.
•
ρ = 0.95 — Peak rush. 15 mph. Constant stop-and-go.
•
ρ = 1.0 — Total gridlock. One accident = highway closed for hours.
Highways collapse the same way servers do — and for the same mathematical reason.
TL;DR
•
ρ = utilization = busy time fraction
•
ρ = 1.0 means zero spare capacity
•
Real systems have variance → they NEED spare capacity to survive bursts
•
Kingman's formula: wait time → ∞ as ρ → 1
•
Never design for ρ > 0.7 in production. Alert at 0.8. Panic at 0.9.

---

### Q3 — Percentile intuition
Your service dashboard shows:
- Average latency: 80 ms
- p50: 60 ms
- p95: 250 ms
- p99: 1,500 ms

At **2,000 RPS**, roughly how many users **per second** experience latency worse than 1,500 ms?

p99 = 1,500 ms means 99% of requests are faster than 1,500 ms, so only 1% are slower.
Calculation
Slow requests/sec = 2,000 RPS × (1 - 0.99)
= 2,000 × 0.01
= 20 requests/sec
Answer: ~20 users/second experience latency worse than 1,500 ms.
How to read percentile notation
Notation
Means
Fast fraction
Slow fraction
p50 = 60 ms
50% of requests ≤ 60 ms
50%
50%
p95 = 250 ms
95% of requests ≤ 250 ms
95%
5%
p99 = 1,500 ms
99% of requests ≤ 1,500 ms
99%
1%
p99.9 = 4,000 ms
99.9% ≤ 4,000 ms
99.9%
0.1%
Rule: the number after "p" is the % of requests that are at or below that latency.
Scale that 1% up — it's bigger than it sounds
At 2,000 RPS:
Window
Slow requests (> 1,500 ms)
Per second
20
Per minute
1,200
Per hour
72,000
Per day
1,728,000
1.7 million angry users per day from "just 1%." That's why tail latency matters.
Also worth noting from your dashboard
Look at the shape of the distribution:
•
avg (80) ≈ p50 (60) → most requests are fast
•
p95 (250) is 4× the median → moderate tail
•
p99 (1,500) is 25× the median → very heavy tail
That p99/p50 ratio of 25 screams "something is very wrong with the slow 1%." Common causes:
•
GC pauses (JVM stop-the-world)
•
Lock contention
•
Cold cache misses hitting slow DB
•
Retries after timeout
•
One slow downstream dependency
Gotcha — tail latency compounds
If a single page makes 10 backend calls, the chance ALL of them stay under 1,500 ms is:
0.99^10 = 0.904 → only ~90%
So 10% of page loads will have at least one slow call → user-visible slowness. At 20 backend calls, it's ~18%. This is the multiplication problem — tail latency at the service level becomes typical latency at the page level.
TL;DR
•
At 2,000 RPS → 20 slow users/sec → ~1.7M/day
•
Tail latency looks tiny per-request but is huge in aggregate and multiplies across dependencies


---

### Q4 — Tail amplification (calculation)
A page loads by making **10 backend calls in parallel**. Each service has p99 = 300 ms (i.e., 99% of calls under 300 ms). Roughly what percentage of page loads complete fully within 300 ms?

0.99^10 = 0.904 → only ~90%

**Bonus:** What if the page makes **50** backend calls?

0.99^50 = 0.605 → only ~60%

10 parallel calls: 0.99¹⁰ = 0.9044 → ~90.4% of pages complete fully within 300 ms.
That means ~9.6% of pages are slow — nearly 1 in 10 users sees a laggy page, even though each service is "99% fine."
50 parallel calls: 0.99⁵⁰ = 0.6050 → ~60.5% of pages complete within 300 ms.
~40% of pages are slow. Almost half your users have a bad experience despite every backend meeting its SLO.
Why "parallel" matters here
Since calls run in parallel, the page waits for the slowest one (max of all latencies). The page is fast only if ALL calls are fast:
P(page fast) = P(call₁ fast) × P(call₂ fast) × ... × P(callₙ fast)
= 0.99 × 0.99 × ... × 0.99
= 0.99ⁿ
If calls were sequential, it's the same probability math for "all fast" — but total latency = sum of individual latencies, so the picture is even worse (any slow call directly adds to page time).
The scaling table — memorize this
# backend calls
P(all under p99)
% slow pages
1
99.0%
1%
5
95.1%
4.9%
10
90.4%
9.6%
20
81.8%
18.2%
50
60.5%
39.5%
100
36.6%
63.4%
230
10.0%
90% — most pages slow!
460
1.0%
99%
Key insight: at ~70 dependencies, half your pages are slow. Modern microservice pages easily hit 50–200 backend calls per render.
The engineering implications
1. Your service SLO must be TIGHTER than your page SLO
   If the product wants p99 page < 300 ms and the page fans out to 50 services:
   •
   You need each service at roughly p99.98 < 300 ms
   •
   Because 0.9998⁵⁰ ≈ 0.99 → 99% good pages
   •
   Individual service SLOs need 2 extra "nines" for every 100 dependencies
2. Reduce fan-out
   •
   Batch calls (GraphQL, BFF pattern)
   •
   Cache aggressively (turn network calls into memory reads)
   •
   Denormalize (fewer joins across services)
3. Hedged requests (Google's trick)
   Send the request to 2 replicas after a short delay (say, at p95). Take whichever responds first. This clips the tail because the "slow one" no longer dominates.
   Effect: turns 0.99ⁿ into approximately (1 - 0.01²)ⁿ = 0.9999ⁿ.
   •
   50 calls: 0.9999⁵⁰ = 0.995 → 99.5% good pages vs 60% without hedging!
4. Timeout + graceful degradation
   Set per-call timeout at, say, 250 ms. If a call misses, render the page with a placeholder for that section instead of blocking the whole page. Trades completeness for speed.
   Gotcha — the p99 lie in fan-out systems
   Teams often report "our service is p99 = 300 ms, we hit SLO ✅" and celebrate. Meanwhile the frontend team is drowning in "site is slow" complaints, because 50 such services × 1% tail = a broken experience.
   Fix: measure user-facing page latency (RUM — Real User Monitoring), not just backend latency. That's the number that actually matters.
   TL;DR
   •
   10 calls × p99 = 90% good pages (10% slow)
   •
   50 calls × p99 = 60% good pages (40% slow)
   •
   Tail latency multiplies — service-level "1%" becomes user-visible "40%"
   •
   Fix: tighter per-service SLOs, hedged requests, fewer dependencies, timeouts + fallback


---

### Q5 — Utilization trap
Two servers handle the same load. Server A runs at **50% utilization**. Server B runs at **90% utilization**. Using the Kingman approximation intuition (`ρ / (1-ρ)`), roughly how much higher is Server B's queueing delay than Server A's, per unit of service time?

Apply the Kingman intuition ρ / (1 − ρ) to both:
Server
ρ
ρ / (1 − ρ)
Queue delay (× service time)
A
0.50
0.5 / 0.5
1×
B
0.90
0.9 / 0.1
9×
Ratio: 9 / 1 = 9× higher queueing delay on Server B.
What this means concretely
If service time = 100 ms:
Server
Queue wait
Total response time (queue + service)
A (50% util)
~100 ms
~200 ms
B (90% util)
~900 ms
~1,000 ms
Server B is 5× slower end-to-end, while doing only 1.8× more work (90% vs 50%). Terrible tradeoff.
The "utilization trap" — visualized
ρ
ρ/(1−ρ)
Delay multiplier
Comment
0.1
0.11
0.1×
Wasteful — buying too much capacity
0.3
0.43
0.4×
Very safe
0.5
1.00
1×
Comfortable baseline
0.7
2.33
2.3×
Sweet spot — good utilization, bounded latency
0.8
4.00
4×
Getting warm
0.9
9.00
9×
Fragile
0.95
19.0
19×
Any perturbation = disaster
0.99
99.0
99×
Meltdown imminent
The curve is non-linear — every 10% of extra utilization past 70% costs you disproportionately more latency.
Why managers/execs get this wrong
Naive view: "Server B is 90% utilized — that's efficient! Server A at 50% is wasteful. Let's downsize A."
Reality: Server B is on the cliff edge. One traffic burst, one GC pause, one slow query, and it tips into ρ > 1.0 → death spiral. Server A has headroom to absorb variance.
"Utilization" and "efficiency" are not the same thing. True efficiency is:
•
Meeting SLO ✅
•
With minimum resources ✅
•
While surviving realistic disturbances ✅
Server B fails the third test.
The real formula (with variance)
Kingman's full approximation:
W_q ≈ (ρ / (1-ρ)) × ((C_a² + C_s²) / 2) × service_time
Where:
•
C_a² = squared coefficient of variation of arrivals (burstiness)
•
C_s² = squared coefficient of variation of service time (latency variance)
For typical web traffic (Poisson arrivals, some service variance): (C_a² + C_s²) / 2 ≈ 1, so the simplified ρ/(1−ρ) works.
For bursty traffic (marketing spikes, retry storms): that variance term can be 2× or 5×, making the queue even worse at high ρ.
Practical takeaways
1.
Target ρ = 0.65–0.70 for latency-sensitive services.
2.
Batch/async workloads can run hotter (ρ = 0.85–0.9) — no user waiting.
3.
Anything user-facing with a tight SLO → keep ρ ≤ 0.7. The "wasted" capacity is buying you predictable latency.
4.
Alert when ρ > 0.8, page when > 0.9.
TL;DR
•
9× higher queueing delay on Server B (0.9 → 9, 0.5 → 1, ratio 9:1)
•
Kingman says latency grows hyperbolically as ρ → 1
•
90% utilization looks efficient but is actually fragile and slow
•
Pay for headroom — it buys you predictable latency and burst tolerance



---

### Q6 — vCPU vs physical core
An AWS `c6i.8xlarge` (Intel, Hyper-Threaded) advertises **32 vCPUs**. How many **physical cores** does it have? If your CPU-bound benchmark shows 1,000 rps per physical core, roughly what rps should you expect from the whole machine (accounting for SMT's typical ~25% boost)?

Physical cores
On Intel with Hyper-Threading (SMT):
physical cores = vCPUs / 2 = 32 / 2 = 16 cores
16 physical cores.
Expected RPS
Baseline (physical cores only) = 16 × 1,000 = 16,000 rps
SMT boost (~25%)               = 16,000 × 1.25 = 20,000 rps
~20,000 rps for the whole machine.
The key insight
vCPU ≠ physical core. On Intel/AMD with SMT enabled:
•
1 physical core → 2 vCPUs (2 hardware threads sharing one core's execution units)
•
The second thread is NOT a full CPU — it just fills in when the first thread stalls (cache miss, memory wait)
Typical SMT uplift: 15–30% — nowhere near the "2×" the vCPU count suggests.
Why not 2× (32,000 rps)?
The two hyper-threads on one core share:
•
Execution units (ALUs, FPUs)
•
L1/L2 cache
•
Branch predictor
•
Memory bandwidth
They only benefit when one thread is stalled (waiting for memory) and the other can use idle execution units. For:
•
CPU-bound, cache-friendly work (tight loops, math) → SMT gains ~10–20%
•
Memory-latency-bound work (pointer chasing, big hashmaps) → SMT gains 30–40% (lots of stalls to fill)
•
Rare pathological cases (crypto AES-NI, AVX-heavy) → SMT can actually HURT (contention on shared units)
Sizing implications
What you think
What you actually get
32 vCPUs → 32× single-core throughput
~20× single-core throughput
"I have 32 cores of parallelism"
You have 16 real cores + 16 opportunistic threads
Kubernetes limits.cpu: 32 = full machine
Requesting 32 vCPUs pins you to a full physical-core machine's worth of scheduling, but performance ≠ 32 cores
Practical rule for capacity planning
Never size based on vCPU count alone. Always benchmark:
1.
Run your workload on 1 vCPU → measure rps_per_vcpu_1
2.
Run on full machine (all vCPUs) → measure rps_per_vcpu_full
3.
Compute ratio: rps_per_vcpu_full / rps_per_vcpu_1 — this is your SMT efficiency for this workload
Typical results:
•
Web/API services: ratio ≈ 0.6 (each vCPU delivers 60% of a "pure" core)
•
Java GC-heavy: ratio ≈ 0.5
•
CPU-bound scientific: ratio ≈ 0.55
•
I/O-bound: ratio ≈ 0.7 (I/O waits let SMT shine)
Then plan with effective_cores = vCPUs × ratio.
Cloud-specific gotchas
AWS
•
Intel/AMD instances (c6i, m6i, r6i, c6a, m6a) → SMT enabled by default, 2 vCPUs/core
•
Graviton (ARM) instances (c7g, m7g, r7g) → no SMT, 1 vCPU = 1 physical core. Graviton's vCPU count IS the physical core count. Simpler, and often more predictable performance per vCPU.
Kubernetes
•
resources.requests.cpu: 1 = 1 vCPU = half a physical core on Intel
•
CFS quotas count vCPU-seconds, not core-seconds
•
A pod requesting 8 vCPUs might land on 4 physical cores with SMT siblings
When to disable SMT
•
Latency-critical low-jitter workloads (HFT, telecom): disable SMT for predictability — sibling thread noise causes p99 jitter
•
Security-sensitive (multi-tenant): SMT introduces side-channel attack surface (L1TF, MDS)
•
Benchmark-sensitive: SMT makes results noisier; disable when profiling
Quick reference table
Instance family
vCPU/core
Notes
AWS c6i, m6i, r6i (Intel)
2 (SMT)
~20-25% SMT boost typical
AWS c6a, m6a (AMD)
2 (SMT)
Similar to Intel
AWS c7g, m7g (Graviton)
1 (no SMT)
1 vCPU = 1 real core
GCP N2 (Intel)
2 (SMT)
Standard
GCP T2A (Ampere ARM)
1
No SMT
Azure Fsv2 (Intel)
2 (SMT)
Standard
TL;DR
•
c6i.8xlarge: 32 vCPU = 16 physical cores (÷ 2 because SMT)
•
~20,000 rps = 16,000 (cores) × 1.25 (SMT boost)
•
SMT gives ~15–30%, not 2×
•
Graviton has NO SMT — vCPU count equals physical cores
•
Always benchmark on your actual workload; don't trust vendor vCPU counts for capacity math


---

### Q7 — CFS throttling
Your Kubernetes pod has `cpu: request=500m, limit=500m`. During a spike, the container tries to use 700m worth of CPU for 30 ms out of a 100 ms scheduling period. What happens?
it will run for 21 ms so its fine

Your answer, expanded
CPU consumed = rate × time
= 700m × 30 ms
= 0.7 × 30 ms
= 21 ms of CPU time
Budget for the 100ms window:
budget = 500m × 100 ms = 50 ms of CPU time
21 ms consumed < 50 ms budget → NO throttling. Pod runs normally.
There's still 29 ms of budget left for the remaining 70 ms of the window.
The mental picture
100 ms wall clock window
├───── 30 ms ─────┤├────────── 70 ms ──────────┤
│                 ││                            │
│  700m spike     ││  Idle / low usage          │
│  = 21 ms CPU    ││  ≤ 29 ms CPU still allowed │
│                 ││                            │
└─────────────────┘└────────────────────────────┘
Consumed          Budget remaining
21 ms of 50 ms    29 ms of 50 ms
The pod could actually keep bursting a bit more before hitting the wall.
When it WOULD throttle — the danger threshold
Same limit (500m = 50ms budget), same 30ms spike, but higher instantaneous rate:
Burst rate
CPU consumed in 30 ms
Result
700m
21 ms
✅ Fine
1000m (1 core)
30 ms
✅ Fine (barely)
1500m
45 ms
✅ Fine (nearly at limit)
1700m
51 ms
❌ Throttled — budget exhausted around 29.4 ms mark
2000m
60 ms
❌ Throttled at 25 ms; frozen for last 75 ms
4000m (4 threads full)
120 ms
❌ Throttled at 12.5 ms; frozen for last 87.5 ms
The threshold for a 30ms spike: anything above ~1666m effective rate would blow the 50ms budget.
Rule of thumb — will I be throttled?
CPU time consumed in window = spike_rate × spike_duration
Throttled if: CPU time > (limit × period)
Or rearranged:
Max burst rate = (limit × period) / burst_duration
For your 500m limit, 100ms period, and a 30ms burst:
Max burst rate = 50 ms / 30 ms = 1.67 cores = 1667m
Anything above 1667m for 30ms would throttle. Your 700m is well below → safe.
The subtle takeaway
Short bursts of high CPU are OK even with a low limit — as long as rate × duration ≤ budget.
This is why a 500m limit pod can occasionally burst to 2 or 3 cores for a millisecond or two without throttling. It's the sustained or big multi-thread bursts that kill you.
But here's the trap most people miss
Your example is single-threaded reasoning ("700m for 30 ms"). Real apps are multi-threaded:
If instead the pod had 7 threads each running full-tilt for 30 ms (which is what a JVM GC pause looks like):
CPU time = 7 threads × 30 ms = 210 ms
→ Budget of 50 ms blown at t ≈ 7 ms → throttled for remaining 93 ms → nasty latency spike.
That's why JVM apps with limit = 500m and default GC thread count (often 4–8 threads) hit throttling constantly, even at low avg CPU usage.
TL;DR
•
✅ Your answer is correct: 21 ms < 50 ms budget → no throttle
•
Rule: throttled if (rate × duration) > (limit × period)
•
Short single-threaded bursts are usually fine
•
Multi-threaded bursts (GC, thread pools) are what actually cause throttling in practice
•
Always check container_cpu_cfs_throttled_periods_total to confirm — don't rely on avg CPU

---

### Q8 — Memory sizing for JVM
You're deploying a Java service in a Kubernetes pod with a **4 GB memory limit**. What is a safe maximum heap size (`-Xmx`)? Why not use 4 GB?

3 GB is a safe maximum heap size. 75% of the total memory is a common guideline to leave room for JVM overhead, native memory, and other processes.

---

### Q9 — Peak vs average
A service averages **500 RPS** with a peak-to-average ratio of **4×**. Each pod handles 100 RPS at target latency. You want to run at 60% utilization and survive an AZ failure (3 AZs). How many pods should you deploy?

---

### Q10 — Availability arithmetic (serial)
A request path calls **5 services in series**, each with **99.9%** availability. What is the end-to-end availability?

---

### Q11 — Availability arithmetic (parallel replicas)
You have **3 replicas** of a service, each with **99%** availability. Any one being up is enough. What is the effective availability?

---

### Q12 — Error budget
Your SLO is **99.9%** over a 30-day rolling window. How many minutes of downtime (or equivalent failed requests) do you have as your error budget per month?

---

### Q13 — Percentile window
Your service handles **20 RPS**. Someone sets an alert on **p99.9 over a 1-minute rolling window**. Why is this alert nearly meaningless? What should be done instead?

---

### Q14 — CPU-bound vs I/O-bound (sizing decision)
A payment service calls Stripe (average latency 600 ms). It receives **2,000 RPS**. Using Little's Law, how many concurrent connections must it hold? If you use async I/O and each pod can safely hold 200 concurrent connections, how many pods do you need (at 60% utilization)?

---

### Q15 — CPU vs I/O identification
You observe: pod CPU is at **15%**, memory is normal, but p99 latency is **1.8 seconds**. Downstream database CPU is at **95%**. What is the bottleneck, and does adding more app pods help?

---

### Q16 — Sharding hot spot
You shard a bookings table by `createdAt` timestamp. What is the most likely production problem, and what is a better shard key strategy?

---

### Q17 — Cache stampede math
A popular product page is cached in Redis with a 5-minute TTL. During peak, this page is requested **1,000 times per second**. When the cache key expires, roughly how many requests hit the database in the first second if you have no protection? What are two mitigations?

---

### Q18 — Retry storm dynamics
A downstream service starts responding slowly (p99 jumps from 200 ms to 3 seconds). Your service retries failed requests up to 3 times without backoff. What is the effective load multiplier on the downstream, and why does this make recovery harder?

---

### Q19 — Load test methodology
Your team runs a load test with **100 virtual users**, each sending a request and waiting for the response before sending the next. The server slows down under load. What critical measurement error does this setup introduce, and what is the correct alternative?

---

### Q20 — End-to-end sizing scenario
A new service is expected to handle **10,000 RPS** at peak with p99 < 200 ms. A single-pod benchmark shows **250 RPS per pod** at target latency, using 1.5 vCPU per pod. You have 3 AZs and want 65% target utilization plus one AZ worth of headroom. Calculate:
1. Pods needed for pure load
2. Pods after utilization headroom
3. Total pods after adding one AZ of headroom
4. Total vCPU across the fleet

---

---

## Answers

### A1 — Little's Law
```
L = λ × W = 4,000 × 0.25 = 1,000 concurrent requests
```
You need **at least 1,000 worker threads** across the fleet. In practice, add headroom (e.g., 1,300–1,500) to absorb bursts and slow requests without queueing.

---

### A2 — Reverse Little's Law
```
λ = L / W = 200 / 0.1 = 2,000 RPS
```
Beyond 2,000 RPS, requests queue and latency climbs. This is your ceiling before Kingman's utilization curve becomes painful.

---

### A3 — Percentile intuition
p99 = 1,500 ms means **1% of requests** exceed that. At 2,000 RPS:
```
2,000 × 0.01 = 20 users per second
```
**Twenty users every second get a bad experience** — that's over 1.2 million users per hour if traffic sustains. This is why the average of 80 ms is misleading.

---

### A4 — Tail amplification
For a page to complete fast, **all** parallel calls must be in the fast 99%:
```
10 calls: 0.99¹⁰ ≈ 90.4%  →  ~9.6% of pages slow
50 calls: 0.99⁵⁰ ≈ 60.5%  →  ~39.5% of pages slow
```
At 50 backend calls with p99 = 300 ms each, **nearly 40% of page loads are slow**. This forces platforms to engineer to p99.9 or better on each service.

---

### A5 — Utilization trap
Kingman's `ρ / (1-ρ)` factor:
```
Server A (ρ=0.5): 0.5 / 0.5 = 1
Server B (ρ=0.9): 0.9 / 0.1 = 9
```
Server B's queueing delay is roughly **9× higher** per unit of service time. This is why targeting 60–70% utilization is standard — beyond that, latency explodes nonlinearly.

---

### A6 — vCPU vs physical core
Intel with Hyper-Threading: `physical cores = vCPUs / 2 = 32 / 2 = 16 physical cores`.

CPU-bound throughput:
```
16 cores × 1,000 rps × 1.25 (SMT boost) ≈ 20,000 rps
```
**Not 32,000 rps.** SMT gives ~25% extra throughput, not 100%. This is a common overestimation.

---

### A7 — CFS throttling
The container's quota is `500m × 100 ms = 50 ms` of CPU per 100 ms period. It used 30 ms in 30 ms (using 1,000m briefly to consume 30 CPU-ms? Let's be precise: 700m for 30ms = 21 CPU-ms consumed). If it stays within the 50 ms quota → fine.

**But if it consumes the full 50 ms of CPU in the first 30 ms of the period** (i.e., bursts to use 1.67 vCPU average), it is **throttled for the remaining 70 ms** — even if the CPU is otherwise idle. Symptom: mysterious latency spikes with reported CPU usage looking normal. Watch `container_cpu_cfs_throttled_seconds_total`.

---

### A8 — JVM heap sizing
Safe `-Xmx` ≈ **60% of container limit** = **~2,500 MB** (2.5 GB) for a 4 GB pod.

The rest of the 4 GB is needed for:
- Metaspace (~256 MB)
- Code cache (~200 MB)
- Direct byte buffers (Netty, NIO)
- Thread stacks (1 MB × threads)
- GC overhead
- JVM internal structures
- Container runtime overhead

Setting `-Xmx3800m` almost guarantees `OOMKilled` under load.

---

### A9 — Pods with peak, headroom, and AZ
```
Peak RPS = 500 × 4 = 2,000 RPS
Pods at 100 RPS/pod, 60% util = 2,000 / 100 / 0.6 = 33.3 → 34 pods
Add 1 AZ of headroom: 34 × 1.5 = 51 pods
(so losing 1 of 3 AZs still leaves 34 pods)
```
Deploy **~51 pods**, spread 17 per AZ.

---

### A10 — Serial availability
```
0.999⁵ = 0.99501 ≈ 99.5%
```
Chaining 5 "three-nines" services gives you only **99.5%** end-to-end. Each additional serial hop costs availability. This is why teams reduce serial dependencies on critical paths.

---

### A11 — Parallel availability
Probability all fail: `(1 − 0.99)³ = 0.01³ = 0.000001`
Effective availability: `1 − 0.000001 = 99.9999%`

**Six nines** from three "two-nines" replicas. Replication is dramatically more effective than trying to make one instance perfectly reliable.

---

### A12 — Error budget
```
Total minutes in 30 days = 30 × 24 × 60 = 43,200 min
Error budget = 0.1% × 43,200 = 43.2 min
```
You have about **43 minutes** of downtime per month before your SLO is breached. Burn-rate alerting tracks how fast you're consuming this budget.

---

### A13 — Percentile window
At 20 RPS, a 1-minute window contains only **1,200 samples**. p99.9 requires the 1-in-1000 threshold — you have barely 1 sample above it. The value swings wildly from window to window and produces false pages.

**Fixes:**
- Widen the window to at least 15 minutes (~18,000 samples)
- Drop to p99 (needs only ~1,000 samples)
- Use multi-window burn-rate alerting

---

### A14 — Payment sizing
```
Concurrency = 2,000 × 0.6 = 1,200 in-flight
Pods = 1,200 / 200 / 0.6 ≈ 10 pods
```
**Only ~10 pods**, and each needs low CPU (mostly waiting on Stripe). This is why I/O-bound services get small vCPU per pod but many concurrent connections.

---

### A15 — CPU vs I/O identification
The bottleneck is the **downstream database at 95% CPU**. Your app pods are I/O-bound waiting on DB responses (that's why app CPU is low but latency is high).

**Adding more app pods will make it worse** — they'll all send more queries to the already-saturated DB, likely tipping it into full failure. Fix the DB: cache reads, add replicas, optimize queries, or scale the DB tier.

---

### A16 — Sharding hot spot
`createdAt` timestamp creates a **write hotspot**: all new bookings go to the newest shard. That single shard becomes the bottleneck; older shards sit idle. This is a classic "sequential key" antipattern.

**Better strategies:**
- Hash of `bookingId` for even distribution
- Composite key (e.g., `hash(userId) + createdAt`) for tenancy locality
- Consistent hashing to minimize movement when resharding

---

### A17 — Cache stampede
Cache expires. In the first second, **all 1,000 requests miss** and hit the database simultaneously. If your DB previously served 0 QPS for this key (cache absorbed everything), it now suddenly gets **1,000 QPS on one query** — often enough to knock it over.

**Mitigations:**
- **Singleflight / request coalescing** — first request goes to DB; others wait for its result
- **Probabilistic early expiration** — each request has small chance of refreshing before TTL, spreading load
- **Stale-while-revalidate** — return stale value, refresh in background
- **Background refresh** — never let popular keys expire cold

---

### A18 — Retry storm
Each request now becomes up to **4 attempts** (original + 3 retries) → **4× load** on a downstream that's already struggling.

Recovery is harder because:
- The retry backlog keeps the downstream saturated even after the original issue resolves
- Retries synchronize (no jitter) → traffic arrives in waves
- This is a **positive feedback loop** → can cause **metastable failure** (system stays broken even after trigger removed)

**Fixes:** exponential backoff with jitter, retry budgets (cap total retries), circuit breaker, load shedding.

---

### A19 — Load test methodology
This is **closed-loop testing** — it suffers from **coordinated omission**. When the server slows down, the generator also slows down (because it waits before sending the next request). Slow requests are underrepresented in the sample. Reported p99 looks better than reality.

**Correct alternative: open-loop testing** — requests generated at a constant target rate regardless of previous responses. When server slows, requests pile up, correctly attributing latency to the tail. Tools: `wrk2`, `k6` with `constant-arrival-rate` executor, `Gatling` with throttle strategies.

---

### A20 — End-to-end sizing
```
1. Pure load pods:      10,000 / 250 = 40 pods
2. With 65% utilization: 40 / 0.65 ≈ 62 pods
3. Plus 1 AZ headroom:   62 × 1.5 = 93 pods
   (spread 31 per AZ; losing one leaves 62)
4. Total vCPU:           93 × 1.5 = ~140 vCPU
```
Deploy **~93 pods, ~140 vCPU** across 3 AZs. Note this is a starting hypothesis — validate with load testing and adjust.

---

## Scoring (informal)

- **18–20 correct:** You genuinely understand capacity planning. Trust yourself in production discussions.
- **13–17 correct:** Solid grasp; revisit weak areas (queueing math, availability arithmetic often trip people).
- **8–12 correct:** Good foundations; work through the source doc's worked examples.
- **< 8 correct:** Re-read the concepts document; the math will click on the second pass.

---

#Q — Availability arithmetic (serial dependencies)
Your checkout flow depends on 5 backend services, each independently deployed with an availability of 99.9% (three nines). All 5 must be up for checkout to work — they're in series (any one down = checkout down).
Question: What is the effective availability of the checkout flow?
Bonus 1: How many minutes of downtime per month does that translate to?
Bonus 2: If the product team demands 99.95% end-to-end availability for checkout, what per-service availability do you need each of the 5 services to achieve?
Ans:
✅ All three essentially correct! Let me tighten the numbers.
Main Question
Serial availability multiplies:
A_total = 0.999 × 0.999 × 0.999 × 0.999 × 0.999
= 0.999⁵
= 0.99501
≈ 99.50%
✅ 99.5% — correct.
Quick shortcut: for small failure probabilities, 0.999⁵ ≈ 1 − (5 × 0.001) = 0.995. Works when failures are small (< 1%).
Bonus 1 — Downtime per month
Downtime = (1 − 0.995) × minutes_per_month
= 0.005 × 43,200      (30-day month = 30 × 24 × 60)
= 216 minutes
≈ 3.6 hours/month
✅ 216 minutes — correct.
The "nines" cheat sheet (memorize this)
Availability
Downtime/year
Downtime/month
Downtime/week
99% (two 9s)
3.65 days
7.2 hrs
1.7 hrs
99.9% (three 9s)
8.77 hrs
43.2 min
10.1 min
99.95%
4.38 hrs
21.6 min
5 min
99.99% (four 9s)
52.6 min
4.32 min
1 min
99.999% (five 9s)
5.26 min
26 sec
6 sec
Each extra "9" = 10× less downtime.
Bonus 2 — Required per-service availability
You need the product of 5 services ≥ 99.95%:
A_service⁵ ≥ 0.9995
A_service   ≥ 0.9995^(1/5)
A_service   ≥ 0.99990
✅ 99.99% — correct (four nines each).
The scary implication
To go from 99.9% → 99.95% end-to-end (a modest bump), every dependency must go from three 9s → four 9s — which is a 10× reduction in allowable downtime per service (43 min/month → 4.3 min/month).
That's typically:
•
10× more engineering effort (redundancy, testing, incident response)
•
Multi-AZ or multi-region deployment
•
Faster failure detection + auto-remediation
•
Chaos engineering discipline
•
Zero-downtime deploys mandatory
Reaching 99.99% is roughly 3–5× more expensive than 99.9%. Each extra 9 gets exponentially harder.
The general availability formulas
Serial (all must work) — dependencies chain
A_total = A₁ × A₂ × A₃ × ... × Aₙ
Adding dependencies hurts availability. More links in the chain = weaker overall.
Parallel (redundant, any one works) — replicas
A_total = 1 − (1 − A)ⁿ
Adding replicas helps availability dramatically:
Replicas @ 99% each
Combined
1
99%
2
99.99%
3
99.9999%
Two 99% replicas ≈ one 99.99% service. This is why redundancy is cheaper than reliability.
The engineering insight
Two ways to hit 99.99% checkout:
Option A: Make each of 5 services 99.99% individually.
•
Cost: 5 × (huge engineering effort per service)
•
Fragile: any one team slipping breaks the SLO
Option B: Make each service redundant (2 parallel replicas at 99.9% each = 99.9999% per "logical" service).
•
Cost: 2× infra per service, but same engineering discipline
•
Robust: single-instance failures are invisible
Option C (best): Reduce serial dependencies.
•
Cache aggressively → convert live dependency into async refresh
•
Circuit breaker + fallback → let checkout succeed with degraded features
•
Async processing → move non-critical steps out of the critical path
•
Result: chain shrinks from 5 → 3 services, availability improves without touching per-service SLO
Gotcha — the independence assumption
A₁ × A₂ × A₃ assumes failures are independent. In reality, correlated failures are common:
•
Shared DB → both services fail together
•
Same AZ → AZ outage takes both down
•
Same deploy pipeline → bad release breaks all at once
•
Same dependency (e.g., DNS, auth) → cascading failure
So real-world availability is often worse than the math predicts. That's why chaos engineering + failure isolation (bulkheads, separate deploy pipelines, multi-AZ) matter so much.
TL;DR
•
Serial: multiply → 99.5% for 5 × 99.9%
•
Downtime: 216 min/month at 99.5%
•
To hit 99.95% end-to-end → each service needs 99.99% (10× harder)
•
Each "9" is exponentially more expensive
•
Reduce dependencies > improve each service > add redundancy



Notes:

1000m = 1 vCPU (m = millicores, 1000m = 1 core)
what exactly millicores means does that mean 1000ms of execution of cpu?
fintech-cards-amex.config.yaml:60-61
Great question — and yes, your intuition is basically right, but let me make it precise.
What "millicore" actually means
A millicore is a unit of CPU TIME, not a fraction of a physical thing.
1 core  = 1 vCPU worth of execution time per unit of wall-clock time
1000m   = 1 core = 100% of one vCPU for the full time window
500m    = half a core = 50% of one vCPU for the full time window
(or 100% of a vCPU for half the time)
100m    = 10% of one vCPU = 100ms of CPU time per 1 second wall clock
The unit is CPU-seconds per wall-clock-second.
Your intuition — let's ground it
You asked: "1000m = 1000ms of CPU execution?"
Yes — but per what? That's the missing piece.
The right framing:
1000m = 1000ms of CPU time per 1000ms (1 second) of wall clock
= 1 CPU-second per wall-clock second
= one CPU fully busy the whole time
So 1000m doesn't mean "1000ms once" — it means "1000ms of CPU time every second, continuously."
Concrete examples over a 1-second window
Request
CPU time received per 1s wall clock
Meaning
1000m
1000 ms
1 full vCPU busy for 1 sec
500m
500 ms
Half a vCPU (or 1 full vCPU for 0.5 sec)
250m
250 ms
Quarter vCPU
100m
100 ms
10% of one vCPU
2000m
2000 ms
2 vCPUs busy (parallel)
4000m
4000 ms
4 vCPUs busy (parallel)
Note: 2000m doesn't mean "2 seconds of CPU on one core in 1 second" — that's impossible on one core. It means 2 cores in parallel, each fully busy (or 4 cores at 50% each, etc.).
How the kernel actually enforces it — CFS quotas
Kubernetes translates millicores into Linux CFS (Completely Fair Scheduler) quotas:
cfs_period_us = 100000    (100 ms — the default window)
cfs_quota_us  = <computed from request/limit>
For a limit of 1500m:
cfs_quota_us = 1500m × 100ms = 150000 μs (150 ms of CPU time per 100 ms wall clock)
That means "in every rolling 100ms window, you may use up to 150ms of total CPU time (across all threads)."
Example — how throttling triggers
Pod with limit: 1500m (= 150ms CPU per 100ms window):
Scenario A — steady state:
•
App uses ~120ms of CPU across all threads in 100ms wall clock (1.2 vCPU)
•
Under 150ms budget → no throttling
Scenario B — burst:
•
Java GC fires up 8 threads full-blast
•
In just 20ms of wall clock, threads consume 8 × 20 = 160ms of CPU time
•
Budget of 150ms is already exceeded
•
Kernel freezes all pod threads for the remaining 80ms of the window
•
80ms latency spike — even though "avg CPU" looks fine on your dashboard
The parallel dimension — very important
Millicores are summed across all threads/cores the pod uses simultaneously.
2 threads running full-blast for 500ms each in a 1-second window
= 2 × 500ms = 1000ms of CPU time
= consumes 1000m of quota
So a pod requesting 500m cannot really run 4 threads full-tilt in parallel — they'd cumulatively burn through 4× the quota and get throttled hard.
Rule of thumb: request should roughly equal your average parallelism × utilization per thread.
If your Java app spawns 20 threads but on average only 2 are actively computing → request ≈ 2000m.
The mental model that clicks
Think of CPU as a time budget refilled every 100ms:
┌─ 100ms wall-clock window ─┐
│                            │
│   Budget: quota μs         │  (e.g. 150,000 for 1500m)
│                            │
│   Threads eat from budget  │
│   proportionally to how    │
│   much CPU they consume    │
│                            │
│   Budget empty → freeze    │
│   until next window        │
└────────────────────────────┘
•
request = your guaranteed share of that budget when contention exists
•
limit = the absolute ceiling on how much of that budget you can eat
Why the "m" and not just decimals?
Kubernetes lets you write either:
cpu: 1.5      # 1.5 cores
cpu: 1500m    # same thing — 1500 millicores
cpu: 0.5      # 500m
cpu: 500m     # same
Millicore notation is preferred because:
•
Integer math (no floating point rounding surprises)
•
Precise granularity down to 1 millicore (0.1% of a core)
•
Consistent format in YAML / kubectl output
Bonus — how granular can it get?
•
Minimum practical request: 10m (1% of a core) — smaller than this and scheduler decisions get weird
•
Common values you'll see: 100m, 250m, 500m, 1000m, 2000m, 4000m
•
Never set request below the actual idle CPU usage — pod will get throttled just sitting there
TL;DR
•
1000m = 1000ms of CPU time per 1 second of wall clock = 1 full vCPU continuously
•
It's a rate (CPU-time-per-wall-time), not a one-time amount
•
Millicores stack across threads: 2 threads at 100% for 500ms each = 1000m consumed
•
The kernel enforces it via CFS quotas in 100ms windows
•
Burst all your quota early in a window → frozen for the rest of the window (throttling)
Your 1000m request means "give me 1 full vCPU's worth of time every second, forever" — that's your steady-state entitlement.
Want to continue with the quiz, or dig deeper into CFS throttling / memory limits?
Claude Opus 4.7 • 33.0 credits
So 1000m doesn't mean "1000ms once" — it means "1000ms of CPU time every second, continuously."
It's a rate (CPU-time-per-wall-time), not a one-time amount. can you give analogy for this i am still not getting how much cpu or compute we will be getting ?
fintech-cards-amex.config.yaml:60-61
Great — the "rate vs amount" thing is genuinely confusing. Let me use analogies until it clicks.
🚿 Analogy 1: Water tap (best analogy for this)
Think of CPU as water flow from a tap.
•
CPU capacity = water flow rate (liters per second)
•
CPU work done = total water collected (liters)
Your pod's request: 1000m is like being told:
"You get a tap that flows at 1 liter per second, continuously."
•
In 1 second, you collect 1 liter of water.
•
In 60 seconds, you collect 60 liters.
•
In 1 hour, you collect 3,600 liters.
The flow rate is fixed. The total amount depends on how long you keep the tap open.
Similarly:
•
1000m = 1 vCPU of flow, always available
•
In 1 sec of work: you get 1 CPU-second done
•
In 10 sec: 10 CPU-seconds done
•
The rate is 1 vCPU. The total depends on time.
Different requests = different tap sizes
Request
Tap flow rate
250m
Trickle — 0.25 L/sec
500m
Small tap — 0.5 L/sec
1000m
Normal tap — 1 L/sec
2000m
Two taps running in parallel — 2 L/sec total
4000m
Fire hose — 4 L/sec (4 cores in parallel)
What "limit" means in the analogy
limit: 1500m = "you can crank the tap up to 1.5 L/sec if there's spare water pressure, but never more."
🍕 Analogy 2: Pizza slices per minute
Imagine a pizza oven. You (the pod) get told:
"You may eat pizza at a rate of 1 slice per minute, continuously."
•
1000m = 1 slice/minute steady rate
•
500m = half a slice per minute (2 minutes per slice)
•
2000m = 2 slices per minute (you'd need 2 mouths — 2 cores!)
Key point: you're not being handed 1 slice total. You're being handed an ongoing allowance. In 10 minutes you get 10 slices. In an hour, 60. As long as the pizzeria is open, you keep getting more.
How much pizza you "get" depends on how long you sit there. Same with CPU.
🅿️ Analogy 3: Parking meter time (rate + limit)
You rent a parking spot with a meter:
•
request: 1000m = you're guaranteed the spot at $1/minute
•
limit: 1500m = you may burst to $1.50/minute worth of parking if a fancier spot is free
•
If you try to park somewhere fancier than $1.50/minute → towed (throttled)
Whether you sit there for 1 minute (rate applied for 1 min) or 1 hour (rate applied for 60 min), the rate stays the same. Total charge scales with time.
🏭 Analogy 4: Worker at a factory (most literal)
You hire a worker on a contract:
"You get 1 dedicated worker who works 1 hour of labor per 1 hour of wall clock, 8 hours a day, 365 days a year."
•
1000m = 1 worker's full attention, non-stop
•
500m = 1 worker but only working half-time (30 min of every hour)
•
2000m = 2 workers, each full-time (working in parallel)
•
100m = 1 worker but only 6 minutes of every hour
Now:
•
In 1 hour of wall clock, 1000m gives you 1 hour of labor
•
In 1 day, 1000m gives you 24 hours of labor
•
In 1 week, 1000m gives you 168 hours of labor
Same rate. Different totals depending on wall-clock time elapsed.
🔑 The insight that unlocks it
Ask: "How much CPU do I get?" is the wrong question.
The right question is: "At what rate am I allowed to consume CPU, and for how long am I running?"
CPU work done  =  rate (millicores)  ×  time (seconds)
Just like:
Water collected  =  flow rate (L/s)  ×  time (seconds)
Distance driven  =  speed (km/h)     ×  time (hours)
Money earned     =  wage ($/hour)    ×  time (hours)
CPU allocation is a rate, exactly like speed, salary, or water flow. It only becomes a "total amount" when you multiply by time.
🎯 Bringing it back to your config
request: 1000m
limit:   1500m
Means:
"I need 1 vCPU of processing power continuously while I'm running. If there's spare capacity on the node, I'm allowed to spike up to 1.5 vCPUs, but never above that."
How much "compute" you actually get depends on how long the pod runs:
•
Pod running for 1 hour at full request → 1 CPU-hour of work done
•
Pod running for 24 hours → 24 CPU-hours of work done
•
Pod running for a month → 720 CPU-hours
The rate is fixed. The cumulative work scales with uptime.
🚦 Common source of confusion
People confuse this because in normal life we usually say:
•
"I ate 3 slices of pizza" (a total amount)
•
Not "I ate pizza at a rate of 1 slice/min for 3 minutes"
But CPU allocation is more like:
•
"The tap is open at 1 L/sec" — you don't specify total water, because it depends on when you close the tap.
Similarly, when a pod dies, its "CPU consumption" for its lifetime is: rate × uptime. But the allocation is always expressed as a rate, because Kubernetes doesn't know in advance how long the pod will live.
🧠 Even simpler mental model
Imagine 1000m = "you own 1 vCPU."
•
If you're doing nothing → you own it but it sits idle (nobody else uses it either — it's reserved for you via request)
•
If you're busy → it runs full speed for you
•
Every second of wall time, it delivers 1 CPU-second of work if you need it
You didn't buy "X seconds of CPU." You rented a whole vCPU for as long as the pod runs.
TL;DR
•
1000m is like renting a tap that flows at 1 L/s — the rate is fixed, the total volume depends on how long the tap is on
•
CPU allocation is a speed/rate, not a quantity
•
Total CPU work = rate × time
•
Your request: 1000m = "1 full vCPU dedicated to me, continuously, for as long as I'm running"
Does that click now? Want me to draw it visually or move on?
Claude Opus 4.7 • 35.0 credits
Q7 — CFS throttling
Your Kubernetes pod has cpu: request=500m, limit=500m. During a spike, the container tries to use 700m worth of CPU for 30 ms out of a 100 ms scheduling period. What happens?
•
out of memory hard stop
infra-capacity-planning-quiz.md:625-627
❌ Not quite — this is about CPU throttling, not memory. Memory limits are enforced very differently (OOM-kill). CPU limits just pause the process.
What actually happens
The pod gets CPU-throttled, not killed. Let me walk through it precisely.
The budget
With limit: 500m and a 100ms CFS period:
CPU budget = 500m × 100ms = 50 ms of CPU time per 100ms window
So in each 100ms window, the pod may consume up to 50 ms of total CPU time (summed across all threads).
Your scenario
The pod tries to use "700m worth of CPU for 30 ms":
That means multiple threads together consumed:
CPU time used = 0.7 cores × 30 ms = 21 ms of CPU time
Wait — 21ms is under the 50ms budget! So actually... no throttling in this specific case. ✅ Pod runs freely.
Let me reframe the numbers to show what throttling actually looks like:
Scenario: 700m for 30 ms of wall clock, but on multiple threads
If "700m for 30 ms" means 7 threads each running full-tilt for 30 ms of wall clock:
CPU time used = 7 threads × 30 ms = 210 ms of CPU time
Now vs. 50 ms budget → budget blown 4× over in the first 30 ms.
What the kernel does — step by step
t = 0 ms      New 100ms CFS period starts. Budget: 50 ms of CPU time.
t = 0–7 ms    All 7 threads run full-tilt.
CPU consumed = 7 × 7 = 49 ms → nearly exhausted.
t = 7 ms      Budget hits 50 ms. Kernel THROTTLES the pod.
→ ALL threads in the pod are frozen. cgroup marked "throttled".
t = 7–100 ms  Pod is completely idle for 93 ms.
(Even though the node has spare CPU!)
t = 100 ms    New CFS period begins. Budget refills to 50 ms.
Threads resume execution.
Total effect: the workload that would take 30 ms of wall clock if unthrottled now stretches into ~400+ ms of wall clock (because the pod can only progress in 50ms/period bursts).
Key facts about CPU throttling
1. It's a PAUSE, not a slow-down
   Threads don't run slower — they stop completely, frozen mid-execution, until the next window. This causes:
   •
   Latency spikes (requests in flight hang)
   •
   Missed heartbeats (health checks time out)
   •
   GC pauses lengthen (GC threads throttled too)
   •
   Timers fire late
2. It's NOT an OOM kill
   Nothing crashes. No pod restart. The container just... sleeps involuntarily. This makes it insidious — you don't see errors, just mysterious tail latency.
3. It happens even when the node has spare CPU
   This is the counter-intuitive part. Even if the node has 90% idle CPU, your pod is throttled because its own limit is enforced independently.
4. Multi-threaded apps get hit hardest
   An app with 20 threads can burn through a 50ms budget in 2.5ms of wall clock. That leaves 97.5ms of throttled wall clock. This is why:
   •
   JVM apps (which spawn many GC + JIT + business threads) suffer worst
   •
   Node.js (single-threaded event loop) is less affected
   •
   Go apps with GOMAXPROCS matched to CPU limit are optimal
   How to detect throttling
   Prometheus metrics on the kubelet/cAdvisor:
   container_cpu_cfs_throttled_periods_total   # count of 100ms windows where throttling occurred
   container_cpu_cfs_throttled_seconds_total   # cumulative wall-clock time spent throttled
   container_cpu_cfs_periods_total             # total 100ms windows

# Alert if:
throttled_periods / total_periods > 0.05    # >5% of windows throttled
Or check inside the container:
cat /sys/fs/cgroup/cpu.stat
# nr_periods 4530
# nr_throttled 892           ← ~20% throttled — bad
# throttled_time 12800000000  ← 12.8 seconds of wall clock frozen
How to fix
1.
Raise the limit — 500m → 1000m or higher. Cheapest fix.
2.
Remove the limit entirely (controversial but common in latency-critical Java/Go services). Keep request for scheduling but no hard cap.
3.
Reduce parallelism — tune JVM/GC thread counts, Go's GOMAXPROCS, Node.js worker pool to match the limit.
4.
Guaranteed QoS — set request == limit == 1000m for predictable scheduling (though it doesn't help throttling — same limit still applies).
5.
CPU pinning (advanced) — use static CPU manager to pin pods to specific cores, avoiding CFS entirely.
The classic "500m gotcha"
Your example config (request=500m, limit=500m) is a very common misconfiguration:
•
Ops team thinks: "500m is fine, our service averages 300m CPU usage"
•
Reality: JVM GC spawns 4 parallel threads for 20ms → 80ms of CPU in 20ms wall clock → 30ms over budget → 60ms throttling stall on every GC
•
User-visible symptom: p99 latency spikes to 100ms+ during GC, even though CPU dashboard shows 60% avg
Fix: raise limit to 2000m or remove it. Yes, the pod won't actually average 2000m — but the headroom for bursts prevents throttling on transient spikes.
Corrected question interpretation
If the question really means "700m consumed over 30ms" (i.e., 700m × 30ms = 21ms of CPU time), then:
Answer: Nothing happens. Under the 50ms budget → no throttling. Pod runs normally.
But if it means "spikes to 700m effective utilization" (i.e., 7 threads running full-tilt for 30ms = 210ms CPU time), then:
Answer: Budget of 50ms exhausted after ~7ms → pod throttled (frozen) for the remaining 93ms of the window. All threads paused. No crash, no OOM — just an invisible latency spike.
TL;DR
•
CPU limits = pause, not kill. OOM kills are for memory.
•
Pod gets CFS-throttled (all threads frozen) once it exceeds its 50ms budget in a 100ms window
•
Even if the node has spare CPU, the limit is enforced independently
•
Multi-threaded bursts (GC, thread pools) blow through the budget fastest
•
Symptom: mysterious p99 latency spikes, no error logs
•
Detect via container_cpu_cfs_throttled_periods_total
•
Fix: raise or remove the limit; tune thread count
Want the next question?
Claude Opus 4.7 • 36.9 credits
CPU budget = 500m × 100ms(what does this ms means? is it microseconds) = 50 ms(does this mean milliseconds?) of CPU time per 100ms(does this mean milliseconds?) window
Good catch — units matter. Let me be precise.
All the ms in that formula = milliseconds (1/1000 of a second)
None of them are microseconds. Consistent throughout:
CPU budget = 500m × 100 ms      = 50 ms   of CPU time  per  100 ms  window
↑       ↑              ↑                        ↑
millicores  milliseconds   milliseconds             milliseconds
(unitless   (wall clock)   (CPU time)               (wall clock)
fraction
of 1 core)
Two different "ms" playing different roles
Symbol
Unit
What it measures
100 ms (period)
milliseconds of wall clock
Length of the CFS scheduling window
50 ms (budget)
milliseconds of CPU time
How much CPU work you're allowed inside that window
They're the same physical unit (milliseconds) but measure different things — one is real-world time passing, the other is how much CPU-labor you got.
The math step by step
limit  = 500m  = 0.5  (fraction of one vCPU — pure dimensionless number)
period = 100 ms of wall clock

budget = limit × period
= 0.5 × 100 ms
= 50 ms of CPU time
So: "In every 100 milliseconds of real time that passes, you may consume up to 50 milliseconds of CPU work."
Where microseconds actually appear
Under the hood, Linux CFS uses microseconds (μs) for precision, not milliseconds. If you cat the cgroup files, you see:
$ cat /sys/fs/cgroup/cpu.max
50000 100000
#  ↑      ↑
#  quota  period
#  (μs)   (μs)
•
100000 μs = 100,000 microseconds = 100 milliseconds = the CFS period
•
50000 μs  =  50,000 microseconds =  50 milliseconds = the CPU-time budget
I was just converting to ms for readability. Same numbers, different units:
100,000 μs  =  100 ms  =  0.1 seconds       (default CFS period)
50,000 μs  =   50 ms  =  0.05 seconds      (budget for 500m limit)
Common CFS quotas — reference table (all in ms)
CPU limit
Period
Budget (CPU time per period)
100m
100 ms
10 ms
250m
100 ms
25 ms
500m
100 ms
50 ms
1000m (1 core)
100 ms
100 ms
1500m
100 ms
150 ms
2000m (2 cores)
100 ms
200 ms
4000m (4 cores)
100 ms
400 ms
Notice 1000m → 100ms of CPU per 100ms of wall clock = one vCPU running full-blast, always. That's the "1 vCPU = 1000m" identity, mechanically.
For 2000m → 200ms of CPU per 100ms of wall clock — impossible on one core, so this requires 2 cores running in parallel (or 4 at 50%, etc.).
The unit sanity check
Whenever you see this kind of formula, ask:
•
"Is this wall-clock time (real time passing)?" → the 100 ms period
•
"Is this CPU-work-time (accumulated across threads)?" → the 50 ms budget
Both measured in ms, but they mean different things — like measuring both your speed and distance in "km" would be confusing until you add "/h" to speed.
TL;DR
•
All three ms in the formula = milliseconds (thousandths of a second). No microseconds.
•
100 ms = length of the scheduling window (wall clock)
•
50 ms = CPU-time budget (work you're allowed) within that window
•
Linux internally stores these as microseconds (μs) in cgroup files: 50000 μs = 50 ms
Clear now? Ready for the next question?
Claude Opus 4.7 • 36.0 credits
CPU limit
Period
Budget (CPU time per period)
100m
100 ms
10 ms
250m
100 ms
25 ms
500m
100 ms
50 ms
1000m (1 core)
100 ms
100 ms  so the period is always 100ms? for wall clock?
Good question — by default yes, but it's configurable.
The default: 100 ms
Linux CFS ships with:
cpu.cfs_period_us = 100000 μs  =  100 ms
Kubernetes uses this default and doesn't expose a per-pod setting for the period. So on 99% of Kubernetes clusters, every pod's period is 100 ms.
Why 100 ms was chosen
It's a tradeoff between two evils:
Shorter period (e.g., 10 ms)
•
✅ Smoother — throttling stalls are shorter (max 10ms freeze instead of 100ms)
•
✅ Better tail latency
•
❌ More scheduling overhead — kernel refills the budget 10× more often
•
❌ More CPU wasted on bookkeeping
Longer period (e.g., 1000 ms = 1 sec)
•
✅ Less scheduler overhead
•
✅ Allows longer bursts (a 500m pod could burst to full core for 500ms)
•
❌ When throttled, the pod freezes for up to 1 full second — terrible for latency
•
❌ Chunky, uneven CPU delivery
100 ms is Goldilocks: low enough overhead, short enough that a throttle-freeze is (usually) tolerable.
How to change it
System-wide (whole node)
# Read current value
cat /sys/fs/cgroup/cpu/cpu.cfs_period_us

# Change it (root-level, affects all cgroups on this node)
echo 50000 > /sys/fs/cgroup/cpu/cpu.cfs_period_us   # 50 ms
Per-cgroup (advanced)
Each cgroup can override the period, but Kubernetes doesn't let you set this per pod through normal YAML.
Kubernetes cluster-wide
Kubelet flag:
--cpu-cfs-quota-period=100ms   # default
You can change it, but this affects all pods on the node. Requires kubelet restart. Rarely done — this is a "escape hatch" for expert users.
When people actually change it
Shorten to 5–20 ms
For latency-critical services hit hard by throttling stalls:
•
HFT / trading platforms
•
Real-time bidding (ad-tech)
•
Low-latency APIs with strict p99 SLOs
Facebook, Netflix, and others have publicly discussed running with 5–10ms periods to smooth out CFS throttling behavior. But it costs a few % of extra CPU overhead.
Disable CFS quota entirely
Some clusters set:
--cpu-cfs-quota=false
This ignores CPU limits entirely — pods can use as much CPU as the node has. Requests still work for scheduling and weighted share. Common trade-off for latency-critical Java/Go clusters. Downside: noisy neighbors can monopolize CPU.
Lengthen to 500–1000 ms
Rare. Only for batch/analytics workloads where bursts are OK and you want to minimize scheduling overhead.
What actually varies in Kubernetes
For pods, the only knobs you have are:
Knob
Effect
request
Scheduling + weighted share
limit
Sets cfs_quota_us = limit × period
Period
❌ Not exposed per pod — cluster-wide only
That's it. The period is essentially a cluster-level constant from an app developer's perspective.
How to see the actual values on a running pod
kubectl exec -it <pod> -- sh

cat /sys/fs/cgroup/cpu.max
# Output example:
#  50000 100000
#  ↑     ↑
#  quota period (μs)

# Translation: 50ms budget every 100ms window = 500m limit
Older kernels vs newer
•
cgroup v1 (older): cpu.cfs_quota_us, cpu.cfs_period_us
•
cgroup v2 (newer, unified): cpu.max with format <quota> <period>
Same concept, different file layout. Behavior is identical.
Quick summary table
Environment
Default period
Configurable?
Vanilla Linux CFS
100 ms
Yes, per cgroup
Kubernetes (kubelet default)
100 ms
Cluster-wide only, via kubelet flag
AWS EKS
100 ms
Same as k8s default
GKE
100 ms
Same
AKS
100 ms
Same
Practically: assume 100 ms everywhere unless you explicitly know your cluster changed it.
TL;DR
•
Default period = 100 ms of wall clock, everywhere
•
It's a Linux CFS default, inherited by Kubernetes
•
Configurable at the cluster/kernel level, not per-pod
•
Shorter period (5–20ms) → smoother, less throttling stall, more overhead
•
Longer period (500ms+) → chunkier, longer freezes, less overhead
•
99% of clusters just leave it at 100 ms
So yes — for your mental model, treat 100 ms as a constant. All your limit → budget math uses that period.





