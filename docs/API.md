# Argus API reference

*Written from the controllers, DTO records, `SecurityConfig` and `GlobalExceptionHandler` of the final code (2026-12-16). 33 REST endpoints and one WebSocket channel. Behaviour marked **not tested** comes from reading the code and has no recorded test result.*

## Conventions

| Topic | Rule |
|---|---|
| Base URL | `http://localhost:8080` in local development |
| Format | JSON in and out (`Content-Type: application/json`) |
| Authentication | `Authorization: Bearer <accessToken>` on every endpoint except login, refresh and logout |
| Roles | `ADMIN`, `ANALYST`, `RULE_MANAGER`. The role is a claim in the access token |
| Lists | Query parameters `number` (page, starting at 0, default 0) and `size` (default 20). The response is a Spring `Page`: a `content` array plus paging fields (`totalElements`, `totalPages`, `number`, `size`; the frontend reads them either at the top level or inside a `page` object). The evaluation service rejects a negative `number`, a `size` of 0 or less, or a `size` above 100 with `400`; the other list services were not checked for the same rule |
| Timestamps | `LocalDateTime` values without a time zone, such as `2026-12-14T11:42:30.825`. Decision and transaction times are UTC. Run the JVM with `-Duser.timezone=UTC` so the others are UTC too |
| Amounts | Decimal numbers, at most 4 decimal places stored |
| Rate limits | None found in the code |
| CORS | One allowed origin (`FRONTEND_URL`), methods `GET POST PUT PATCH DELETE OPTIONS`, headers `Authorization` and `Content-Type`, no credentials |

### Error body

Every handled error has the same shape:

```json
{ "status": 400, "error": "Bad Request", "message": "Invalid case create request" }
```

| Status | When |
|---|---|
| 400 | `BadRequestException` (a failed check inside a service), any `IllegalArgumentException`, or a failed bean validation on a request body (`@NotBlank`, `@Email`, `@Pattern`; the message is `field:message` for the first failing field, for example `email:Email cant be null`) |
| 401 | Missing, invalid or expired access token (`"Authentication Failed"`); invalid credentials; invalid or expired refresh token |
| 403 | Signed in, but the role is not allowed (`"Insufficient Permission"`) |
| 400 | An unreadable request body: malformed JSON, a value that cannot be read (such as an empty `priority` where an enum is expected), or a check inside a request DTO's constructor that fails (for example a blank case title). `error` is `Malformed JSON`, `message` is `Invalid Data` |
| 405 | The route exists but not for that HTTP method (`error` is `Incorrect method`) |
| 404 | A rule, alert, case, decision, evaluation or user that does not exist (`error` is, for example, `Case Not Found`) |
| 409 | Duplicate user email, a database unique-key violation (error code 1062), or a `ConflictException` |
| 500 | `InternalServerException`, a database integrity error that is not a duplicate, and any other exception (`"An unexpected error occurred on our end "`) |
| 503 | `ServiceUnavailableException` (the simulator thread pool is full) |

**Validation failures.** Recorded in `docs/VERIFICATION.md` (P-03):
- A login with a blank email returns `400` with `{ "error": "Bad Request", "message": "email:Email cant be null", "status": 400 }`. Only the first failing field is reported.
- A `POST /api/cases/v1` with `{ "title": "", "description": "x", "priority": "HIGH" }` (blank title, valid priority) returns `400` with `{ "error": "Malformed JSON", "message": "Invalid Data", "status": 400 }`. Checks made inside a request DTO's constructor are wrapped by Jackson, so the client sees this generic message, not the specific one (the specific reason, for example `Invalid case create request`, is only in the server log). The same response is returned for an invalid enum value such as an empty `priority`.
- A `GET` on a route that only accepts `POST` returns `405` with `{ "error": "Incorrect method", "message": "Request method 'GET' is not supported", "status": 405 }`.

**Not tested:** an invalid enum value in a path (for example `/api/alerts/v1/status/FOO`) and an unknown route. There is no dedicated handler for those, so by reading the code they may still return `500`. A rule configuration with a missing key is found only when an event is evaluated.

## Access summary

