# HexPay: architecture plan

A mobile payments platform, built to learn and demonstrate the architecture that
real, high-volume payment platforms use: a BFF in front of independently-owned
core services, coordinated through events, with the resilience, consistency, and
observability patterns that moving money actually requires.

This is project #2 in a two-project portfolio. Project #1 (`stashbox`) taught
**hexagonal architecture inside one service**: pure domain, ports, adapters. This
project reuses that pattern inside *every* service, and adds the thing stashbox
never needed: **multiple services that must stay correct together** (saga,
outbox, idempotency, CQRS). If you have not read the stashbox architecture doc,
you don't need it to follow this one, everything here is explained from scratch.

Built with Claude Code end to end, as a demonstration of AI-assisted engineering
applied to a non-trivial distributed system, not just simple CRUD.

---

## 0. What HexPay actually does

A simple wallet-based payments product, the same shape as PayPay, LINE Pay,
Venmo, or Alipay, scaled down to a learnable size:

- A user has a **wallet** with a balance.
- **Top up** the wallet from a linked bank/card (a mocked external gateway; we
  are not integrating a real bank).
- **Send money** to another user (P2P transfer).
- **Pay a merchant** via a QR code.
- **View transaction history**, searchable.
- Behind the scenes: every payment is risk-scored, and a settled payment can be
  **refunded** correctly.

---

## 1. The big picture: who owns what

```
                     ┌────────────────────── BFF ──────────────────────┐
   Mobile / Web ────►│  Kotlin + Spring Boot, hexagonal internally.     │
   client            │  Talks to core services over REST and reads the │
                     │  search index for history. Owns NOTHING of its  │
                     │  own except caching and idempotency bookkeeping.│
                     └──┬──────────┬──────────┬──────────┬─────────────┘
                        │          │          │          │
                 ┌──────▼───┐┌─────▼─────┐┌───▼──────┐┌──▼──────────┐
                 │  Wallet  ││  Payment  ││  Fraud   ││ User /      │
                 │  Service ││  Service  ││  Service ││ Merchant    │
                 │          ││ (the saga ││ (risk    ││ Service     │
                 │ balances,││ orchestr- ││ scoring) ││             │
                 │ ledger   ││  ator)    ││          ││             │
                 └────┬─────┘└─────┬─────┘└────┬─────┘└──────┬──────┘
                      │            │            │             │
                   MySQL/       MySQL/        TiDB        DynamoDB
                   Aurora       Aurora       (HTAP)

                      ▲            │            ▲             ▲
                      └──── Kafka events flow between these ──┘

                 ┌───────────────────┐   ┌──────────────────────┐
                 │  Notification Svc │   │  Read-Model Service   │
                 │  (consumes events,│   │  (consumes events,    │
                 │   notifies user)  │   │   builds a searchable │
                 │                   │   │   history index)      │
                 └───────────────────┘   └──────────┬─────────────┘
                                                      │
                                                Elasticsearch
                                          (this is what the BFF's
                                           "GET /transactions" reads)
```

### Why the BFF cannot just read Wallet's database directly

This is the single most important rule in the whole system: **each service owns
its data, and nobody else touches that database, ever.** The BFF, or any other
service, only reaches a service through its **API or its published events**.

Why this matters: if the BFF (or Fraud Service) queried Wallet's MySQL tables
directly, Wallet could never change its schema, switch databases, or add a
column without breaking other services that silently depend on its internal
table shape. The API/event contract is the *only* thing other services are
allowed to depend on. This is called **database-per-service**, and it's what
makes each service independently deployable and replaceable.

Mobile analogy: this is exactly why one feature module in a modular Android app
never reads another feature module's Room database directly, it goes through
that module's repository/public API. Same discipline, backend-scale.

---

## 2. Inside one service: hexagonal, reused

Every service below (Wallet, Payment, Fraud, User) is internally structured
exactly like `stashbox`'s backend: a pure **domain** at the center, **ports**
(interfaces) the domain depends on, and **adapters** (JPA, Kafka, HTTP) plugged
in from the edges. If this is new to you, see `stashbox`'s
`docs/hexagonal-architecture-plan.md` for the full explanation; the short
version:

