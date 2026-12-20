# Verification record

*Only results that were recorded or observed are listed. Updated 2026-12-18. Checks that were not run are listed under "What was not tested or not recorded". Nothing here has been rounded up.*

**Environment (as of 2026-12-16).** Windows; Java 21 with `-Duser.timezone=UTC`; Spring Boot 4.1.2; MySQL 8.0.44 (local); Redis 8.0.5 and Kafka 4.3.1 (Docker); Node.js 24.18.0; one backend instance, one consumer thread. Earlier results (2026-12-11 to 2026-12-15) were taken on the same machine; the exact versions at those dates were not recorded.

**How to read the "evidence" column.** *Data* means output saved from the running system (for example MySQL rows). *Reported* means the outcome was observed and noted, but no output was saved. *What failing looks like* says what a failed check would have shown, so a result cannot pass by accident.

## A. Pipeline and decisions

| ID | What was checked | Expected | Result | Date | Evidence | What failing looks like |
|---|---|---|---|---|---|---|
| A-01 | A payment to a flagged recipient is blocked, with one result row per rule | Decision `BLOCK`, score 80, only `FLAGGED_RECIPIENT` triggered, 7 `decision_rule_results` rows per decision | Passed. Six decisions (recipients 1092, 1094, 1096 and 1097): `BLOCK`, score 80, `decisionReasons.triggeredRules = ["FLAGGED_RECIPIENT"]`, 7 rule rows each, evidence `{"flagged": true, "recipientId": ...}` | 2026-12-11 | Data | `ALLOW`, a different score, no rule rows, or the row in the dead-letter topic |
| A-02 | Normal (ALLOW) transactions are decided and saved | A decision row for each normal payment | Failed on 2026-12-11 (every ALLOW decision threw `Invalid value` in the alert-severity logic and went to the dead-letter topic). Fixed. Passed afterwards: see A-03 | 2026-12-11 | Data (the six BLOCK rows were the only decisions that landed) | Only flagged payments appear in `decisions`; messages pile up in `ARGUS_TRANSACTION_EVENTS.DLT` |
| A-03 | The pipeline runs without errors and nothing reaches the dead-letter topic | No errors in the log, no new messages in the `.DLT` topic | Passed | 2026-12-12 | Reported | Errors in the log, or messages in the `.DLT` topic |
| A-04 | The final test set (flagged-recipient scenario: 202 and status `COMPLETED`, `BLOCK` with score 80, one `CRITICAL` alert, live message, empty dead-letter topic, ground-truth row, evaluation run, scenario can be started again) | All eight outcomes | Reported as passed. Individual outputs were not saved | 2026-12-12 | Reported | Any one of the eight outcomes missing |
| A-05 | A continuous run of normal traffic plus scenarios started from the interface | No errors, nothing in the dead-letter topic | Passed, about two hours | 2026-12-14 | Reported | Errors in the log, or dead-letter messages |

## B. Evaluation (precision and recall)

Method: `POST /api/evaluation-runs/v1` counts all ground truth recorded so far. `REVIEW` and `BLOCK` count as flagged. Runs B-02 to B-10 are cumulative: the data was not cleared between them.