| Who | May call |
|---|---|
| Anyone | `POST /api/auth/v1/login`, `/refresh`, `/logout`; the WebSocket handshake at `/ws` |
| Any signed-in user | `GET /api/decisions/v1/**`, `GET /api/rules/v1/**` |
| `ADMIN`, `ANALYST`, `RULE_MANAGER` | `GET` on alerts, cases, ground truth, evaluation runs |
| `ADMIN`, `ANALYST` | `PATCH` alert status, every non-`GET` call on cases, `POST` ground truth, `POST` evaluation run, everything under `/api/simulator/v1` |
| `ADMIN`, `RULE_MANAGER` | `POST`, `PUT`, `PATCH` on `/api/rules/v1/**` |
| `ADMIN` | everything under `/api/users/v1` |

## Authentication (`/api/auth/v1`)

| Method and path | Body | Success | Notes |
|---|---|---|---|
| `POST /login` | `{ "email", "password" }` (both required, valid email) | `200` `{ "email", "accessToken", "tokenType": "Bearer", "refreshToken" }` | Email is trimmed and lower-cased. A password longer than 72 bytes returns `400`. Wrong email, wrong password and a disabled account all return `401` with the same message |
| `POST /refresh` | `{ "refreshToken" }` | `200` `{ "accessToken" }` | `401` if the token is unknown, revoked, expired or the user is disabled. The refresh token is not rotated |
| `POST /logout` | `{ "refreshToken" }` | `204` | Revokes that refresh token |

The access token is an HS256 JWT with `sub` (user id), `role` and `iss`, valid for `ACCESS_TOKEN_EXPIRY` seconds. Refresh tokens last `REFRESH_TOKEN_EXPIRY` seconds and are stored only as a SHA-256 hash.

## Users (`/api/users/v1`) · `ADMIN`

| Method and path | Body | Success |
|---|---|---|
| `POST /user` | `{ "email", "password", "role" }`. Password: at least 8 characters with a digit, a lower-case letter, an upper-case letter and a special character. `role`: `ANALYST`, `RULE_MANAGER` or `ADMIN` | `201`, empty body. `409` if the email exists |

There is no endpoint to list, change or disable users. The first administrator is created at startup from `BOOTSTRAP_EMAIL` and `BOOTSTRAP_PASSWORD`.

## Decisions (`/api/decisions/v1`) · any signed-in user

Decisions are created only by the Kafka pipeline. There is no endpoint that creates one.

| Method and path | Response |
|---|---|
| `GET /` | `Page<Decision>` |
| `GET /{decisionId}/rule-results` | `Page<RuleResult>`; `404` if the decision does not exist |

```json
{
  "id": 1, "sourceSystem": "ARGUS_SIMULATOR", "transactionId": "74b25082-...",
  "senderId": "1095", "receiverId": "1097", "amount": 1542.0000,
  "riskScore": 80, "decision": "BLOCK",
  "decisionReasons": { "riskScore": 80, "reviewThreshold": 40, "blockThreshold": 70,
                       "triggeredRules": ["FLAGGED_RECIPIENT"], "highestSeverity": "CRITICAL" },
  "transactionTimestamp": "2026-12-11T19:39:23.780", "decisionTimestamp": "2026-12-11T19:39:24.163"
}
```

```json
{
  "decisionResultId": 7, "ruleVersionId": 7, "ruleCode": "FLAGGED_RECIPIENT", "ruleVersion": 1,
  "triggered": true, "contributionScore": 80,
  "evaluationDetails": { "ruleCode": "FLAGGED_RECIPIENT", "ruleVersion": 1, "triggered": true,
                         "severity": "CRITICAL", "evidence": { "flagged": true, "recipientId": 1097 } }
}
```

`decision` is `ALLOW`, `REVIEW` or `BLOCK`. A not-triggered rule has `severity: null` and `evidence: {}`.

## Alerts (`/api/alerts/v1`)

| Method and path | Roles | Body | Response |
|---|---|---|---|
| `GET /` | `ADMIN`, `ANALYST`, `RULE_MANAGER` | | `Page<Alert>` |
| `GET /{id}` | same | | `Alert`; `404` if missing |
| `GET /status/{status}` | same | | `Page<Alert>` filtered by `OPEN`, `INVESTIGATING` or `RESOLVED` |
| `PATCH /{id}/status` | `ADMIN`, `ANALYST` | `{ "status" }` | `200` `Alert` |

```json
{ "id": 1, "decisionId": 1, "severity": "CRITICAL", "status": "OPEN",
  "createdAt": "2026-12-11T19:39:24", "updatedAt": "2026-12-11T19:39:24" }
```