> Business rules live in a pure Kotlin class with no framework imports.
> Everything the domain needs from outside (database, message bus, another
> service) is declared as an interface the domain owns. Concrete
> implementations plug in from the outside. Dependencies always point inward.

Concretely for **Wallet Service** (the first one we build):
- **Domain:** `Wallet` (balance, owner), `LedgerEntry` (a double-entry
  bookkeeping row), and the rule "a transfer only succeeds if the source wallet
  has sufficient balance."
- **Inbound port:** `TransferFundsUseCase` (what the service offers).
- **Outbound ports:** `WalletRepository` (persistence), `PaymentEventPublisher`
  (publishing `WalletDebited`/`PaymentSettled` to Kafka).
- **Adapters:** a Kafka **consumer** (inbound: reacts to
  `PaymentAuthorizationRequested`), a JPA **persistence adapter** (MySQL), a
  Kafka **producer** (outbound: publishes the result).

Every other service repeats this shape. Once you've built one, you've built the
pattern for all of them.

### 2a. The BFF's hexagon, specifically

The BFF is a hexagon too, but its shape is different enough to draw on its
own. It owns no database of its own; its outbound adapters call **other
services' APIs** and a **shared external cache/search index**, not a datastore
it controls.

```
                                  ┌───────────────────────────────┐
 Mobile / Web ────── calls ─────►│  adapter/in/web                 │
 client                          │  PaymentController, etc.        │  INBOUND ADAPTER
                                  └────────────────┬─────────────────┘
                                                   │ calls
                                                   ▼
                                  ┌───────────────────────────────┐
                                  │  inbound port (use case)        │
                                  │  e.g. InitiatePaymentUseCase    │
                                  └────────────────┬─────────────────┘
                                                   │ implements
                                                   ▼
                                  ┌───────────────────────────────┐
                                  │  APPLICATION SERVICE            │  THE "DOMAIN" HERE IS
                                  │  thin: aggregation, response    │  DELIBERATELY THIN.
                                  │  shaping, idempotency checks.   │  THE REAL BUSINESS
                                  │  No deep business rules, those  │  RULES LIVE IN THE
                                  │  live in the core services.     │  CORE SERVICES BELOW.
                                  └──┬───────────┬───────────┬───┬──┘
                                     │           │           │   │
                     outbound ports ▼           ▼           ▼   ▼
                          ┌───────────┐┌───────────┐┌──────────┐┌─────────┐
                          │ Payment   ││ History   ││Idempot-  ││ Cache   │
                          │ Service   ││ Query     ││ency      ││ Port    │
                          │ Client    ││ Port      ││Store Port││         │
                          │ (port)    ││ (port)    ││(port)    ││ (port)  │
                          └─────┬─────┘└─────┬─────┘└────┬─────┘└────┬────┘
                                │            │            │           │
                     adapters   ▼            ▼            ▼           ▼
                          HTTP client   Elasticsearch   Redis       Redis
                          to Payment    client (reads   (SETNX on   (GET/SET
                          Service       the read model  a retried   a cached
                          (REST)        built by CQRS)  request)    response)
```

**What's different from Wallet Service's hexagon:** Wallet Service's outbound
adapters plug into a database and a message bus *it owns* (MySQL, a Kafka
producer). The BFF's outbound adapters plug into *other services' APIs* and a
*shared, external* Redis/Elasticsearch, it owns none of that data itself. Its
domain is deliberately thin, aggregation and response-shaping rules, not deep
business rules, those stay downstream in the core services. That thinness is
not a shortcut, it's the whole point of the pattern: a BFF is allowed to be
shallow on business logic because its job is orchestration for one specific
frontend, not being a source of truth.

---

## 3. The new part: how services stay correct together

This is what stashbox never needed, because it was one service. HexPay has
several services that must agree on the state of a payment without ever
sharing a database or a single transaction. Four ideas make that possible.

### 3a. Why not just call each other synchronously, like the BFF calls a service?