| ID | Run | Evaluated | TP | TN | FP | FN | Precision | Recall | FP rate | FN rate | Date |
|---|---|---|---|---|---|---|---|---|---|---|---|
| B-01 | "First fraud check of flagged recipient" (before the data was cleared) | 394 | 2 | 381 | 11 | 0 | 0.1538 | 1.0000 | 0.0281 | 0.0000 | 2026-12-12 |
| B-02 | Run 2026-12-14 11:42:30 | 326 | 21 | 290 | 10 | 5 | 0.6774 | 0.8077 | 0.0333 | 0.1923 | 2026-12-14 |
| B-03 | Run 2026-12-14 11:56:36 | 548 | 69 | 445 | 15 | 19 | 0.8214 | 0.7841 | 0.0326 | 0.2159 | 2026-12-14 |
| B-04 | Run 2026-12-14 12:24:24 | 909 | 101 | 755 | 30 | 23 | 0.7710 | 0.8145 | 0.0382 | 0.1855 | 2026-12-14 |
| B-05 | Run 2026-12-14 12:57:17 | 1,348 | 134 | 1,134 | 45 | 35 | 0.7486 | 0.7929 | 0.0382 | 0.2071 | 2026-12-14 |
| B-06 | Run 2026-12-14 17:51:28 | 1,705 | 175 | 1,427 | 55 | 48 | 0.7609 | 0.7848 | 0.0371 | 0.2152 | 2026-12-14 |
| B-07 | Run 2026-12-15 08:10:34 | 2,165 | 179 | 1,856 | 78 | 52 | 0.6965 | 0.7749 | 0.0403 | 0.2251 | 2026-12-15 |
| B-08 | Run 2026-12-16 09:13:28 | 2,481 | 275 | 2,071 | 79 | 56 | 0.7768 | 0.8308 | 0.0367 | 0.1692 | 2026-12-16 |
| B-09 | Run 2026-12-18 09:00:22 | 3,461 | 380 | 2,936 | 82 | 63 | 0.8225 | 0.8578 | 0.0272 | 0.1422 | 2026-12-18 |
| B-10 | Run 2026-12-18 17:13:17 (shown on the Proof page: "388 of 456 caught") | 3,779 | 388 | 3,238 | 85 | 68 | 0.8203 | 0.8509 | 0.0256 | 0.1491 | 2026-12-18 |

Evidence: data (the run record and MySQL `eval_runs` rows). The arithmetic of B-01 to B-05 was re-checked on 2026-12-15 from these numbers, and B-06 to B-10 on 2026-12-18 (for B-10: 388 + 3,238 + 85 + 68 = 3,779, which is the "3779 decisions with known outcomes" the Proof page shows, and 388 / 473 = 0.8203, 388 / 456 = 0.8509 and 85 / 3,323 = 0.0256, matching the 82.0 percent, 85.1 percent and 2.56 percent on screen): in every run TP + TN + FP + FN equals the evaluated total, and each ratio matches its counts (for example run 4: 134 / (134 + 45) = 0.7486 and 134 / (134 + 35) = 0.7929). A failing result would be counts that do not add up, a ratio that does not match its counts, or all zeros (the state before the evaluation fix).