Alerts are created by the pipeline for every decision that is not `ALLOW` (one per decision). Severity is `LOW`, `MEDIUM`, `HIGH` or `CRITICAL`.

## Cases (`/api/cases/v1`)

`GET` calls: `ADMIN`, `ANALYST`, `RULE_MANAGER`. Every other call: `ADMIN`, `ANALYST`.

| Method and path | Body | Success |
|---|---|---|
| `POST /` | `{ "title" (max 255), "description", "priority" }` | `201` `Case` |
| `GET /` | | `Page<Case>` |
| `GET /{caseId}` | | `Case`; `404` if missing |
| `GET /{caseId}/details` | | `{ "response": Case, "alertResponses": [Alert], "caseEventResponses": [CaseEvent] }` |
| `PATCH /{caseId}/assignment` | `{ "id": <user id> }` | `200` `Case` |
| `PATCH /{caseId}/status` | `{ "status": "OPEN" \| "INVESTIGATING" \| "CLOSED" }` | `200` `Case` |
| `POST /{caseId}/alerts` | `{ "alertId" }` | `200` `CaseDetail`. An alert can be linked to one case only |
| `DELETE /{caseId}/alerts/{alertId}` | | `200` `CaseDetail` |
| `POST /{caseId}/notes` | `{ "notes" }` (not blank) | `200` `CaseEvent` |

```json
{ "id": 1, "caseReference": "...", "title": "...", "description": "...", "status": "OPEN",
  "priority": "HIGH", "assignedTo": null, "createdAt": "...", "updatedAt": "...", "closedAt": null }
```

```json
{ "eventId": 1, "actorId": 1, "eventType": "CASE_CREATED", "description": "...", "createdAt": "..." }
```

Event types: `CASE_CREATED`, `CASE_ASSIGNED`, `STATUS_CHANGED`, `ALERT_LINKED`, `ALERT_UNLINKED`, `INVESTIGATION_NOTE`, `CASE_CLOSED`. Case events are append-only.

## Rules (`/api/rules/v1`)

`GET` calls: any signed-in user. Changes: `ADMIN`, `RULE_MANAGER`. These request bodies are not annotated with `@Valid`; their checks are in the DTO constructors.

| Method and path | Body | Success |
|---|---|---|
| `POST /` | `{ "ruleCode", "ruleName", "description", "configuration": { ... } }` (all required; configuration must be a non-empty object) | `201`, an integer |
| `PUT /{ruleCode}/configuration` | `{ "configuration": { ... } }` (a non-empty JSON object) | `200`, the new version number. Creates a new immutable version and makes it active; the change applies from the next event |
| `PATCH /{ruleCode}/status` | `{ "enabled": true \| false }` | `200`, empty body. Setting the current state again does nothing |
| `GET /` | | `Page<Rule>` |
| `GET /versions` | | `Page<RuleVersion>` |

```json
{ "id": 1, "ruleCode": "VELOCITY_BURST", "ruleName": "...", "description": "...", "enabled": true,
  "activeVersion": 1, "createdAt": "...", "updatedAt": "..." }
```

```json
{ "id": 1, "ruleId": 1, "ruleCode": "VELOCITY_BURST",
  "configuration": { "windowSeconds": 60, "maxTransactions": 5, "score": 45, "severity": "HIGH" },
  "version": 1, "createdBy": 1, "createdAt": "..." }
```

A rule's keys are not validated when it is saved. A configuration with a missing or invalid key is found when an event is evaluated (**not tested**). Only rules whose `ruleCode` equals one of the seven detector names are evaluated; others are skipped with a warning. Configuration changes and status changes are written to the audit log.

## Ground truth (`/api/ground-truth/v1`)

| Method and path | Roles | Body | Success |
|---|---|---|---|
| `POST /` | `ADMIN`, `ANALYST` | `{ "decisionId", "actualOutcome": "FRAUD" \| "LEGITIMATE", "verificationSource" (max 255), "notes" (optional) }` | `201` `GroundTruth`. At most one record per decision (database unique key); the response to a second attempt was not checked |
| `GET /` | `ADMIN`, `ANALYST`, `RULE_MANAGER` | | `Page<GroundTruth>` |

```json
{ "id": 1, "decisionId": 1, "actualOutcome": "LEGITIMATE", "verifiedByUserId": 1,
  "verificationSource": "SIMULATOR", "notes": "Automated ground truth by ARGUS",
  "verifiedAt": "...", "createdAt": "..." }
```