A synchronous REST call couples two services **in time**: if Wallet Service is
down for even 10 seconds, a direct call from Payment Service fails immediately,
and the whole payment has to be retried or rejected.

An **event** (published to Kafka) decouples the two services in time: if Wallet
Service is briefly down, the event just waits in Kafka. When Wallet Service
comes back, it picks up exactly where it left off. Nothing times out on the
client side, and nothing is lost.

Trade-off, worth being honest about: synchronous calls are simpler and give you
an answer immediately; async events are more resilient to partial failure, but
the system is only **eventually consistent**, there's a brief window where a
payment is "in progress" and not yet final. The BFF still calls Payment Service
synchronously to *start* the saga and return an initial `PENDING` status fast;
the client then polls or is notified when it's final.

### 3b. The Saga pattern: HexPay's payment flow, step by step

A **saga** is a sequence of local transactions, each inside a different
service, coordinated by events. Each step either moves the saga forward, or, if
something fails partway through, triggers a **compensating action** that undoes
the steps already taken. There is no single distributed transaction spanning
services, that doesn't scale and doesn't fail gracefully; a saga is the
alternative.

HexPay's P2P / merchant payment saga:

```
 1. BFF -> Payment Service:  POST /payments {from, to, amount, idempotencyKey}
 2. Payment Service:         INSERT PaymentRequest (status=INITIATED)
                             INSERT outbox row            } same local
                             in ONE database transaction  } transaction
 3. Outbox relay:            reads the outbox row, publishes
                             `payment.initiated` to Kafka
 4. Wallet Service consumes `payment.initiated`:
      - ONE atomic local transaction: debit `from` wallet, credit `to`
        wallet, write two LedgerEntry rows (double-entry bookkeeping).
      - Publishes `payment.settled` (success) or `payment.failed`
        (insufficient balance / wallet not found).
 5. Payment Service consumes the result, updates its own row to
    SETTLED or FAILED.
 6. Notification Service (later phase) consumes the final status and
    notifies the user.
```

**Why is the transfer one atomic step inside Wallet Service, instead of two
separate saga steps (debit, then credit)?** Because both wallets live in the
*same* service, the *same* consistency boundary. A single local database
transaction can debit one row and credit another atomically, no saga needed
for that part. Sagas are for coordinating **across** services that do not share
a database; inside one service, use a normal ACID transaction. This distinction
is exactly the kind of trade-off worth being able to explain clearly.

**Compensating action, made concrete: refunds.** A settled payment can be
refunded. Payment Service starts a *new*, reverse saga: publish
`payment.refund.requested`, Wallet Service does the reverse transfer (credit
back the payer, debit the payee), and publishes `payment.refunded`. If a
payment needs to be cancelled *before* it settled (say, risk rejects it), no
money ever moved, so there is nothing to compensate, the saga just ends in
`FAILED`. The compensation is only needed for undoing a step that already
happened.

### 3c. The Outbox pattern: publishing reliably

**The problem this solves (the "dual write" problem):** Payment Service needs
to (1) save the `PaymentRequest` to its database and (2) publish
`payment.initiated` to Kafka. If these are two separate operations, there's a
gap where one can succeed and the other fail: the database commits but the
Kafka publish times out, and now a payment exists that nobody downstream will
ever process. Or the reverse: an event is published for a database write that
then rolls back.

**The fix:** write the event to an **outbox table**, in the *same database, in
the same transaction* as the `PaymentRequest` row. The database engine
guarantees both rows commit together or neither does, that's what a
transaction *is*. Nothing else needs to be reliable at that moment.

A separate, independent process (in HexPay's MVP: a simple `@Scheduled` poller
that runs every few hundred milliseconds and queries unpublished outbox rows)
reads that table and publishes to Kafka, marking each row as sent once
successful. If the publish fails, the row just stays unpublished and gets
retried on the next poll, nothing is lost, because the source of truth (the
outbox row) was safely committed to the database from the start.

*Production-grade upgrade, worth knowing even though HexPay's MVP uses the
simpler poller:* Debezium or another CDC (change-data-capture)
tool reads the database's write-ahead log directly and streams outbox rows to
Kafka with lower latency and no polling delay.

