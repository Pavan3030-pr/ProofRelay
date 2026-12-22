# ProofRelay

**Evidence-backed responsibility transfer for property maintenance and small operations teams.**

A completed task is not the same as an accepted handover. ProofRelay keeps responsibility with the current owner until a named receiver explicitly accepts the required evidence. This is a runnable KALNYX Build Challenge entry (KX-010), not an AI chatbot.

**Live application:** [proofrelay.onrender.com](https://proofrelay.onrender.com) · [Process health](https://proofrelay.onrender.com/api/health) · [Database readiness](https://proofrelay.onrender.com/api/ready)

The live workspace is access-controlled. Judges can try the [interactive public preview](https://proofrelay.onrender.com/#product-preview) using synthetic sample data without logging in. For the persisted workflow, use an entrant-provided account. Render free hosting sleeps after inactivity. If it is waking, allow up to two minutes and refresh the page; the persisted PostgreSQL data is retained. For judging, open the app before the walkthrough.

## Product workflow

1. An administrator provisions an organization and team members. If a member loses access, an administrator can issue a temporary password that expires after 24 hours; the member must replace it before accessing the workspace. Recovery events are recorded.
2. A sender creates a handover with a named receiver, optional acceptance target, site/asset and work context. Administrators publish reusable, immutable evidence standards; the server copies mandatory requirements into each handover and permits additional evidence requirements.
3. The sender attaches actual files. The server computes SHA-256 and stores immutable evidence revisions in PostgreSQL.
4. The sender offers the complete record; the original owner retains responsibility.
5. The receiver accepts responsibility or returns the record with a specific correction reason. Returning invalidates current proof but preserves revision history; the sender must attach fresh evidence before offering again.
6. Accepted transfers are locked; abandoned transfers can be cancelled by the sender without changing ownership. Acceptance deadlines flag overdue work without changing ownership; the register filters by deadline state. An activity history records actors and decisions. Search by site, standard, title or participant, and export the entire matching, authorized register as a spreadsheet-safe CSV (up to 5,000 records per export). Download a human-readable acceptance receipt with evidence fingerprints, ownership, and the recorded decision trail.

The public landing illustration and guided preview are explicitly synthetic; the signed-in register and evidence workflow use real persisted data. The preview does not create accounts, send files, or write production data.

## Product screenshots

The complete product redesign is captured below from the previous passing [real PostgreSQL browser acceptance run](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51065578868), using synthetic test accounts and records — not mockups. The [full screenshot and test report artifact](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51065578868/artifacts/17549198170) contains desktop, tablet, mobile and workflow states.

![ProofRelay redesigned landing page](docs/screenshots/redesign/landing.webp)

| Signed-in handover register | Evidence standards |
|---|---|
| ![Operational register](docs/screenshots/redesign/register.webp) | ![Evidence standards](docs/screenshots/redesign/standards.webp) |

| Accepted transfer and audit history | Sign-in |
|---|---|
| ![Accepted ownership transfer](docs/screenshots/redesign/accepted-transfer.webp) | ![ProofRelay sign-in](docs/screenshots/redesign/sign-in.webp) |

Explore additional authentic captures: [Interactive preview](docs/screenshots/redesign/interactive-preview.webp) · [Member directory](docs/screenshots/redesign/members.webp) · [Account security](docs/screenshots/redesign/account-security.webp) · [Mobile register](docs/screenshots/redesign/register-mobile.webp) · [Mobile preparation](docs/screenshots/redesign/prepare-mobile.webp) · [Mobile accepted transfer](docs/screenshots/redesign/accepted-mobile.webp) · [Mobile recovery dialog](docs/screenshots/redesign/recovery-mobile.webp).

**Latest release gates:** [30 backend tests](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51068473074) · [21 browser scenarios against the production Spring Boot package](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51068472907) · [Dependency checks](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51068472911). Exact deployed application source: [a3a9155](https://github.com/Pavan3030-pr/ProofRelay/commit/a3a9155bb6876ba13e31b1ea9eb12e8151c9e96e). [Latest browser screenshots and report](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51068472907/artifacts/17551975201) include the 320px layout and editor safeguards. See the [design system](docs/design-system.md) and [verification report](docs/verification.md).

## Architecture

```mermaid
flowchart LR
    B[Browser / React + TypeScript] -->|Same-origin HTTPS + session CSRF| S[Spring Boot Java 21]
    S --> A[Identity and tenant roles]
    S --> H[Handover orchestration]
    H --> D[Pure Java state machine]
    A --> P[(PostgreSQL / Flyway)]
    H --> P
    P --> E[Evidence bytes / SHA-256 / activity events]
```

- **Backend:** Java 21, Spring Boot, Spring JDBC, Spring Security, Flyway, PostgreSQL.
- **Frontend:** React 19, TypeScript, Vite; responsive operational register, personal action queues, evidence inspection and downloadable acceptance receipts.
- **Deployment:** root multi-stage Docker image packages frontend and backend on one origin. No paid AI or external model dependency.
- **Testing:** JUnit and PostgreSQL integration tests; real Playwright browser sessions on the packaged Spring Boot application and axe accessibility checks; GitHub Actions build, browser and dependency workflows. An eight-way concurrent CI sample measured p95 of 27 ms across 48 database register reads (240 fixtures, 180 visible), and 55 ms across 24 authenticated HTTP register reads. These are isolated CI measurements, not production throughput or SLA claims.

## Run locally

Requirements: Java 21 JDK, Maven 3.9+, Node.js 22+, PostgreSQL 16 (or Docker Compose). Never commit credentials.

### Docker Compose (development)

Set environment variables before the first startup (use a strong unique password of at least 12 characters):

```bash
export DATABASE_PASSWORD='<local database password>'
export PROOFRELAY_BOOTSTRAP_ENABLED=true
export PROOFRELAY_BOOTSTRAP_ORGANIZATION='Example Maintenance'
export PROOFRELAY_BOOTSTRAP_EMAIL='admin@example.test'
export PROOFRELAY_BOOTSTRAP_PASSWORD='<unique administrator password>'
docker compose -f infrastructure/compose.yml up --build
```

Open http://localhost:8080. Sign in and create a technician account in Member directory. Members can change their own password in Account security; previous sessions are revoked on their next request. Administrators can recover the access of eligible non-admin members from Member directory after confirming their own password. After initial provisioning, disable bootstrap and remove its password from the environment. Bootstrap is idempotent for the same exact account, organization and password; conflicting settings fail closed.

### Local processes

Start a PostgreSQL instance with database and user `proofrelay`. Set `DATABASE_URL` (JDBC), `DATABASE_USER`, `DATABASE_PASSWORD`, and bootstrap variables for the first startup.

```bash
cd backend
SESSION_COOKIE_SECURE=false mvn spring-boot:run
# Separate terminal:
cd frontend
npm ci
npm run dev
```

Visit http://localhost:5173. In production keep secure session cookies and use TLS.

## Verification

```bash
cd backend
RUN_DB_TESTS=true mvn verify
cd ../frontend
npm ci
npm run build
npx playwright install --with-deps chromium
npm run test:e2e
```

Browser tests expect the dedicated synthetic test organization and accounts configured by [browser CI](.github/workflows/browser.yml), not a production database. Never run them against an actual tenant.

- [Verification evidence and CI results](docs/verification.md)
- [API contract](docs/api.md)
- [Architecture and data model](docs/architecture.md)
- [Security and limitations](SECURITY.md)
- [Two-minute demo and code ownership guide](docs/demo.md)

## Scope and honest limitations

This is a focused operational MVP, not an enterprise SLA service. No external notifications, public signup, email-based self-service password recovery, mobile app, multi-region HA, external malware scanning or compliance certification. Evidence files are restricted by filename and size, stored as opaque bytes, and served only as authenticated downloads. SHA-256 confirms byte integrity, not factual correctness; receivers must review evidence. The history is append-only through app APIs, not a cryptographically tamper-proof ledger against database administrators. Each file is limited to 1 MiB, 60 revisions per handover, and 100 MiB total evidence per organization. The authenticated register searches and pages the full authorized record set; the original list endpoint remains capped at 100 for compatibility. Free hosts can cold-start and may have quotas; review before real production usage.