The pipeline creates these records itself for simulator events, with source `SIMULATOR`.

## Evaluation (`/api/evaluation-runs/v1`)

| Method and path | Roles | Body | Success |
|---|---|---|---|
| `POST /` | `ADMIN`, `ANALYST` | `{ "runName" }` (not blank, max 100) | `201` `EvaluationRun` |
| `GET /{evalId}` | any of the three | | `EvaluationRun`; `404` if missing |
| `GET /` | same | | `Page<EvaluationRun>` newest first |
| `GET /status/{status}` | same | | `Page<EvaluationRun>` for `RUNNING`, `COMPLETED` or `FAILED` |

A run is computed immediately from all ground truth ever recorded and saved as `COMPLETED`. `REVIEW` and `BLOCK` count as flagged. Ratios are rounded to 4 decimals and are `null` when the denominator is 0.

```json
{ "id": 4, "runName": "Run 2026-12-14 12:57:17", "startedByUserId": 1, "totalEvaluated": 1348,
  "truePositives": 134, "trueNegatives": 1134, "falsePositives": 45, "falseNegatives": 35,
  "precisionScore": 0.7486, "recall": 0.7929, "falsePositiveRate": 0.0382, "falseNegativeRate": 0.2071,
  "startedAt": "...", "completedAt": "...", "status": "COMPLETED" }
```

## Simulator (`/api/simulator/v1`) · `ADMIN`, `ANALYST`

| Method and path | Body | Success |
|---|---|---|
| `POST /scenarios` | a scenario configuration with a `type` field (below) | `202`, empty body. `400` if the simulator is running, or the configuration is invalid (unknown account, duplicate ids, more than 100 events, a bad amount) |
| `POST /cancel` | | `200` |
| `GET /status` | | `200` one of `IDLE`, `RUNNING`, `COMPLETED`, `CANCELLED`, `FAILED` |

Only one scenario runs at a time. Every event of a scenario is labelled `FRAUD`.

| `type` | Fields |
|---|---|
| `VELOCITY_BURST` | `sourceAccountId`, `transactionCount`, `intervalBetweenTransactionsMs` |
| `FAN_OUT` | `sourceAccountId`, `recipientIds` (list) |
| `FAN_IN` | `sourceAccountIds` (list), `recipientId` |
| `STRUCTURING` | `sourceAccountId`, `recipientId`, `transactionCount`, `targetCumulativeAmount`, `scenarioWindowMs` |
| `NEW_PAYEE_HIGH_AMOUNT` | `sourceAccountId`, `newRecipientId`, `amount` |
| `ACCOUNT_TAKEOVER` | `accountId`, `deviceId`, `ipAddress`, `transactionAmount`, `transactionCount` |
| `FLAGGED_RECIPIENT` | `senderAccountId`, `flaggedRecipientId`, `amount` |

Accounts must come from the simulator registry (891 to 1090); flagged recipients from 1091 to 1100.

## Health

`GET /actuator/health`: the only exposed actuator endpoint, with details shown. Whether it needs a token was not checked.

## WebSocket

| Item | Value |
|---|---|
| Endpoint | `/ws` (STOMP over WebSocket; the handshake is public) |
| Connect | the `CONNECT` frame must carry `Authorization: Bearer <accessToken>`; a missing or invalid token is rejected |
| Subscribe | `/topic/decisions` (any authenticated user). `/user/queue/notifications` is also allowed but nothing is published to it. Any other message is denied |
| Origin | `FRONTEND_URL` |

One message is sent for every decision, after it is saved:

```json
{ "transactionId": "74b25082-...", "decisionId": 1, "decision": "BLOCK",
  "senderId": "1095", "receiverId": "1097", "amount": 1542.0000, "riskScore": 80,
  "triggeredRules": ["FLAGGED_RECIPIENT"], "timestamp": "2026-12-11T19:39:23.780" }
```

If publishing fails, the error is logged and the decision stays saved. The browser also loads decisions over REST, so a missed message does not lose data.

## Limitations

- Invalid enum values in a path and unknown routes have no dedicated handler and may return `500` (see above, not tested).
- No rate limiting, no account lockout, no user list or disable endpoint, and refresh tokens are not rotated.
- Rule configuration keys are checked only when an event is evaluated.
- Lists have no filters or sorting parameters except the status filters shown.
- The API is versioned in the path (`/v1`) but there is only one version.