### 3d. Idempotency: two different problems, two different fixes

**Client-facing idempotency (the client might retry).** If a mobile client's
`POST /payments` times out, it doesn't know whether the payment was created or
not, retrying is the only safe option, so the server must make that retry
harmless. The client sends an `Idempotency-Key` header; before creating a new
`PaymentRequest`, we check whether that key was already used (a unique
constraint on the key, or a Redis `SETNX`). If it was, we return the
**existing** result instead of creating a second payment.

**Event-consumer idempotency (Kafka can redeliver).** Kafka is
**at-least-once** by default, a consumer can see the same message twice (for
example after a rebalance). So Wallet Service, consuming
`payment.initiated`, must not transfer the money twice if it sees the event
twice. Fix: record the payment ID as "already processed" (a unique constraint
on a `processed_events` table, or a Redis key with a TTL) and skip the transfer
if it's already there.

These are genuinely different problems (a client retrying an HTTP call vs. a
message bus redelivering an event) with genuinely different fixes. Keeping them
distinct, instead of hand-waving "idempotency" as one thing, is worth
understanding precisely.

### 3e. CQRS: writing money and reading history are different problems

The **write side** (Payment Service, Wallet Service) is optimized for
correctness: relational, ACID, saga-coordinated, and deliberately not fast for
flexible queries like "show me all my transactions over ¥5000 in the last
month, sorted by merchant." Query-ing that directly against the ledger tables
would be slow and would compete for resources with the thing that must never
be slow: the actual money movement.

The **read side** solves this by not touching the write-side tables at all. A
**Read-Model Service** consumes every payment lifecycle event off Kafka
(`payment.initiated`, `.settled`, `.failed`, `.refunded`) and builds a
denormalized, search-optimized copy in **Elasticsearch**. The BFF's
`GET /transactions` reads *only* from this index, never from Payment or
Wallet's databases.

This is **Command Query Responsibility Segregation**: commands (writes) go
through the saga and stay strict; queries (reads) are served from a
purpose-built store, fed asynchronously by the same events, that can scale and
evolve on its own. The read side is allowed to lag by a second or two behind
the write side (eventual consistency again), which is a completely acceptable
trade-off for a transaction history screen.

---

## 4. Database choices, grounded in these specific services

| Database | Owning service | Why this one |
|---|---|---|
| **MySQL / Aurora** | Wallet Service, Payment Service | Money needs ACID transactions and strict consistency, a lost balance update or a double-spend is unacceptable. This is the ledger; relational integrity is the right tool. |
| **DynamoDB** | User / Merchant Service | Simple key-value lookups (user by ID, merchant by QR code) at very high read volume, millions of users, no joins needed, flexible profile schema. |
| **TiDB (HTAP)** | Fraud Service | MySQL-wire-compatible, but handles transactional writes (record every check) *and* real-time analytical queries (velocity patterns, spend anomalies) on the same data, no separate ETL pipeline to an analytics store needed. Exactly the dual need fraud scoring has. |

Rough schema sketch (Wallet Service, the first one we build):

```
wallet            id, owner_user_id, balance, version (optimistic locking)
ledger_entry      id, wallet_id, payment_id, direction (DEBIT/CREDIT), amount, created_at
```

```
payment_request   id, from_wallet_id, to_wallet_id, amount, status, idempotency_key, created_at
outbox            id, aggregate_id, event_type, payload_json, published (bool), created_at
```

---

## 5. Kafka topics, concretely

| Topic | Producer | Consumer(s) | Purpose |
|---|---|---|---|
| `payment.initiated` | Payment Service | Wallet Service, (later) Fraud Service | Start the saga |
| `payment.settled` | Wallet Service | Payment Service, Notification Service, Read-Model Service | Money moved successfully |
| `payment.failed` | Wallet Service | Payment Service, Read-Model Service | Money did not move (insufficient balance, etc.) |
| `payment.refund.requested` | Payment Service | Wallet Service | Start the reverse saga |
| `payment.refunded` | Wallet Service | Payment Service, Notification Service, Read-Model Service | Reverse transfer completed |

