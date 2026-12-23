# ProofRelay

**Evidence-backed responsibility transfer for property maintenance and small operations teams.**

A completed task is not the same as an accepted handover. ProofRelay keeps responsibility with the current owner until a named receiver explicitly accepts the required evidence. This is a runnable KALNYX Build Challenge entry (KX-010), not an AI chatbot.

**Live application (Vercel):** [proofrelay-mauve.vercel.app](https://proofrelay-mauve.vercel.app) · **Backend (Render):** [Process health](https://proofrelay.onrender.com/api/health) · [Database readiness](https://proofrelay.onrender.com/api/ready) · [Direct fallback](https://proofrelay.onrender.com)

The live workspace is access-controlled. Judges can try the [interactive public preview](https://proofrelay-mauve.vercel.app/#product-preview) using synthetic sample data without logging in. For the persisted workflow, [create your own workspace](https://proofrelay-mauve.vercel.app/signup), sign in, invite a teammate from the Member directory, and prepare your first handover. Self-service registration creates an isolated organization with its own administrator; it never joins an existing team. The Vercel frontend is statically hosted; the free Render backend can sleep after inactivity. If it is waking, allow up to two minutes and refresh the page; the persisted PostgreSQL data is retained. For judging, open the app before the walkthrough.

## Product workflow

1. A new workspace administrator can register directly from the landing or sign-in page; existing teams can use single-use, 48-hour invitations so teammates choose their own passwords. Share invitation details privately. In Account security, generate and privately store a one-time recovery code. An eligible member may alternatively receive a temporary password from an administrator; administrator-assisted recovery events are recorded.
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

**Latest application release gates:** [39 backend tests](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51217771166) · [24 packaged browser scenarios](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51217771112) · [Dependency checks](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51217771171). All passed, including account recovery and private teammate onboarding. The split-host update passed [40 backend tests and the frontend build](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51305449149) plus [dependency checks](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51305449099). Live Render deployment `dep-dclprbbl550s73bj0mi0` runs [0d53f0a](https://github.com/Pavan3030-pr/ProofRelay/commit/0d53f0aa3af62cad8e1bfef33e2460cd59ad81be).

**Account lifecycle screenshots:** [Actual browser screenshots and passing recovery/invitation report](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51217771112/artifacts/17614352541), including the updated member directory, mobile join, recovery and account security screens.

**Production smoke (Vercel → Render):** [Live synthetic production smoke, passing repeat](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51305131707) verified signup, a teammate accepting an invitation, corrected evidence, acceptance, byte-for-byte download, receipt, fresh sign-in, and administrator recovery with old-session invalidation. See the [design system](docs/design-system.md) and [verification report](docs/verification.md).

## Architecture

```mermaid
flowchart LR
    B[Browser] -->|HTTPS| V[Vercel / React + TypeScript]
    V -->|Same-origin API and auth rewrites| S[Render / Spring Boot Java 21]
    S --> A[Identity and tenant roles]
    S --> H[Handover orchestration]
    H --> D[Pure Java state machine]
    A --> P[(PostgreSQL / Flyway)]
    H --> P
    P --> E[Evidence bytes / SHA-256 / activity events]
```

- **Backend:** Java 21, Spring Boot, Spring JDBC, Spring Security, Flyway, PostgreSQL.
- **Frontend:** React 19, TypeScript, Vite; responsive operational register, personal action queues, evidence inspection and downloadable acceptance receipts.
- **Deployment:** Vercel builds `frontend/` as a static Vite app; same-origin authentication and API rewrites reach the free Render Spring Boot service. Render's Docker image retains a packaged frontend for direct fallback and CI. Host-only sessions remain secure; sign in again when switching origins. No paid AI or external model dependency.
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

Open http://localhost:8080. Sign in using the bootstrap account or create a separate new workspace at /signup. Invite a technician in Member directory; the teammate visits `/join` and chooses their own password. Generate or replace a recovery code in Account security, save it privately, and use `/recover` if locked out. Members can change their own password; previous sessions are revoked on their next request. Administrators can recover the access of eligible non-admin members from Member directory after confirming their own password. After initial provisioning, disable bootstrap and remove its password from the environment. Bootstrap is idempotent for the same exact account, organization and password; conflicting settings fail closed.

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

This is a focused operational MVP, not an enterprise SLA service. No external notifications, email verification or email-based password recovery, native mobile app, multi-region HA, external malware scanning or compliance certification. Evidence files are restricted by filename and size, stored as opaque bytes, and served only as authenticated downloads. SHA-256 confirms byte integrity, not factual correctness; receivers must review evidence. The history is append-only through app APIs, not a cryptographically tamper-proof ledger against database administrators. Each file is limited to 1 MiB, 60 revisions per handover, and 100 MiB total evidence per organization. The authenticated register searches and pages the full authorized record set; the original list endpoint remains capped at 100 for compatibility. The demo permits 30 total successful public workspace registrations by default (configure `PROOFRELAY_SIGNUP_MAX_WORKSPACES`, set 0 to disable), with a five-attempt-per-minute per-remote-address registration limit. A public signup is not proof of control of the entered email address, and invitations establish possession of a privately shared code, not control of an email inbox. Offline one-time recovery works for administrators and members who have saved their code; losing both password and code may lock out a sole administrator. Use only non-confidential demonstration data. Free hosts can cold-start and may have quotas; review before real production usage.