**Design targets on the Proof page** (from the project's design): recall of at least 85 percent and false alarms below 1 percent. B-10 meets the first (85.1 percent) and does not meet the second (2.56 percent). The cause of the false alarms has not been analysed.

How to read them: the data is synthetic and the fraud is generated by the same author who wrote the rules. The numbers show that the system and the tuning loop work, not how accurate Argus would be on real payments. The author's explanation of the missed fraud: the first events of a velocity, fan-in or fan-out scenario are labelled fraud, but the detectors only fire once the threshold is reached (planned for V2). The code suggests structuring and account takeover behave the same way; this has not been measured per scenario.

## C. Latency and burst (2026-12-16)

One backend instance, one consumer thread, normal traffic one payment every 10 to 20 seconds. Latency is `decision_timestamp` minus `transaction_timestamp` from the `decisions` table (both UTC). Evidence: data.

| ID | What was measured | Result |
|---|---|---|
| C-01 | Normal traffic: median and 95th percentile | 275 ms and 928 ms |
| C-02 | A 100-event velocity burst with 50 ms between events: first to last saved decision | 21.5 seconds (100 decisions, about 4.7 per second). Events were published in about 5 seconds, so the rest queued in Kafka |
| C-03 | The window around that burst (110 decisions: the burst plus normal traffic): average and maximum; median and 95th percentile | average 805.8 ms and maximum 17,613 ms; median 563 ms and 95th percentile 15,262 ms. The exact length of the window was not recorded |

These are single-machine measurements on synthetic traffic and are not a throughput claim for any other setup. Not measured: sustained load beyond one 100-event burst, several consumer threads, memory use.

## D. Interface

| ID | What was checked | Result | Date | Evidence |
|---|---|---|---|---|
| D-01 | The live stream connects to the backend after the WebSocket fix (`csrfChannelInterceptor` bean and `@Order` on `WebSocketConfig`) | Passed | 2026-12-12 | Reported |
| D-02 | Every page and the simulator work against the backend | Passed | 2026-12-14 | Reported |
| D-03 | The stream, pin and release, graphs, users page and simulator work after the latest frontend fixes | Passed | 2026-12-15 | Reported |

A failing result would be a blank stream (no decisions arriving after a scenario), a page that shows an error banner, or a scenario that cannot be started.

## E. Configuration and environment

| ID | What was checked | Result | Date | Evidence |
|---|---|---|---|---|
| E-01 | All stored times are consistent once the JVM runs with `-Duser.timezone=UTC` | Passed | 2026-12-16 | Reported |
| E-02 | The backend starts and runs after removing the misplaced `properties` block from `application.yml` | Passed | 2026-12-16 | Reported |

## Defects found by testing and fixed

| # | Defect | Effect | Fixed by |
|---|---|---|---|
| 1 | Seeded rule configurations were stored one level too deep | Detectors saw no keys, so every event ended in the dead-letter topic | Seeding the plain configuration map |
| 2 | `DecisionEngine` threw `Invalid value` when no rule triggered | Every ALLOW decision failed; only flagged ones were saved | Returning no alert severity for ALLOW |
| 3 | Evaluation compared the wrong enum type, mixed up operator precedence and overwrote counts | Metrics would have been zero or wrong | Counting each row once into the right bucket |
| 4 | The simulator state was never reset | A second scenario could not start | Resetting the state before a start |
| 5 | WebSocket stream would not connect | No live decisions in the browser | `csrfChannelInterceptor` bean and `@Order` on `WebSocketConfig` |
| 6 | Normal traffic could pay flagged recipients | Legitimate-labelled payments were flagged, inflating false positives | Keeping flagged ids outside the normal account pool |
| 7 | A duplicate record in Redis silently dropped the decision on retry | A decision could be lost without a trace | Logging and continuing, because saving a decision is idempotent |
| 8 | No handler for failed request validation, malformed JSON or a wrong HTTP method (found by check P-03) | Such requests fell to the catch-all handler and returned `500` | Added handlers: `400` with `field:message`, `400 Malformed JSON`, and `405` |

## F. Checks run before the tag (reported 2026-12-16)

All results below were observed and noted. Where a status code or response body is shown, it was copied from the actual response.

| ID | Check | Result |
|---|---|---|
| P-01 | Role walk-through in the interface | `ADMIN`: everything. `ANALYST`: everything except changing rules (can read them). `RULE_MANAGER`: can change and update rules, and read everything else, but cannot do the other actions |
| P-02 | API calls with no token and with the wrong role | No token: `401` `{ "error": "Unauthorized", "message": "Authentication Failed", "status": 401 }`. `RULE_MANAGER` starting a scenario: `403` `{ "error": "Forbidden", "message": "Insufficient Permission", "status": 403 }`. Calls with an allowed role succeeded. A full endpoint-by-endpoint table for each role was not recorded |
| P-03 | Failed request validation, malformed JSON and a wrong method | Blank email on login: `400` `{ "error": "Bad Request", "message": "email:Email cant be null", "status": 400 }`. `POST /api/cases/v1` with `{ "title": "", "description": "x", "priority": "HIGH" }` (blank title, valid priority): `400` `{ "error": "Malformed JSON", "message": "Invalid Data", "status": 400 }`; the log shows the real cause (`BadRequestException: Invalid case create request`, wrapped by Jackson), so the specific message is not returned to the client. The same body with `"priority": ""` also returns `400 Malformed JSON`. A `GET` on a route that does not accept it: `405` `{ "error": "Incorrect method", ... }`. Before these handlers existed the cases returned `500` (defect 8) |
| P-04 | Change a rule's configuration, then publish one event | Passed: a new `rule_versions` row exists, and the new decision's rule result points at the new version |
| P-05 | Disable a rule, publish one event | Passed: the decision has one fewer rule result row |
| P-06 | Publish a malformed event to the topic | The event reached the dead-letter topic and the application kept running. Whether a decision was saved was not stated (none expected) |
| P-07 | Stop Redis for about one minute during normal traffic and a scenario, then start it | While Redis was stopped the simulator kept publishing, the log showed `Connection closed prematurely` and one error saying it could not connect to Redis, the application stayed up, and **no decisions appeared** (the Watch page stayed empty). After Redis started the log showed `Reconnected to localhost/<unresolved>:6379`, and **every event published during the outage was processed** and appeared in the interface. The mechanism was not investigated. Outages longer than about one minute were not tested |
| P-08 | Stop Kafka for about one minute, start it, run a scenario | Passed: the scenario completed and decisions appeared |
| P-09 | `mvn test` on the release code | Passed on 2026-12-17: 1 test run, 0 failures, 0 errors; `BUILD SUCCESS` in 28.7 s (the test itself 20.45 s). This test only checks that the Spring context starts |
| P-10 | Clear the data, run each scenario twice, run an evaluation | Reported as repeated several times with consistent results. The latest large data set was kept for the demo, not cleared; an evaluation on it is B-10 above (2026-12-18). No per-scenario count of missed fraud was made |

What failing would have looked like: P-01 and P-02, an action available to a role that should not have it (or `200` with no token); P-04, a decision pointing at the old version; P-05, seven rule rows after disabling a rule; P-06, a decision saved for a malformed event or the application stopping; P-07 and P-08, the application stopping, decisions not resuming, or the scenario failing.

## G. Repository checks before the release tag (2026-12-17 and 2026-12-18)

| Check | Result |
|---|---|
| `mvn clean test` | Passed on 2026-12-17, and again on 2026-12-18 after setting the `pom.xml` version to `1.0.0`: 1 test, 0 failures, 0 errors, `BUILD SUCCESS` (22.27 s for the test, about 1 minute in total) |
| Frontend `npm run typecheck` and `npm run build` | Passed on 2026-12-17. Vite 5.4.21 transformed 82 modules; bundle `index-*.js` 279.62 kB (87.59 kB gzip), `index-*.css` 16.67 kB |
| Tracked environment files | Only `.env.example` and `argus-frontend/.env.example`. No commit ever touched a real `.env` |
| Search of the Git history for the real JWT key and database password | No match |
| Search for secrets written as string literals (secret, password, token or key names) | No match |
| Search for long base64-like strings | Only `integrity` hashes in `argus-frontend/package-lock.json`, and two long Java identifiers in `GlobalExceptionHandler.java` and `WebSocketSecurityConfig.java` |
| Author identities in the history | Two display names (`Rasheed`, `T.M.Abdul Rasheed`) with the same GitHub no-reply address |
| Repository size | 94.79 KiB of loose objects plus 180.30 KiB packed. No `node_modules`, `target/`, Kafka data, IDE folders or logs are tracked. The largest files are source files and `package-lock.json` |
| Project files | `HELP.md` deleted; `.mvn/wrapper/maven-wrapper.properties` tracked; `LICENSE` present |
| `docker pull redis:8.0.5-alpine` and `docker pull apache/kafka:4.3.1` | Both succeeded. The Kafka 4.3.1 digest begins `77e3df905404`, the same as the image ID of the `apache/kafka:latest` the project ran on |
| `docker compose config` from the repository root | Printed without warnings, with the pinned images `apache/kafka:4.3.1` and `redis:8.0.5-alpine` |
| **Clean clone** into an empty folder with a new empty database, following the README | The backend started on the first try (Flyway created the schema and applied migration 1), the first administrator signed in, and Watch showed a decision after the first normal payment. The first evaluation run covered 19 labelled decisions: TP 4, TN 11, FP 0, FN 4, precision 1.0000, recall 0.5000, false positive rate 0.0000, false negative rate 0.5000 |
| README commands in the clean clone | All worked. The environment variables must be loaded in the same PowerShell window that starts the backend (the README now says so) |
| Time zone in the clean clone | That run started without `-Duser.timezone=UTC`. The evaluation run was named `Run 2026-12-18 16:47:05` (UTC) but stored with the start time `22:17:06` (local time), a gap of 5 hours 30 minutes. This is why the README requires the flag |

## What was not tested or not recorded

- Every endpoint for every role through the API (only a sample is recorded).
- An invalid enum value in a path and an unknown route (no dedicated handler; they may return `500`).
- Restart while labelled events are in flight (labels are held in memory).
- A rule configuration with a missing or invalid key.
- Several consumer threads or instances, and sustained load beyond one 100-event burst.
- A per-scenario count of missed fraud, which would confirm the early-event explanation.
- Which rules fire on legitimate payments (the cause of the 2.56 percent false alarm rate).
- Frontend automated tests (there are none).
- Shadow mode, maker-checker approval and replay: not implemented.