---

## 6. Redis, three distinct uses (do not conflate these)

1. **Idempotency keys**, `idempotency:{key}`: dedupes a retried client
   request (section 3d).
2. **Rate limiting / velocity checks**, `ratelimit:{userId}`: a fast,
   pre-Fraud-Service guard, "max N payments per user per minute."
3. **BFF read cache**, `cache:transactions:{userId}:{page}`: caches the
   aggregated transaction-history response so repeated reads don't hit the
   Read-Model Service every time.

---

## 7. ELK, two roles

1. **Centralized structured logs.** Every service logs JSON with a
   correlation ID, the payment ID itself, propagated through HTTP headers and
   Kafka message headers, so Kibana can show one payment's entire journey
   across BFF → Payment → Wallet → Notification in one search.
2. **The search index that IS the CQRS read model** (section 3e). The same
   Elasticsearch cluster that stores logs can hold a separate index for
   searchable transaction history, two different indices, one purpose-built
   for search speed, one for observability.

---

## 8. Deployment

- **Monorepo, multiple Gradle modules** (`bff`, `payment-service`,
  `wallet-service`, ...), one repo, each module independently buildable and
  runnable. Practical for a portfolio project reviewed end to end, and a real
  pattern some companies use in practice too.
- Each module gets its **own Dockerfile**.
- **`docker-compose.yml`** for local dev: MySQL, Kafka (KRaft mode, no
  Zookeeper needed), Redis, and, in later phases, TiDB and DynamoDB Local.
- **Kubernetes manifests** per service for the real deploy target (AWS EKS
  primary).
- **ArgoCD** watching the repo for GitOps-style deploys, a common pattern at
  companies running Kubernetes at scale.
- Deliberately **cloud-agnostic manifests** (no AWS-specific glue baked into
  the app code) so "this also runs on GCP unchanged" is an honest, defensible
  claim, not a stretch.

---

## 9. Repo layout

Backend and frontend are split at the top level, matching the two-sided
nature of the project: multiple JVM services on one side, multiple client
platforms on the other.

```
hexpay/
├── plan.md                    (this file)
├── docker-compose.yml
├── infra/
│   └── mysql-init/             (creates each core service's own database)
├── backend/                    (Gradle multi-module root)
│   ├── settings.gradle.kts
│   ├── build.gradle.kts
│   ├── bff/                     (not a core service, stays a sibling to core/)
│   └── core/                    (own their data; nobody calls them but the BFF)
│       ├── wallet-service/
│       ├── payment-service/
│       ├── fraud-service/       (phase 2)
│       ├── user-service/        (phase 3)
│       └── read-model-service/  (phase 4)
│   (notification-service, phase 5, and k8s/, phase 6, land here too)
└── frontend/
    ├── web/                     (Vue 3 + TypeScript, updated as each phase lands)
    ├── ios/                     (later, once the backend is complete)
    └── android/                 (later, once the backend is complete)
```

Module NAMES stay flat in Gradle (`:wallet-service`, not `:core:wallet-service`),
`settings.gradle.kts` remaps each one's `projectDir` into `core/`, so the
nested folder is purely organizational, it doesn't change how you invoke
`./gradlew :wallet-service:test` etc.

The web app (`frontend/web`) is a thin demo/testing client, deliberately
kept simple, its point is to make each backend phase visible and testable
as it's built, not to be a polished product UI. Its activity log panel logs
every API call in real time, labeled with the backend service it hit, so
the architecture is visible while clicking around, not just in the network
tab. `frontend/web/src/api/config.ts` is updated to point at the BFF once
it exists (phase 1c), replacing the direct-to-Wallet-Service wiring used
for now.

---

## 10. Phased build plan

Same discipline as stashbox: small steps, each one compiling and testable
before moving to the next. Depth over breadth. Status is tracked here as we
go, checked off as each step lands.

### Phase 1 (in progress): one real saga, end to end

BFF + Payment Service + Wallet Service. One P2P/merchant transfer working
over Kafka, with the outbox pattern and both kinds of idempotency.
MySQL/Aurora only. This alone proves the hardest part of the whole system.

