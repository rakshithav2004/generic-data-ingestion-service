# Generic Data Ingestion Service

A config-driven service that pulls data from arbitrary REST APIs and persists it,
without being written for any one source. Adding a new source is a YAML block,
not a code change.

## How to run

```bash
docker-compose up --build
```

This starts Postgres and the app on `http://localhost:8080`. Optionally set
`GITHUB_TOKEN` in your shell first to avoid GitHub's 60 req/hr unauthenticated
limit (not required for the demo — it works either way).

**Trigger ingestion:**
```bash
curl -X POST http://localhost:8080/api/ingest/fakestore
curl -X POST http://localhost:8080/api/ingest/github-issues
```

**List configured sources:**
```bash
curl http://localhost:8080/api/ingest/sources
```

**Inspect what was stored:**
```bash
curl http://localhost:8080/api/ingest/records/fakestore
curl http://localhost:8080/api/ingest/records/github-issues
```

Run again — records with the same external id are updated in place rather
than duplicated (see Idempotency below).

## The two demo APIs

| | fakestoreapi.com/products | api.github.com (issues) |
|---|---|---|
| Auth | none | Bearer token, optional |
| Pagination | none (single array response) | HTTP `Link` header, `rel="next"` |
| Response shape | bare JSON array | bare JSON array, pagination metadata lives in headers, not the body |

These were chosen specifically because they differ in both dimensions the
exercise calls out, to demonstrate the ingestion engine isn't secretly
tailored to one shape of response.

## Architecture

```
application.yml (SourceDefinition per source: baseUrl, authType, paginationType, dataPath, idPath)
        │
        ▼
ApiClient          - builds the request, applies auth, walks pagination,
                      retries transient failures, extracts records via JsonPath
        │  List<String> (one JSON string per record)
        ▼
IngestionService   - for each record, extracts an external id via JsonPath
                      and upserts into storage
        │
        ▼
IngestedRecordRepository / IngestedRecord (JPA)
```

Three things make this generic rather than per-source:

1. **Auth and pagination are strategies selected by an enum, not branches
   tied to a source name.** `AuthType` (NONE / API_KEY_HEADER /
   API_KEY_QUERY / BEARER) and `PaginationType` (NONE / PAGE_NUMBER /
   LINK_HEADER) are read from config. A new auth or pagination *style* is a
   new enum case in `ApiClient`; a new *source* using an existing style is
   pure config.
2. **Records are extracted with JsonPath, not a typed DTO.** `dataPath`
   locates the array of records in a response body of any shape (`$`, or
   `$.data.items`, etc.); `idPath` locates the natural key inside a single
   record. This is what lets fakestoreapi's flat array and GitHub's flat
   array-with-header-pagination go through the exact same pipeline.
3. **Storage is schema-agnostic.** Records are stored as `(source_id,
   external_id, raw_json_payload, fetched_at)`. No table-per-source, no
   column mapping to write per API. A downstream consumer (or a future S3
   sink) reads the same JSON that was fetched.

### Extending the destination beyond a database

`IngestionService` currently calls `repository.save(...)` directly. To add
S3 (or any other sink) without touching the ingestion/pagination/auth logic,
I'd extract a `RecordSink` interface:

```java
public interface RecordSink {
    void write(String sourceId, String externalId, String payloadJson);
}
```

with `JpaRecordSink` and `S3RecordSink` implementations, and let
`IngestionService` write to a `List<RecordSink>` (or pick one per source via
config). I didn't build this speculative interface in the time available,
but the current design already isolates *where data comes from* from *what
happens to it*, so this is a small, additive change, not a rewrite.

## Idempotency

Records are upserted on `(source_id, external_id)`. Re-running ingestion for
a source updates existing rows rather than duplicating them. If a source
doesn't expose a stable id at `idPath`, the record falls back to a random id
— which means re-ingestion would duplicate that record. This is a known gap
for id-less sources (flagged below, not hidden).

## Tradeoffs and assumptions (given the assignment timeline)

- **GET only.** Most public data APIs are read-only for ingestion purposes;
  POST/webhook-based sources aren't handled.
- **Sequential, synchronous ingestion**, triggered by an HTTP call, not a
  scheduler or queue. Fine for a demo; a production system would run this
  as a scheduled/event-driven job per source with backpressure, not an
  API-triggered blocking call.
- **Retry is a fixed 3 attempts with linear backoff** on 429/5xx. No circuit
  breaker, no dead-letter handling for permanently-failing pages.
- **`maxPages` is a safety cap**, not a "fetch everything" guarantee — real
  production ingestion of a large source needs cursoring/checkpointing
  across runs, not a fixed page cap per invocation.
- **No schema validation** of incoming records beyond "JsonPath found
  something." A malformed record from a misbehaving API would still be
  stored as-is.
- **Secrets via environment variables**, referenced by name from config
  (`authValueEnv`), never written into YAML. A real deployment would use a
  secrets manager instead.
- **`ddl-auto: update`** for speed of setup; a real system uses versioned
  migrations (Flyway/Liquibase).

## What I'd do with more time

- Extract the `RecordSink` interface described above and add an S3 sink.
- Move ingestion off the request thread: scheduled polling per source with
  cursor/checkpoint persistence (last successful page/cursor per source),
  so a run can resume instead of restarting from page 1.
- Per-source rate limiting (token bucket) instead of only reactive
  backoff on 429.
- Structured validation of extracted records (e.g. required fields) before
  persisting, with a dead-letter table for rows that fail extraction.
- Integration tests against WireMock stubs of paginated/authenticated APIs,
  and a contract test per `PaginationType`/`AuthType` combination.
- Metrics (records fetched/inserted/updated/failed per run) and a
  `/api/ingest/{sourceId}` response that's async with a job id, rather than
  blocking the HTTP request for however long ingestion takes.
- OAuth2 client-credentials as a third auth strategy, and cursor-in-body
  pagination (e.g. Stripe-style) as a third pagination strategy.

## AI tool usage note

I used Claude to scaffold this project (class structure, boilerplate,
first drafts of the pagination/retry logic). One place it got something
wrong: the first draft used `spring.jpa.hibernate.ddl-auto: create`, which
drops and recreates all tables on every application restart — fine for a
first local run, but it would silently destroy ingested data on redeploy,
which is exactly the kind of "realities of a live system" this exercise
asks about. I caught it by rereading the generated `application.yml` against
what actually happens on restart, and changed it to `update` (and noted
above that a real system should use migrations instead of either). I
reviewed and adjusted the auth/pagination code by hand rather than taking
it as-is — in particular, the GitHub `Bearer` auth handling needed a guard
so that an unset `GITHUB_TOKEN` results in a fully unauthenticated request
rather than a broken `Authorization: Bearer null` header.

## 👩‍💻 Author

**Rakshitha Bai V**
Software Engineer | Java • Spring Boot • REST APIs • Microservices

If you found this project useful or interesting, feel free to explore the repository and connect with me.

---

## 🙏 Thank You

Thank you for visiting this project!
I appreciate your time and interest in exploring the **Generic Data Ingestion Service**.
