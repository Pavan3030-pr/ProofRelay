# Architecture

ProofRelay uses a modular monolith: a small maintenance team needs consistency of ownership, evidence and event history more than a distributed microservice topology.

## Runtime

Production: Browser → Vercel (React + TypeScript static build) → same-origin HTTPS rewrites for `/api/*`, `/login`, `/signup`, `/recover`, `/join`, `/logout` → Render (Spring Boot / Spring Security) → PostgreSQL. The primary public origin is https://proofrelay-mauve.vercel.app; https://proofrelay.onrender.com remains a backend endpoint and direct fallback. Vercel builds `frontend/` from `main`, with no database credentials in the frontend. The direct Render container also embeds the frontend assets for fallback and packaged browser tests. Local Nginx/Vite modes proxy API and session routes on the same origin.

| Module | Responsibility |
|---|---|
| identity | Accounts, BCrypt, form login, session fixation protection, operator and public tenant provisioning |
| organization | Tenant discovery, role checks, receiver roster and member administration |
| core | Pure immutable handover domain and state transitions |
| handover | Tenant-scoped draft and detail queries, transactional workflow, evidence revisions |
| web | Request tracing, API problem responses, throttling and health |

## Ownership state machine

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> OFFERED: sender attaches all evidence and offers
    OFFERED --> ACCEPTED: receiver accepts
    OFFERED --> RETURNED: receiver supplies correction reason
    RETURNED --> OFFERED: sender attaches fresh evidence and offers again
    DRAFT --> CANCELLED: sender cancels
    OFFERED --> CANCELLED: sender cancels
    RETURNED --> CANCELLED: sender cancels
    ACCEPTED --> [*]
    CANCELLED --> [*]
```

Owner = receiver only in ACCEPTED; otherwise sender. Domain mutations enforce role and state. The service loads the current record under tenant scope and transaction locks, verifies the supplied version and applies the same domain logic. The organization lock serializes draft creation, participant removal and transfer changes. PostgreSQL row locks and version increments prevent lost updates. The event and state change commit atomically. Transactional read snapshots prevent mismatched detail revisions.

## Data

V1 defines organizations, accounts and memberships. V2 defines records and requirements. V3 adds ordered requirements, record revision/updated time, cancellation, immutable evidence bytes and application-append-only event history. Existing draft rows receive a historical creation event. Evidence records retain their parent requirement and upload actor; the requirement points to a current revision. Return resets the current pointer without deleting old evidence. V4 adds a tenant/update-time register index. The paged register derives role-scoped queue totals and evidence completeness directly from PostgreSQL; a repeatable-read transaction keeps the count and page consistent.

## Security

Tenant membership checked for all operations, and record access limited to participants or tenant admin. Admin read access does not grant authority to accept another member's work. Inputs use parameterized SQL. Uploads are capped and renamed to safe download names; never rendered inline. SHA-256 recomputed on download validates stored bytes, not the meaning of the file. No secrets are stored in the repository. Accepted/cancelled records cannot be altered by workflow operations.

## Decisions

- Separate frontend and backend hosts, with one public browser origin: Vercel external rewrites keep cookies host-only, Secure, HttpOnly and SameSite=Lax; Spring CSRF protection stays enabled. Auth redirects are relative and sensitive responses are no-store. Existing Render-host cookies are not transferred to Vercel. No CORS relaxation or client-side database access is needed.
- PostgreSQL bytea for small capped evidence rather than a second paid storage service.
- No AI dependency: deterministic rules for responsibility transfer.
- Free demo hosting is not production capacity: cold starts, storage and compute limits, per-instance session/rate limiting, malware scanning and backups require review before customer production usage.

The unauthenticated guided preview is a client-only synthetic exercise. Its state is held in memory, no personal input is collected, no live mutation is sent, and its receipt is marked as a sample. The authenticated workflow remains the authoritative Java/PostgreSQL implementation.

Acceptance targets are stored as PostgreSQL timestamps with time zone and evaluated against server time; they never trigger ownership changes. A persisted account credential generation invalidates previously authenticated sessions after password changes, including across future app instances. Both schema additions are nullable/defaulted and non-destructive.

V6 adds temporary credential expiry, required password change and an organization-scoped recovery event table. Recovery updates the credential generation and account restrictions in the same transaction as the history event. Full-register exports reuse the register authorization and filter predicates, with a fixed row budget to prevent unbounded downloads.

V7 introduces immutable organization-owned evidence standards with ordered requirements, actor and archival metadata, and a tenant-composite foreign key from handover records. Creation and archival use the existing organization lock, so a draft either captures the full active standard or fails rather than using a concurrently archived version. The server copies requirements into the record in one transaction; archive cannot rewrite existing records. Site and work-context columns default to empty values for existing data.

Public registration is a single transaction: lock the singleton public signup budget row, create an isolated organization, account and ADMIN membership, then increment the successful-registration count. A uniqueness conflict rolls back all changes. Identity remains an unverified email identifier in this free demonstration; member access is assigned by each tenant administrator.