- [x] **1a. Wallet Service.** Hexagonal (domain, ports, adapters), the
      `WalletTransfer` domain service, optimistic locking on `Wallet` via
      `@Version`, event-consumer idempotency via a `processed_payment` unique
      key, a Kafka consumer on `payment.initiated`, a Kafka producer for
      `payment.settled`/`payment.failed`, and a small REST surface for
      creating/reading wallets. Tests at all three layers (domain, service,
      web slice), same shape as stashbox.
- [x] **1b. Payment Service.** The saga orchestrator: `PaymentRequest` domain
      with its state machine (`INITIATED -> SETTLED/FAILED`), the outbox
      table plus a scheduled relay publishing to Kafka reliably (`FOR UPDATE
      SKIP LOCKED` for concurrency-safe polling), a consumer for Wallet
      Service's result events, and client-facing idempotency via a required
      `idempotencyKey` in the request body (a unique DB constraint, not a
      racy check-then-insert). `POST /payments` exposed directly for now,
      the same temporary shortcut as Wallet Service's REST surface. Verified
      with a real end-to-end run: initiate, settle, and a retried
      idempotency key returning the original payment untouched. Tests at
      all three layers, same shape as Wallet Service.
- [x] **1c. BFF.** Sits in front of Wallet Service and Payment Service, the
      browser calls only this now (`frontend/web/src/api/config.ts` updated
      accordingly). No domain layer, deliberately: nothing here is a
      business rule, it is orchestration only. Forwards the idempotency key
      as-is rather than re-implementing the check, Payment Service still
      owns the real uniqueness constraint. One genuine aggregation:
      `GET /payments/{id}` returns the payment plus both wallets, fetched
      *concurrently* (Kotlin coroutines, `async`/`await`, plan.md section
      11's "concurrent fan-out"), not sequentially. `GET /payments` (the
      list) is deliberately left unenriched, per-item enrichment there would
      mean N+1 downstream calls, exactly the trap a BFF has to avoid.
      Verified end to end through the BFF alone: full saga, and the
      aggregated detail view with correct, live balances. Both HTTP clients
      run behind a circuit breaker (Resilience4j, same pattern as
      stashbox's AI adapter): reads degrade gracefully (empty list / null)
      when a downstream is unreachable, writes do not get a silent
      fallback, since faking a successful wallet creation or payment
      initiation would be actively wrong, not just unhelpful. Proven with a
      test pointed at a dead port, not just claimed.

**Phase 1 complete.** Client -> BFF -> Payment Service -> outbox -> Kafka ->
Wallet Service -> Kafka -> Payment Service -> BFF -> client, entirely
working, with both idempotency mechanisms, the saga, the outbox pattern, and
one real BFF aggregation, all proven with real runs, not just unit tests.

### Phase 2: risk scoring (complete)

Fraud Service, hexagonal like the others: a pure domain rule (`FraudRules`,
no Redis, no TiDB, just numbers and thresholds, fully unit-tested in
isolation) fed by two outbound ports: `VelocityTracker` (Redis, a fixed-window
`INCR` + `EXPIRE` rate limit) and `SpendHistoryRepository` (TiDB, one
transactional insert per check and one analytical `SUM` aggregate over the
same table, the actual reason TiDB and not plain MySQL belongs here).

The saga topology actually changed, not just grew: Wallet Service no longer
consumes `payment.initiated` directly, Fraud Service does, and only
publishes `payment.risk-approved` (which Wallet Service now listens to
instead) once a payment clears both checks, or `payment.risk-rejected`
(consumed by Payment Service, reusing the same `INITIATED -> FAILED` state
transition an insufficient-balance failure uses) if it doesn't.

Verified live, not just with unit tests: a normal payment settled correctly
through the new four-hop path (Payment Service, Fraud Service, Wallet
Service, back to Payment Service), and firing enough rapid payments from one
wallet to cross the velocity limit produced a real `FAILED` payment with the
exact rejection reason, and confirmed no money moved for the rejected one.

Also: `backend/core/` now groups the three core services (wallet, payment,
fraud), matching this doc's own "core services" vs "BFF" language directly
in the folder structure; `bff/` stays a sibling, not nested under `core/`.

### Phase 3: real user and merchant lookups

User/Merchant Service + DynamoDB (partition key design, a GSI for QR code
lookup), replacing hardcoded IDs.

### Phase 4: CQRS read side

Read-Model Service + Elasticsearch, consuming every payment lifecycle event
into a searchable transaction-history index, separate from the write-side
databases.

### Phase 5: notifications

Notification Service (stubbed: log/console, no real SMS/push integration
needed for the demo), consuming the final saga events.

### Phase 6: deployment

Docker Compose, then Kubernetes manifests, then ArgoCD, the full deploy
story described in section 8.

---

## 11. Where NoSQL, distributed caching, and concurrency show up, concretely

Most backend-role requirements fall out of the architecture naturally. Two
skills needed deliberate design, not just "the tech is used somewhere":

**NoSQL, hands-on.** User/Merchant Service (phase 3) runs on DynamoDB on
purpose, not MySQL. Two things make this a real demonstration rather than a
checkbox: a **partition key** design (`userId`/`merchantId`) built for
single-digit-millisecond lookups at high read volume with no joins, and a
**GSI** (Global Secondary Index) for "look up merchant by QR code", a
different access pattern than "look up user by ID". Designing access patterns
up front is the actual DynamoDB skill.

**Distributed caching.** The word "distributed" is not decoration: a local,
in-process cache is not distributed caching, it becomes distributed the
moment it is shared across multiple stateless service instances. BFF and
every service run as multiple replicas in Kubernetes (phase 6), and Redis's
three roles (section 6) all depend on that sharing, an idempotency key set by
one BFF instance must be visible to a retry that lands on a *different*
instance a second later.

**Concurrency, four concrete mechanisms, not just familiarity with the word:**
- **Optimistic locking on `Wallet.version`.** Two simultaneous transfers
  hitting the same wallet must not both silently succeed. A version column
  plus a conditional update means the second writer gets a conflict and
  retries; provable with a test that fires two concurrent transfers at one
  wallet.
- **Kafka partitioned by entity ID.** `payment.*` topics are partitioned by
  `walletId`, so events for one wallet stay strictly ordered (same partition,
  same consumer) while different wallets process in parallel across
  partitions, ordering and throughput at the same time.
- **Concurrency-safe outbox polling.** Once Payment Service runs multiple
  replicas, two pollers must not publish the same outbox row twice.
  `SELECT ... FOR UPDATE SKIP LOCKED` lets each instance claim a different
  batch of unpublished rows without blocking or duplicating.
- **Concurrent fan-out in the BFF.** When the BFF needs Wallet + User + Fraud
  data for one response, it calls them concurrently (Kotlin coroutines,
  `async`/`awaitAll`), not sequentially, the everyday concurrency work a BFF
  does.

**Distributed computing** is really sections 3-3e as a whole, made explicit
per service with the CAP trade-off named: Wallet Service is **CP** (never
wrong, can be briefly unavailable under partition), Read-Model Service is
**AP** (always answers, can lag a few seconds behind the write side).

---

## 12. Cheat sheet: what this project teaches, in one line each

- "Each service owns its database; nobody else queries it directly, only its
  API or its events."
- "A saga coordinates local transactions across services with events; inside
  one service, a normal ACID transaction is enough, no saga needed there."
- "The outbox pattern solves the dual-write problem: the event and the state
  change commit in the same local transaction, a separate relay publishes it
  reliably afterward."
- "I handle two different kinds of idempotency: a client retrying a request,
  and Kafka redelivering a message, each needs its own dedupe key."
- "Reads and writes are split: writes go through the saga and stay strict,
  reads are served from a denormalized Elasticsearch index fed by the same
  events, CQRS."
- "Distributed caching only means something once the cache is shared across
  multiple instances of a service, not just 'I added Redis'."
- "Optimistic locking, partition-by-key ordering, and SKIP LOCKED are how I
  handle concurrency without reaching for a distributed lock by default."
