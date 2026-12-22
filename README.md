# Argus

> Real-time payment fraud and risk monitoring, with every decision explained and measured.

**All rights reserved.** The source is public for portfolio review only. Viewing and forking on GitHub are fine;
copying, reusing, or redistributing the code is not permitted without permission (see [LICENSE](LICENSE)).

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1-6DB33F?logo=springboot&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-C71A36?logo=apachemaven&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-4479A1?logo=mysql&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-CC0200?logo=flyway&logoColor=white)
![Apache Kafka](https://img.shields.io/badge/Apache%20Kafka-231F20?logo=apachekafka&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-DC382D?logo=redis&logoColor=white)
![JWT](https://img.shields.io/badge/JWT-000000?logo=jsonwebtokens&logoColor=white)
![React](https://img.shields.io/badge/React-18-61DAFB?logo=react&logoColor=black)
![TypeScript](https://img.shields.io/badge/TypeScript-5.6-3178C6?logo=typescript&logoColor=white)
![Vite](https://img.shields.io/badge/Vite-5-646CFF?logo=vite&logoColor=white)

Argus watches a stream of payments and decides, for each one, whether to allow it, send it for review or block it. It
does this with seven fraud rules (velocity, fan-out, fan-in, structuring, new payee with a high amount, account takeover
and flagged recipient), keeps the evidence behind every decision, raises alerts for analysts, and measures its own
precision and recall against labelled synthetic traffic. Everything runs on **synthetic data**. Argus is modelled on
concepts from payments monitoring and is not connected to any real payment scheme or bank.

## At a glance

|                |                                                                                                                                                                                                                                                                                                                                                                              |
|----------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **What it is** | A real-time fraud and risk engine: simulator, Kafka pipeline, rule engine, alerts, cases, live stream and an evaluation harness                                                                                                                                                                                                                                              |
| **Backend**    | Java 21, Spring Boot 4.1, Spring Security (JWT), JPA and Hibernate, Flyway, MySQL, Redis, Kafka, WebSocket (STOMP)                                                                                                                                                                                                                                                           |
| **Frontend**   | React 18, TypeScript 5.6, React Router 6, Vite 5, `@stomp/stompjs`, plain CSS                                                                                                                                                                                                                                                                                                |
| **API size**   | 33 REST endpoints plus one WebSocket channel (full reference in [`docs/API.md`](docs/API.md))                                                                                                                                                                                                                                                                                |
| **Verified**   | 9 evaluation runs between 2026-12-14 and 2026-12-18 (the latest over 3,779 labelled decisions: precision 0.82, recall 0.85), a continuous run of about two hours with nothing in the dead-letter topic, latency and burst measurements, a clean-clone test, and 1 automated test (the application context starts). Details in [`docs/VERIFICATION.md`](docs/VERIFICATION.md) |
| **Roles**      | `ADMIN`, `ANALYST` and `RULE_MANAGER`, with a one-time bootstrap for the first administrator                                                                                                                                                                                                                                                                                 |
| **Status**     | Version 1: backend and frontend complete                                                                                                                                                                                                                                                                                                                                     |
| **Tested on**  | Windows, Java 21 (run with `-Duser.timezone=UTC`), Node.js 24.18.0, local MySQL 8.0.44, Redis 8.0.5 and Kafka 4.3.1 in Docker                                                                                                                                                                                                                                                |
| **Data**       | Synthetic data only. This is a portfolio project, not a payment system                                                                                                                                                                                                                                                                                                       |
| **Demo video** |[Watch the 3-minute Argus walkthrough (turn on CC for subtitles)](https://youtu.be/Z-oR5xSiJD0)                                                                                                                                                                                                                                                                                                              |

**Jump to:** [Highlights](#highlights) · [Architecture](#architecture) · [Getting started](#getting-started) · [How a decision is made](#how-a-decision-is-made) · [Evaluation](#evaluation) · [Security model](#security-model) · [Verification](#verification) · [Known limitations](#known-limitations) · [Design decisions](#design-decisions-and-what-they-cost) · [Roadmap](#roadmap)

## Why this project exists

A payment engine can be correct and still be blind. Fraud does not look like one bad request: it looks like five small
payments in a minute, ten people paying one account, or a first-ever payee receiving a large amount. Spotting those
patterns needs memory of what happened a moment ago, and it needs a way to say how good the spotting is.

Argus is built around three questions. What did this account do recently? Which rules fired, and what exactly did they
see? How many real frauds did the system catch, and how many honest payments did it wrongly flag? Each answer is stored,
shown in the interface and measured, including the places where the answer is not good yet.

## Highlights

- **Seven explainable detectors.** Every decision stores one result per rule, triggered or not, with the numbers that
  were
  compared (for example the count reached and the limit). The Trace page shows them.
- **Event pipeline with a safety net.** Events travel through Kafka. A failing event is retried with back-off, and then
  moved to a dead-letter topic. An invalid event is not retried.
- **Atomic, windowed activity features in Redis.** One Lua script records a transaction, rejects duplicates and stale or
  future timestamps, and trims old data in a single step. Counts come from sorted sets, so they are exact.
- **Idempotent decisions.** A unique key on `(source_system, transaction_id)` means a retried event returns the decision
  that already exists instead of creating a second one.
- **Versioned rules.** Changing a rule's configuration creates a new immutable version. Every decision points at the
  exact
  version it used, and a change applies from the next event without a restart.
- **A labelled simulator and an evaluation harness.** Normal traffic and seven fraud scenarios are generated with known
  labels. An evaluation run counts true and false positives and negatives and reports precision, recall and the error
  rates.
- **Alerts, cases and a live stream.** Non-ALLOW decisions raise alerts. Analysts group alerts into cases and keep an
  event history. A WebSocket pushes each decision to the browser as it is made.
- **Roles.** Administrators manage users, rule managers change rules, analysts work alerts and cases and run the
  simulator and evaluations.

## Screenshots

Images live in `docs/images/`.

| Watch                                                   | Trace                                                         |
|---------------------------------------------------------|---------------------------------------------------------------|
| ![The live decision stream](docs/images/watch.png)      | ![One decision explained rule by rule](docs/images/trace.png) |
| *Watch: decisions arrive live, flagged ones stand out.* | *Trace: how Argus evaluated one transaction.*                 |

| Cases                                             | Rules                                              |
|---------------------------------------------------|----------------------------------------------------|
| ![Cases and linked alerts](docs/images/cases.png) | ![Rules and their versions](docs/images/rules.png) |
| *Cases: alerts grouped into an investigation.*    | *Rules: configuration, versions and on/off.*       |

| Proof                                                | Simulate                                                  |
|------------------------------------------------------|-----------------------------------------------------------|
| ![Evaluation runs](docs/images/proof.png)            | ![Scenario launcher](docs/images/simulate.png)            |
| *Proof: precision, recall and the confusion matrix.* | *Simulate: start a fraud scenario and follow its status.* |

## Architecture

Argus is **one Spring Boot application** with clear packages, a React frontend, and three backing services.

```mermaid
flowchart LR
    subgraph APP["Argus: one Spring Boot application"]
        direction LR
        SIM["Simulator<br/>normal traffic and 7 fraud scenarios"]
        CON["EventConsumer"]
        PRO["TransactionProcessingService"]
        ENG["DecisionEngine and 7 detectors"]
        API["REST controllers and WebSocket"]
    end
    UI["React frontend"]
    KAFKA[("Kafka: event topic")]
    DLT[("Kafka: dead-letter topic")]
    REDIS[("Redis: activity features")]
    MYSQL[("MySQL")]
    SIM -->|"publish events"| KAFKA
    KAFKA -->|"deliver"| CON
    KAFKA -.->|"failed events"| DLT
    CON --> PRO
    PRO --> ENG
    PRO <-->|"record and read activity"| REDIS
    PRO -->|"decisions, alerts, ground truth"| MYSQL
    ENG -->|"rules and versions"| MYSQL
    PRO --> API
    API --> MYSQL
    UI -->|"REST with JWT"| API
    API -->|"STOMP over WebSocket"| UI
```

| Part                              | What it does                                                                                                                                         |
|-----------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------|
| **Simulator**                     | Generates normal traffic continuously and runs fraud scenarios on request. Labels every event it publishes.                                          |
| **Kafka**                         | Carries events from the simulator to the consumer. A second topic holds events that could not be processed.                                          |
| **Consumer pipeline**             | `EventConsumer` and `TransactionProcessingService`: validate, record features, evaluate rules, save the decision, raise alerts, push to the browser. |
| **Redis**                         | Short-term memory of what each account did: outgoing and incoming transactions per account and per sender-recipient pair, kept for 24 hours.         |
| **Decision engine and detectors** | Turn the activity features into per-rule signals, then a risk score and an outcome.                                                                  |
| **MySQL**                         | Source of truth: rules and versions, decisions with per-rule evidence, alerts, cases, ground truth, evaluation runs, users, audit log.               |
| **WebSocket**                     | Pushes each new decision to signed-in browsers.                                                                                                      |

## Tech stack

| Area                   | Technology                                                                                                |
|------------------------|-----------------------------------------------------------------------------------------------------------|
| Language and framework | Java 21, Spring Boot 4.1.2, Spring MVC, Spring Security, Spring Data JPA, Spring Validation, Actuator     |
| Data                   | MySQL, Flyway migration `V1__initial__schema.sql`, Redis (Lua script), Kafka                              |
| Auth                   | JWT (jjwt 0.13.0, HS256), hashed refresh tokens, bcrypt                                                   |
| Real time              | Spring WebSocket (STOMP), `@stomp/stompjs` 7 in the browser                                               |
| Frontend               | React 18.3, TypeScript 5.6, React Router 6, Vite 5.4, plain CSS, IBM Plex Mono and Instrument Serif fonts |
| Build                  | Maven, npm                                                                                                |

## Project structure

```text
.
├── pom.xml
├── src/main/
│   ├── java/com/argus/riskengine/
│   │   ├── simulator/      scenario executors, normal traffic, label store, Kafka publisher, controller
│   │   ├── ingestion/      EventConsumer, TransactionProcessingService
│   │   ├── activity/       Redis feature store and the record-activity Lua script
│   │   ├── risk/           the 7 detectors (executors), registry, signal models
│   │   ├── decisions/      DecisionEngine, decision persistence, controller
│   │   ├── rules/          rules and immutable versions
│   │   ├── alerts/         alerts and WebSocket notifications
│   │   ├── cases/          cases, case events, alert links
│   │   ├── groundtruth/    verified outcomes
│   │   ├── evaluation/     precision and recall runs
│   │   ├── users/          users, login, refresh tokens, bootstrap and default rules
│   │   ├── security/ config/ audit/ common/
│   └── resources/
│       ├── application.yml
│       ├── db/migration/V1__initial__schema.sql
│       └── redis/record-activity.lua
├── src/test/               one test: the Spring context starts
└── argus-frontend/
    ├── package.json  vite.config.ts  index.html
    └── src/
        ├── api/            REST client and endpoint wrappers
        ├── auth/           session and token storage
        ├── realtime/       DecisionStream (STOMP client)
        ├── pages/          Watch, Trace, Cases, Rules, Proof, Simulate, Users, Login
        ├── components/     shell, graphs, shared UI
        └── lib/            formatting, scenario definitions, decision helpers
```

## Getting started

Commands are for Windows PowerShell.

### Prerequisites

- Java 21 and Maven
- Node.js (developed and tested with 24.18.0) and npm
- Docker, for Redis and Kafka
- MySQL 8.0, running locally (tested with 8.0.44)

### 1. Start Redis and Kafka

```powershell
docker compose up -d
```

This starts Redis 8.0.5 on port 6379 (container `redis-server`) and a single-node Kafka 4.3.1 in KRaft mode on port
9092 (container `local-kafka`). Both versions are pinned in `docker-compose.yml` to the ones the project was tested
with. Kafka keeps its data in a local `kafka-storage/` folder: stop the containers and delete it to start with an empty
Kafka.

MySQL runs on your machine, not in Docker. If you run Redis or Kafka some other way, you only need them reachable at the
addresses you put in `.env` below.

### 2. Create the database

```powershell
mysql -u root -p -e "CREATE DATABASE argus;"
```

Flyway creates the 13 tables the first time the backend starts. Hibernate only validates them (`ddl-auto: validate`).

### 3. Configure the backend

```powershell
copy .env.example .env
```

Edit `.env`. Spring Boot does not read a `.env` file by itself, so load it into the PowerShell session before starting
the
backend:

```powershell
Get-Content .env | ForEach-Object {
  if ($_ -match '^\s*([^#=\s][^=]*)=(.*)$') {
    [Environment]::SetEnvironmentVariable($matches[1].Trim(), $matches[2].Trim(), 'Process')
  }
}
```

The variables only exist in the PowerShell window where you ran this, so start the backend (next step) in the **same
window**.

Generate a signing key for `JWT_SECRET_KEY` (Base64, at least 32 bytes):

```powershell
$b = New-Object byte[] 48; (New-Object Security.Cryptography.RNGCryptoServiceProvider).GetBytes($b); [Convert]::ToBase64String($b)
```

Every variable is explained in [`.env.example`](.env.example). The application refuses to start if the simulator or
token
values are invalid.

### 4. Run the backend

```powershell
mvn spring-boot:run "-Dspring-boot.run.jvmArguments=-Duser.timezone=UTC"
```

Run the JVM in UTC. Decision timestamps are written in UTC by the code, and the other timestamps (evaluation runs,
ground truth, case closing, token expiry) use the JVM's time zone, so the flag keeps every time in the database
consistent. If you start the application from an IDE, add `-Duser.timezone=UTC` to the VM options of the run
configuration.

If you prefer a single command (this was tested on a clean clone), load the variables and start the backend together:

```powershell
Get-Content .env | ForEach-Object { if ($_ -match '^\s*([^#=\s][^=]*)=(.*)$') { [Environment]::SetEnvironmentVariable($matches[1].Trim(), $matches[2].Trim(), 'Process') } }; mvn spring-boot:run "-Dspring-boot.run.jvmArguments=-Duser.timezone=UTC"
```

On the first start Argus creates the Kafka topics, creates the 13 tables, creates the administrator from
`BOOTSTRAP_EMAIL` and `BOOTSTRAP_PASSWORD`, seeds the seven default rules, and starts generating normal traffic. The
backend listens on port 8080.

### 5. Run the frontend

```powershell
cd argus-frontend
copy .env.example .env
npm install
npm run dev
```

Open `http://localhost:5173` and sign in with the bootstrap administrator. The frontend expects the backend at
`http://localhost:8080` unless you change `VITE_API_URL`.

### A five-minute tour

1. Sign in as the administrator. **Watch** is already showing normal traffic arriving live, almost all of it allowed.
2. Open **Simulate** and start a fraud scenario (a velocity burst, or a payment to a flagged recipient). Follow its
   status.
3. Go back to **Watch**. Flagged decisions appear with their score and the rules that fired.
4. Open one in **Trace** to see every rule's result and the evidence it compared.
5. Open **Cases**. Create a case and link the alert that was raised.
6. Open **Rules**. Look at a rule's versions. Changing a configuration creates a new version that applies from the next
   event.
7. Open **Proof**. Run an evaluation and read precision, recall and the confusion matrix. Read the
   [evaluation caveats](#evaluation) next to the numbers.

### Tests

```powershell
mvn test
```

There is one automated test, `ArgusRiskEngineApplicationTests.contextLoads`, which starts the Spring context. It needs
the
same environment variables and running services as the application. It checks that the application wires together, not
that detection is correct. Detection quality is measured by the evaluation runs below. The frontend has a type check
(`npm run typecheck`) and a build (`npm run build`), and no automated tests.

### Troubleshooting

| Symptom                                                                                                                                            | Cause                                                                                                                                               | Fix                                                                                                                                                                      |
|----------------------------------------------------------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Every event lands in the dead-letter topic with "Unexpected configuration value"                                                                   | A rule's configuration is missing a key, or its keys are nested one level too deep (this was seen when the default rules were first seeded wrongly) | Open **Rules** and compare the configuration keys with the seeded defaults in the table under [The detectors](#the-detectors)                                            |
| The live stream does not connect                                                                                                                   | The WebSocket handshake needs a valid access token in the STOMP `CONNECT` frame, and the Spring Security WebSocket configuration must be loaded     | Sign in again. On the backend, `WebSocketSecurityConfig` provides a `csrfChannelInterceptor` bean and `WebSocketConfig` carries an `@Order` annotation: both were needed |
| Times in the interface or database are about five hours off (for example an evaluation run whose name shows one time and whose start time another) | The backend was started without the UTC flag, so some timestamps use the machine's local zone                                                       | Stop the backend and start it again with `-Duser.timezone=UTC` as in step 4                                                                                              |
| A scenario cannot start                                                                                                                            | Another scenario is still running                                                                                                                   | Wait for it to finish, or cancel it, then start again                                                                                                                    |

## How a decision is made

```mermaid
sequenceDiagram
    participant S as Simulator
    participant K as Kafka
    participant C as EventConsumer
    participant P as ProcessingService
    participant R as Redis
    participant D as MySQL
    participant E as DecisionEngine
    participant W as WebSocket
    S->>K: publish event
    K->>C: deliver event
    C->>P: process event
    P->>R: record event (one Lua script)
    P->>D: load enabled rules and active versions
    P->>E: evaluate event against the rules
    E->>R: read activity for each rule window
    E-->>P: score, outcome and per-rule results
    P->>D: save decision and rule results
    P->>D: save alert (only if not ALLOW)
    P->>W: push decision to browsers
    P->>D: save ground truth (simulator events only)
```

1. **Receive.** `EventConsumer` receives one `TransactionEvent` from the event topic and hands it to
   `TransactionProcessingService`.
2. **Validate.** The event must have an id, a positive amount, the currency `INR`, different sender and recipient, an IP
   address and a device id. An invalid event throws `IllegalArgumentException`, is not retried and goes to the
   dead-letter
   topic.
3. **Record.** `RedisAccountActivityTracker.record` runs one Lua script. It rejects a timestamp older than 24 hours or
   in
   the future, ignores a duplicate transaction id, trims entries older than 24 hours and adds the transaction to the
   sender's outgoing set, the recipient's incoming set and the sender-recipient pair set.
4. **Load rules.** `RuleManagementService.getActiveRules` reads the enabled rules and their active versions from MySQL
   for
   this event.
5. **Evaluate.** `DecisionEngine` takes each rule's `windowSeconds` (default 3600, never more than 82800), builds the
   activity context for that window once, and asks the matching detector for a signal. A detector returns a triggered or
   not-triggered signal with the evidence it compared.
6. **Score and decide.** The score is the sum of the triggered rules' points, capped at 100. A score of 70 or more is
   `BLOCK`, 40 or more is `REVIEW`, anything lower is `ALLOW`. The thresholds are `argus.decision.block-threshold` and
   `argus.decision.review-threshold` in `application.yml`.
7. **Save.** `DecisionService` saves the decision and one result row per rule in one transaction. A repeated transaction
   id returns the existing decision.
8. **Alert.** If the outcome is not `ALLOW`, one alert is created for the decision, with the highest severity among the
   triggered rules.
9. **Push.** The decision is sent to `/topic/decisions`. If this fails it is logged and the decision stays saved.
10. **Label.** For simulator events, a ground-truth record is created from the label kept by the simulator (see
    [The simulator](#the-simulator)).

If processing throws an error that is not an invalid event, Kafka retries it (1 second, then 2, then 4) and then moves
it to
the dead-letter topic. No decision is made for an event that ends up there.

### The detectors

The detectors are the `*DetectionExecutor` classes in `com.argus.riskengine.risk`. Each reads a configuration made of
`windowSeconds`, its own limits, a `score` and a `severity`. A rule fires when its count or amount **reaches** the
limit.

| Rule                    | What it looks for                                                           | Seeded limits                                                          | Points | Severity |
|-------------------------|-----------------------------------------------------------------------------|------------------------------------------------------------------------|--------|----------|
| `VELOCITY_BURST`        | Many payments from one account in a short time                              | 5 payments in 60 s                                                     | 45     | HIGH     |
| `FAN_OUT`               | One account paying many different recipients                                | 5 recipients in 600 s                                                  | 40     | MEDIUM   |
| `FAN_IN`                | Many different senders paying one recipient                                 | 5 senders in 600 s                                                     | 40     | MEDIUM   |
| `STRUCTURING`           | Several payments just under a limit                                         | 3 payments between 90,000 and 100,000 in 82,800 s                      | 50     | HIGH     |
| `NEW_PAYEE_HIGH_AMOUNT` | A first-ever payment to a payee, with a large amount                        | amount of at least 10,000, first payment to this recipient in 82,800 s | 45     | MEDIUM   |
| `ACCOUNT_TAKEOVER`      | A device or IP address the account has not used before, with a large amount | amount of at least 15,000, device or IP not seen in 82,800 s           | 60     | CRITICAL |
| `FLAGGED_RECIPIENT`     | A payment to a recipient on a watch list                                    | recipient ids 1091 to 1100                                             | 80     | CRITICAL |

With these points a flagged recipient alone is a `BLOCK`, a velocity burst alone is a `REVIEW`, and two medium rules
together are a `BLOCK`. These values are the defaults created on first start. They can be changed on the Rules page.
Where a detector can be wrong: "new payee" and "new device" only look back as far as the rule window, so an account that
has been quiet looks new again. Fan-in and fan-out count exact distinct accounts, so a busy merchant account would look
like a fraud target.

### The feature store

| Redis key                                       | Type       | What it holds                                                                         |
|-------------------------------------------------|------------|---------------------------------------------------------------------------------------|
| `argus:activity:v1:account:{id}:out`            | sorted set | The account's outgoing transactions (member: transaction id, score: event time in ms) |
| `argus:activity:v1:account:{id}:in`             | sorted set | The account's incoming transactions                                                   |
| `argus:activity:v1:pair:{sender}:{recipient}`   | sorted set | Transactions between one sender and one recipient                                     |
| `argus:activity:v1:transaction:{transactionId}` | string     | The transaction's details as JSON, expiring after 24 hours                            |

Counts and distinct counterparties come from reading the sets inside the rule's window. Because the sets hold every
transaction, the counts are exact. The cost is memory that grows with traffic during the 24-hour retention.

## The simulator

Argus is only useful if you can see it work, so it generates its own traffic.

- **Accounts.** Normal traffic uses accounts 891 to 1090. Accounts 1091 to 1100 are the flagged recipients and are never
  used by normal traffic. Each account has a normal device and IP address.
- **Normal traffic.** From the moment the application is ready, one random payment is published after a random wait
  between
  `ARGUS_SIMULATOR_NORMAL_MIN_INTERVAL_MS` and `ARGUS_SIMULATOR_NORMAL_MAX_INTERVAL_MS`. Amounts are random between
  `SIMULATOR_MIN_AMOUNT` and `SIMULATOR_MAX_AMOUNT`.
- **Fraud scenarios.** One scenario can run at a time, with at most 100 events. Start one with
  `POST /api/simulator/v1/scenarios`.

| Scenario               | What it produces                                                                 |
|------------------------|----------------------------------------------------------------------------------|
| Velocity burst         | Several payments from one account to random recipients, a chosen interval apart  |
| Fan-out                | One sender paying each recipient in a list, 3 seconds apart                      |
| Fan-in                 | Each sender in a list paying one recipient, 3 seconds apart                      |
| Structuring            | Payments inside the structuring rule's amount band that add up to a chosen total |
| New payee, high amount | One large payment to a recipient the sender has not paid                         |
| Account takeover       | Payments from one account using a device and IP address it has not used          |
| Flagged recipient      | One payment to a watch-listed recipient                                          |

- **Ground truth.** The simulator labels every normal event `LEGITIMATE` and every scenario event `FRAUD`, and keeps the
  label in an in-memory store, apart from the event. The engine never reads it. After a decision is saved, the
  processing
  service looks the label up and writes a ground-truth record, so the evaluation has something to compare against.
- **Reproducing a run.** The simulator uses unseeded random numbers, so two runs never produce the same events. What you
  can compare is the evaluation numbers, not individual transactions.

## Evaluation

An evaluation run counts every ground-truth record against its decision. A decision of `REVIEW` or `BLOCK` counts as
"flagged"; `ALLOW` counts as "not flagged".

|                         | Flagged             | Not flagged         |
|-------------------------|---------------------|---------------------|
| **Actually fraud**      | true positive (TP)  | false negative (FN) |
| **Actually legitimate** | false positive (FP) | true negative (TN)  |

Precision = TP / (TP + FP). Recall = TP / (TP + FN). False positive rate = FP / (FP + TN). False negative rate =
FN / (FN + TP). A rate is left empty when its denominator is zero.

Results from nine runs between 2026-12-14 and 2026-12-18 on a local machine. The runs are cumulative: the data was not
cleared between them, so each run includes the earlier ones.

| Run (start time) | Evaluated | TP  | TN    | FP | FN | Precision | Recall | FP rate |
|------------------|-----------|-----|-------|----|----|-----------|--------|---------|
| 1 (12-14 11:42)  | 326       | 21  | 290   | 10 | 5  | 0.6774    | 0.8077 | 0.0333  |
| 2 (12-14 11:56)  | 548       | 69  | 445   | 15 | 19 | 0.8214    | 0.7841 | 0.0326  |
| 3 (12-14 12:24)  | 909       | 101 | 755   | 30 | 23 | 0.7710    | 0.8145 | 0.0382  |
| 4 (12-14 12:57)  | 1,348     | 134 | 1,134 | 45 | 35 | 0.7486    | 0.7929 | 0.0382  |
| 5 (12-14 17:51)  | 1,705     | 175 | 1,427 | 55 | 48 | 0.7609    | 0.7848 | 0.0371  |
| 6 (12-15 08:10)  | 2,165     | 179 | 1,856 | 78 | 52 | 0.6965    | 0.7749 | 0.0403  |
| 7 (12-16 09:13)  | 2,481     | 275 | 2,071 | 79 | 56 | 0.7768    | 0.8308 | 0.0367  |
| 8 (12-18 09:00)  | 3,461     | 380 | 2,936 | 82 | 63 | 0.8225    | 0.8578 | 0.0272  |
| 9 (12-18 17:13)  | 3,779     | 388 | 3,238 | 85 | 68 | 0.8203    | 0.8509 | 0.0256  |

Run 9 is the one shown on the Proof page: 388 of 456 fraud events caught. The Proof page also shows the design targets
from the project's design: recall of at least 85 percent and false alarms below 1 percent. Recall (85.1 percent) just
meets its target; the false alarm rate (2.56 percent) does **not** meet its target yet.

**How to read these numbers.**

- The data is synthetic and the fraud is generated by the same author who wrote the rules. The numbers show that the
  system and the tuning loop work. They do not predict accuracy on real payments.
- The main reason for the missed fraud, as far as I can tell, is how fraud is labelled. In velocity, fan-in and fan-out
  scenarios the first few events are labelled fraud, but each detector can only fire once its threshold is reached, so
  those early events are allowed and counted as missed. A threshold rule cannot catch them by design (the Simulate page
  says so too). Reading the code, the same effect appears in structuring (it needs three payments) and in account
  takeover (after the first payment from a new device, that device is no longer new). This has not been measured per
  scenario. Labelling by when a pattern becomes detectable is on the [roadmap](#roadmap).
- Why legitimate payments are flagged (the false alarms) has not been analysed yet. The first step is to list which
  rules
  fire on legitimate payments.
- Evaluation counts all ground truth ever recorded, with no date filter.

## Rule lifecycle

- A rule has a `ruleCode`, a name, an enabled flag and a list of versions.
- `PUT /api/rules/v1/{ruleCode}/configuration` creates a **new version** and makes it the active one. Earlier versions
  are
  kept. Each decision's per-rule results point at the version that was used.
- `PATCH /api/rules/v1/{ruleCode}/status` switches a rule on or off. A disabled rule is not evaluated.
- The engine reads enabled rules and their active versions from MySQL for every event, so a change applies from the next
  event, with no restart.
- Rule changes are written to the audit log. Only `ADMIN` and `RULE_MANAGER` can change rules.
- **Not implemented:** a shadow mode, a second-person approval step, and replaying stored events against a new version.
  These are on the roadmap.

## Cases and alerts

- Every decision that is not `ALLOW` creates one alert (`OPEN`, `INVESTIGATING` or `RESOLVED`) with a severity from
  `LOW`
  to `CRITICAL`.
- An analyst can open a case (status `OPEN`, `INVESTIGATING` or `CLOSED`, priority `LOW` to `CRITICAL`), assign it,
  link alerts to it, add investigation notes and change its status. An alert can belong to at most one case.
- Every change to a case writes a case event (created, assigned, status changed, alert linked or unlinked, note, closed)
  with the user who made it.

## Real-time stream

The browser opens a STOMP connection to `/ws`, sending its access token in the `Authorization` header of the `CONNECT`
frame, and subscribes to `/topic/decisions`. Each message carries the transaction id, the decision id, the outcome, the
risk
score, the triggered rule codes and a timestamp. The frontend merges these with the decisions loaded over REST, so the
stream is a convenience and MySQL stays the source of truth.

## Frontend

Eight routes: Login, **Watch** (live stream and alerts), **Trace** (rule-by-rule explanation of one decision),
**Cases**, **Rules**, **Proof** (evaluation and ground truth), **Simulate** and **Users** (create users, administrators
only). The frontend is a React and TypeScript application using React Router, Vite and a small REST client that
refreshes
the access token when it expires, plus a STOMP client for the stream. Styling is plain CSS.

How it was made: I wrote the backend myself. The frontend was generated with Claude from a six-page design we locked
together and from the backend code, and I reviewed and ran it against my backend. Design discussion and code review were
also done with Claude.

## Data model

```mermaid
erDiagram
    users ||--o{ rule_versions : "creates"
    rules ||--o{ rule_versions : "has versions"
    rule_versions ||--o{ decision_rule_results : "used in"
    decisions ||--o{ decision_rule_results : "has results"
    decisions ||--o| alerts : "raises"
    decisions ||--o| ground_truth : "verified as"
    users ||--o{ ground_truth : "verifies"
    cases ||--o{ case_alerts : "links"
    alerts ||--o| case_alerts : "linked in"
    cases ||--o{ case_events : "records"
    users ||--o{ case_events : "performs"
    users ||--o{ cases : "assigned to"
    users ||--o{ eval_runs : "starts"
    users ||--o{ refresh_tokens : "owns"
    users ||--o{ audit_logs : "acts"
    decisions {
        int id
        string source_system
        string transaction_id
        decimal amount
        int risk_score
        string decision
        json decision_reasons
    }
    decision_rule_results {
        int id
        boolean triggered
        int contribution_score
        json evaluation_details
    }
    rule_versions {
        int id
        int version
        json configuration
    }
    ground_truth {
        int id
        string actual_outcome
        string verification_source
    }
    eval_runs {
        int id
        int true_positives
        int false_positives
        decimal precision_score
        decimal recall
    }
```

13 tables, created by one Flyway migration. Notable constraints: `decisions` is unique on
`(source_system, transaction_id)`; `alerts` and `ground_truth` are unique on `decision_id`; a rule's version numbers are
unique per rule; an alert can appear in only one case; and an evaluation run's four counts must add up to its total.

## API overview

Full request and response details are in [`docs/API.md`](docs/API.md). Lists use `number` and `size` query parameters.
Errors use `{ "status", "error", "message" }`.

| Area         | Endpoints                                                                                                                                                                                                                   |
|--------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Auth         | `POST /api/auth/v1/login`, `/refresh`, `/logout`                                                                                                                                                                            |
| Users        | `POST /api/users/v1/user`                                                                                                                                                                                                   |
| Decisions    | `GET /api/decisions/v1`, `GET /api/decisions/v1/{decisionId}/rule-results`                                                                                                                                                  |
| Alerts       | `GET /api/alerts/v1`, `GET /{id}`, `GET /status/{status}`, `PATCH /{id}/status`                                                                                                                                             |
| Cases        | `POST`, `GET`, `GET /{caseId}`, `GET /{caseId}/details`, `PATCH /{caseId}/assignment`, `PATCH /{caseId}/status`, `POST /{caseId}/alerts`, `DELETE /{caseId}/alerts/{alertId}`, `POST /{caseId}/notes` under `/api/cases/v1` |
| Rules        | `POST`, `GET`, `GET /versions`, `PUT /{ruleCode}/configuration`, `PATCH /{ruleCode}/status` under `/api/rules/v1`                                                                                                           |
| Ground truth | `POST`, `GET` under `/api/ground-truth/v1`                                                                                                                                                                                  |
| Evaluation   | `POST`, `GET`, `GET /{evalId}`, `GET /status/{status}` under `/api/evaluation-runs/v1`                                                                                                                                      |
| Simulator    | `POST /api/simulator/v1/scenarios`, `POST /cancel`, `GET /status`                                                                                                                                                           |
| WebSocket    | `/ws` (STOMP), subscribe to `/topic/decisions`                                                                                                                                                                              |
| Health       | `GET /actuator/health`                                                                                                                                                                                                      |

## Security model

| Who                                | May do                                                                                |
|------------------------------------|---------------------------------------------------------------------------------------|
| Anyone                             | Sign in, refresh a token, sign out                                                    |
| Any signed-in user                 | Read decisions and rules                                                              |
| `ADMIN`, `ANALYST`, `RULE_MANAGER` | Read alerts, cases, ground truth and evaluation runs                                  |
| `ADMIN`, `ANALYST`                 | Change alert status, work cases, add ground truth, run evaluations, use the simulator |
| `ADMIN`, `RULE_MANAGER`            | Create rules, change rule configuration, switch rules on or off                       |
| `ADMIN`                            | Create users                                                                          |

- **Tokens.** Access tokens are JWTs signed with HS256, carrying the user id and role, with a lifetime set by
  `ACCESS_TOKEN_EXPIRY`. Refresh tokens are 32 random bytes; only their SHA-256 hash is stored, and logging out revokes
  them. A refresh token is not rotated when it is used.
- **Passwords.** Hashed with bcrypt. A password longer than 72 bytes is rejected at sign-in.
- **Transport.** The API is stateless, so CSRF protection is off. CORS allows the single origin in `FRONTEND_URL`. The
  WebSocket `CONNECT` frame must carry a valid token.
- **First administrator.** Created once from `BOOTSTRAP_EMAIL` and `BOOTSTRAP_PASSWORD` if no administrator exists.
- **Secrets.** `.env` files are ignored by git. Only `.env.example` files are committed.
- **Not present:** login rate limiting, account lockout and TLS configuration. Run it locally or behind something that
  provides them.

## Verification

What has been recorded so far:

- **Evaluation runs.** Nine runs between 2026-12-14 and 2026-12-18, listed above.
- **Clean-clone test.** On 2026-12-18 the repository was cloned into an empty folder and started against an empty
  database by following this README: the backend started on the first try, the administrator signed in, and the first
  decision appeared. Its first evaluation run covered 19 labelled decisions (TP 4, TN 11, FP 0, FN 4).
- **Soak run.** The application ran for about two hours with normal traffic and scenarios started from the interface,
  with
  no errors in the log and nothing in the dead-letter topic (reported by the author after watching the topic).
- **Automated test.** One: the Spring context starts. `mvn clean test` passes on the release code (1 test, 2026-12-17).
- **Latency and burst.** Measured on 2026-12-16 on the author's Windows machine: one backend instance, one consumer
  thread, MySQL on the same machine and Redis and Kafka in Docker. Latency is the time from the event's creation to the
  saved decision (`decision_timestamp` minus `transaction_timestamp`).

| Measurement | Result |
|---|---|
| Normal traffic (a payment every 10 to 20 seconds): median and 95th percentile | 275 ms and 928 ms |
| A 100-event velocity burst (the scenario maximum) with 50 ms between events: all 100 events were published in about 5 seconds, and the 100 decisions were saved from first to last in | 21.5 seconds, about 4.7 decisions per second |
| The window around that burst (110 decisions, the 100 burst events plus normal traffic): average and maximum latency | 806 ms and 17.6 seconds |
| The same window: median and 95th percentile | 563 ms and 15,262 ms |

  The burst shows where the limit is. Events were published at about 20 per second, one consumer thread saved about
  five per second, so the rest waited in Kafka and the last event waited about 17 seconds. That matches the span of
  the saved decisions (21.5 s) minus the time it took to publish them (about 5 s). This is a single local instance
  with synthetic traffic and has not been tuned or profiled; it is not a throughput claim for any other setup.
- **Detail.** The numbered checks, with dates and environment, are in [`docs/VERIFICATION.md`](docs/VERIFICATION.md).

**Behaviour checks recorded on 2026-12-16** (reported by the author; details in [
`docs/VERIFICATION.md`](docs/VERIFICATION.md)):

| Situation                                                                   | What happened                                                                                                                                                                                                                                         |
|-----------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| A rule's configuration is changed, then one event is published              | A new rule version exists, and the new decision's rule result points at it                                                                                                                                                                            |
| A rule is disabled, then one event is published                             | The decision has one fewer rule result row                                                                                                                                                                                                            |
| A malformed event is published to the topic                                 | It lands in the dead-letter topic and the application keeps running                                                                                                                                                                                   |
| Redis is stopped for about a minute during normal traffic and a scenario    | The log shows a Redis connection error and the application stays up. No decisions are made while Redis is down. When Redis returns, every event published during the outage is processed and appears in the interface. Longer outages were not tested |
| Kafka is stopped for about a minute and then started, and a scenario is run | The scenario completes and decisions appear                                                                                                                                                                                                           |
| A request with no token                                                     | `401`                                                                                                                                                                                                                                                 |
| A role that is not allowed (for example a rule manager starting a scenario) | `403`                                                                                                                                                                                                                                                 |
| A login with a blank email                                                  | `400` with the message `email:Email cant be null`                                                                                                                                                                                                     |
| A request body that cannot be read (for example an empty `priority`)        | `400` with `Malformed JSON`                                                                                                                                                                                                                           |
| A request with the wrong HTTP method                                        | `405`                                                                                                                                                                                                                                                 |
| The three roles walked through in the interface                             | Administrator: everything; analyst: everything except changing rules; rule manager: changes rules and reads everything else                                                                                                                           |

**No recorded results yet for:** a rule configuration with a missing key; sustained load longer than one 100-event
burst;
behaviour with several consumer threads or instances; invalid enum values in a path and unknown routes (no dedicated
handler,
so they may return `500`); the browser stream across a token expiry.

## Known limitations

- **Early events in a fraud scenario are counted as missed.** Threshold detectors cannot fire on the first events of a
  velocity, fan-in or fan-out pattern, yet the simulator labels them fraud. This lowers recall. Planned for V2.
- **False alarms are above the design target.** 2.56 percent of legitimate payments are flagged against a target of
  below 1 percent, and the cause has not been analysed.
- **Evaluation is cumulative and synthetic.** It counts all ground truth ever recorded, and the fraud is generated by
  the
  same author who wrote the rules.
- **Simulator runs cannot be reproduced.** No random seed.
- **The label store is in memory.** Events in flight during a restart get no ground truth. One backend instance only.
- **One consumer thread, about five decisions per second.** The listener uses the default concurrency of one. In a
  100-event
  burst on a local machine it saved about 4.7 decisions per second, and the 95th-percentile latency rose from about
  0.9 seconds to about 15 seconds. It has not been tuned or profiled.
- **Failed events are not replayed.** Events in the dead-letter topic stay there; there is no consumer or replay tool.
- **Rule configuration is checked lightly.** An update must be a non-empty JSON object. A missing key is found only when
  an
  event is evaluated, where it makes processing fail (from reading the code; not tested).
- **Thresholds for the outcome (40 and 70) live in `application.yml`.** They cannot be changed from the interface.
- **No shadow mode, second-person approval or replay.**
- **No Strongroom connection.** Argus does not read Strongroom's events yet.
- **Security gaps.** No login rate limiting or lockout, refresh tokens are not rotated, and there is no list or disable
  endpoint for users.
- **Two checks are minimal.** One automated test, and none for the frontend.

## Design decisions and what they cost

| Decision                                        | Why                                                                               | What it costs                                                                     |
|-------------------------------------------------|-----------------------------------------------------------------------------------|-----------------------------------------------------------------------------------|
| Rules and scores, not machine learning          | Every decision can be explained rule by rule, and thresholds can be tuned by hand | Fixed patterns; fraud just under a threshold is missed; needs tuning against data |
| Exact activity in Redis sorted sets             | Exact counts of transactions and distinct accounts, one atomic script per event   | Memory grows with traffic during the 24-hour retention; no approximate structures |
| Rules read from MySQL for every event           | A rule change applies at once, with no restart or cache to invalidate             | One extra database read per event                                                 |
| Immutable rule versions linked from decisions   | You can always say which version produced a decision                              | More rows; no shadow mode yet to test a version before it is live                 |
| Unique key on `(source_system, transaction_id)` | A retried event cannot create a second decision                                   | A repeated event is evaluated again before the existing decision is returned      |
| One consumer thread                             | Events are handled one at a time, so a sender's payments are evaluated in order   | About five decisions per second on a local machine; a burst queues in Kafka       |
| Kafka retries, then a dead-letter topic         | A bad event cannot block the stream, and invalid events are not retried           | Nothing consumes the dead-letter topic, and no decision exists for those events   |
| Labels kept apart from events, in memory        | The engine cannot see the answers                                                 | Labels are lost on restart; single instance                                       |
| One Spring Boot application                     | Simple to run and to reason about                                                 | Not split into separately scalable services                                       |
| Plain CSS frontend                              | Few dependencies                                                                  | Less reuse than a component library                                               |

## What I would do differently

- Add unit tests for every detector with edge cases (exactly at the threshold, just below, empty window), instead of
  relying on end-to-end runs.
- Label simulated fraud by when a pattern becomes detectable, not by event, so recall is not held down by design.
- Seed the simulator so a run can be repeated exactly.
- Validate rule configuration keys when a rule is saved, not when the first event arrives.
- Break the evaluation down by scenario and by rule, and find which rules cause the false alarms.
- Use or remove the unused `features` package.

## Roadmap

- **V2: fix the early-event misses.** Change how the simulator labels the early events of a pattern, or add a
  retrospective check, and report the effect on recall.
- **V2: use Strongroom as an input.** Consume Strongroom's transfer events as a source, so Argus watches real transfers
  from the sibling project.
- Shadow mode and replay of stored events against a new rule version.
- Second-person approval for rule changes.
- A tool to inspect and replay the dead-letter topic.
- Find and reduce the false alarms (target: below 1 percent of legitimate payments).
- Seeded simulation and per-scenario evaluation.
- Unit tests for the detectors and the engine.

## Author

**T.M. Abdul Rasheed** · backend-focused software engineer

GitHub: [
T.M.Abdul Rasheed](https://github.com/abdulrasheedtm-dev) · Email: abdulrasheedtm.dev@gmail.com

Argus is the third of three portfolio projects: EduNexus (a multi-tenant MERN system with roles), Strongroom (a banking
backend where money must not move twice) and Argus (real-time decisions and measurable detection quality).
