# ProofRelay

**Evidence-backed responsibility transfer for property maintenance and small operations teams.**

A completed task is not the same as an accepted handover. ProofRelay keeps responsibility with the current owner until a named receiver explicitly accepts the required evidence. This is a runnable KALNYX Build Challenge entry (KX-010), not an AI chatbot.

**Live application:** [proofrelay.onrender.com](https://proofrelay.onrender.com) · [Process health](https://proofrelay.onrender.com/api/health) · [Database readiness](https://proofrelay.onrender.com/api/ready)

The live workspace is access-controlled. Judges can try the [interactive public preview](https://proofrelay.onrender.com/#product-preview) using synthetic sample data without logging in. For the persisted workflow, [create your own workspace](https://proofrelay.onrender.com/signup), sign in, add a teammate from the Member directory, and prepare your first handover. Self-service registration creates an isolated organization with its own administrator; it never joins an existing team. Render free hosting sleeps after inactivity. If it is waking, allow up to two minutes and refresh the page; the persisted PostgreSQL data is retained. For judging, open the app before the walkthrough.

## Product workflow

1. A new workspace administrator can register directly from the landing or sign-in page; existing teams still use administrator-provisioned member accounts. Start by adding a teammate from the empty-state onboarding guide. If a member loses access, an administrator can issue a temporary password that expires after 24 hours; the member must replace it before accessing the workspace. Recovery events are recorded.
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

| Account creation | New workspace onboarding |
|---|---|
| ![Create a workspace](docs/screenshots/redesign/signup-desktop.webp) | ![New administrator onboarding](docs/screenshots/redesign/new-workspace.webp) |

[Signup at 320px](docs/screenshots/redesign/signup-320.webp) · [Latest production-package screenshots and report](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51213150950/artifacts/17612960978)

**Latest application release gates:** [34 backend tests](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51213150939) · [22 packaged browser scenarios](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51213150950) · [Dependency checks](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51213151065). Exact deployed source: [dec154f](https://github.com/Pavan3030-pr/ProofRelay/commit/dec154f1581b8bfc14f05035b5f30b8da73cedf6). **Repeat CI gate:** [22 browser tests across independent core and identity suites](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51214834693) · [Foundation CI](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51214834635) · [Dependency security](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51214834778). All passed; production login rate limits are unchanged.

**Production smoke:** [Live synthetic production smoke](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51214212692) verified a newly registered administrator, teammate setup, corrected evidence, accepted record, byte-for-byte download, receipt and fresh sign-in. See the [design system](docs/design-system.md) and [verification report](docs/verification.md).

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
- **Testing:** JUnit and PostgreSQL integration tests; real Playwright browser sessions on the packaged Spring Boot application and axe accessibility checks; GitHub Actions build, browser and dependency workflows. An eight-way concurrent CI sample measured p95 of 31 ms across 48 database register reads (240 fixtures, 180 visible), and 56 ms across 24 authenticated HTTP register reads. These are isolated CI measurements, not production throughput or SLA claims.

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

Open http://localhost:8080. Sign in using the bootstrap account or create a separate new workspace at /signup. Add a technician account in Member directory. Members can change their own password in Account security; previous sessions are revoked on their next request. Administrators can recover the access of eligible non-admin members from Member directory after confirming their own password. After initial provisioning, disable bootstrap and remove its password from the environment. Bootstrap is idempotent for the same exact account, organization and password; conflicting settings fail closed.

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

This is a focused operational MVP, not an enterprise SLA service. No external notifications, email verification or email-based self-service password recovery, mobile app, multi-region HA, external malware scanning or compliance certification. Evidence files are restricted by filename and size, stored as opaque bytes, and served only as authenticated downloads. SHA-256 confirms byte integrity, not factual correctness; receivers must review evidence. The history is append-only through app APIs, not a cryptographically tamper-proof ledger against database administrators. Each file is limited to 1 MiB, 60 revisions per handover, and 100 MiB total evidence per organization. The authenticated register searches and pages the full authorized record set; the original list endpoint remains capped at 100 for compatibility. The demo permits 30 total successful public workspace registrations by default (configure `PROOFRELAY_SIGNUP_MAX_WORKSPACES`, set 0 to disable), with a five-attempt-per-minute per-remote-address registration limit. A public signup is not proof of control of the entered email address, and no self-service recovery for a lost administrator password is available. Use only non-confidential demonstration data. Free hosts can cold-start and may have quotas; review before real production usage.
