# Verification evidence

Release tested: [`3c88985`](https://github.com/Pavan3030-pr/ProofRelay/commit/3c889851cc147755131cf87aa103c34c904ac0ff), 21 December 2026.

| Gate | Observed result | Evidence |
|---|---|---|
| Java 21 / PostgreSQL 16 backend | 17 tests, 0 failures, 0 errors, 0 skipped | [Foundation CI #119](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/50807543010) |
| React / TypeScript production build | Passed | [Foundation CI #119](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/50807543010) |
| Real browser acceptance | 12 passed, including evidence return, replacement and ownership transfer | [Browser acceptance #59](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/50807543137) |
| Responsive / automated accessibility | Covered 390, 768 and 1440px; automated axe assertions passed | [Browser screenshots / report](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/50807543137/artifacts/17440516652) |
| Dependency checks | Frontend and backend jobs passed | [Dependency security #104](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/50807543068) |
| Production deployment | Render free service live; HTTPS health returned 200, Flyway migrated from empty DB through v3 | [Health](https://proofrelay.onrender.com/api/health) |
| Live authenticated transfer | Real administrator and supervisor sessions; create, upload, offer, return, re-upload, accept; SHA-256 and retained previous bytes verified; accepted record locked | Verified synthetic demo record, seven persisted activity events |

Local Maven verify also passed all 17 tests on PostgreSQL 16.11. Coverage includes identity and session authorization, domain and boundary checks, stale versions, missing evidence, wrong participant/tenant, return for correction, retained revision download, acceptance, cancellation and member-removal guard. The initial CI run exposed a duplicate TypeScript status key and a Playwright context setup error; both were corrected and the fresh checks passed. Local Chromium installation limitations did not affect the final GitHub browser run.

Automated accessibility and dependency scans are not full manual accessibility certification or a penetration test. See [security scope](../SECURITY.md) for limitations.

## Free-tier restart

On 22 December (IST), a cold request timed out while Render resumed its idle instance; the next landing request returned HTTP 200. Spring Boot reported startup in 78.496 seconds on the original release, and a database query confirmed the synthetic demo record was retained as ACCEPTED (revision 6, seven activity events). The next release disables one-time provisioning after setup and uses a small-instance JVM profile (serial GC, one active processor, tier-1 JIT). These settings favor lower startup overhead over sustained high-load throughput; they do not remove provider idle spin-down. The public health endpoint is a fast process-liveness check, not a continuous database availability probe.


## Startup product audit — 22 December 2026 (IST)

Release tested: [`a93626c`](https://github.com/Pavan3030-pr/ProofRelay/commit/a93626cb255d0d88607740fbcfe9fe844c90bc44).

| Gate | Observed result |
|---|---|
| [Foundation CI](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/50908035774) | 19 backend tests, zero failures/errors/skips; TypeScript/Vite build passed |
| [Browser acceptance](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/50908035733) | 12 passed, including two authenticated participants, receipt download and content assertion, duplicate requirement rejection, action queue, timeline and ownership transfer |
| [Dependency security](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/50908035719) | Both jobs passed |
| Responsive/accessibility | 390, 768 and 1440px layout and automated axe assertions passed; [browser screenshots and full report](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/50908035733/artifacts/17484641889) |

Inspection of actual browser captures confirmed a readable landing page, role-specific recent-record queue, mobile register and corrected direction of the accepted transfer. The human-readable acceptance receipt is constructed server-side from an authorized, consistent database snapshot. The full previous production flow was exercised with synthetic data; these additional changes were tested against an isolated real PostgreSQL browser runner, not by exposing a shared production administrator password. Public signup and judge hands-on credentials are separate access decisions. Free-tier idle spin-down, no enterprise SLA and scope limits remain.

## Senior engineering release audit — 22 December 2026 (IST)

Application source commit: [`36960d4`](https://github.com/Pavan3030-pr/ProofRelay/commit/36960d41b9b495e5b8196dd5314cfd9e1e2010f6).

| Gate | Verified outcome |
|---|---|
| [Foundation CI](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/50994141740) | 22 backend tests; zero failures, errors and skips; Java 21 / real PostgreSQL and production frontend build passed |
| [Browser acceptance](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/50994141661) | 16 scenarios passed in 31.6 seconds |
| [Browser report and screenshots](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/50994141661/artifacts/17520495352) | Landing, full synthetic preview, persisted records, receipt, deadline register, mobile and account security |
| [Dependency security](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/50994141734) | Backend and frontend jobs passed |
| Register correctness | 106 authorized records, stable paging, literal case-insensitive search, full-scope counts, participant/tenant isolation, invalid inputs and empty results verified |
| Credential lifecycle | Current-password verification, CSRF, incorrect password rejection, change and revocation of two old sessions verified with real HTTP and browser sessions |
| Acceptance target | Future target persists; overdue retains sender ownership, accepted-late removes it from overdue queue, receipt includes target outcome; unauthorised user cannot see the record |
| Guided public preview | Attach, offer, return, reattach, accept, receipt download/reset; no HTTP mutation requests; desktop, tablet and mobile checks |
| Accessibility | Automated WCAG 2.x A/AA axe checks and 390/768/1440px layout assertions passed for covered screens; captures reviewed visually |

Earlier public release [`4f628cd`](https://github.com/Pavan3030-pr/ProofRelay/commit/4f628cd1c2f2bdeefaa9c63f5efd3c700b1c3736) was deployed and tested in a fresh public browser. The sample moved from draft to offered to returned, showed no attached current proof, then accepted with the receiver as owner. The production database retained the prior synthetic accepted handover (revision 6, seven events, two evidence revisions) after migration v4. No production password was exposed or changed for this audit.

The browser suite found an actual lost confirmation on the first password-change iteration and an incorrectly targeted select control. The corrected release passed both new browser scenarios and the entire regression suite. Public preview is synthetic, not a substitute for the authenticated real PostgreSQL browser tests. No paid infrastructure or AI dependency added.

The test suite does not establish an enterprise SLA, independent penetration test, stress-test throughput, disaster recovery, automated password recovery or external malware scanning. Those are explicit product boundaries, not claimed functionality.

### Production release verification

On 22 December 2026 (IST), Render deploy `dep-dcl1sfegekts73c31c70` became live with application commit `36960d4`. The [public health endpoint](https://proofrelay.onrender.com/api/health) returned `{"status":"UP","phase":"workflow"}`. A fresh public browser exercised offer → correction (0/2 current evidence) → reattach → accept (receiver becomes current owner, receipt offered). A read-only database check confirmed Flyway versions 1–5 succeeded and the previously accepted synthetic record remained revision 6 with seven events and two evidence revisions. No error-level application logs were returned for the deployment verification window. The new authenticated deadline and password features were exercised by the passing real-PostgreSQL browser suite, not by modifying production credentials or adding production fixture handovers. No customer data was used.

## Release: account recovery and operational reporting (22 December 2026)

Application source: [`0ce6d02`](https://github.com/Pavan3030-pr/ProofRelay/commit/0ce6d02cda07794dbe5a41a2554c23cde72b411a).

| Gate | Verified result |
|---|---|
| [Foundation CI](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/50997985061) | 25 backend tests, no failures or skips, production frontend build |
| [Browser acceptance](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/50997985193) | 17 passed, real PostgreSQL, authenticated recovery and file download; axe and responsive checks on covered screens |
| [Dependency security](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/50997984976) | Passed after retrying a Maven Central HTTP 429 transient failure |

New coverage: forbidden cross-tenant or non-admin recovery; current administrator password and CSRF; expired temporary credential; old session invalidation; forced member password change; real user sign-in with replacement password. The export includes all matching authorized rows, neutralizes spreadsheet formula prefixes, and rejects a 5,001-record matching scope rather than truncating it. The browser test downloads the full 27 matching records from page 2.

A browser regression initially caught a stale administrator member directory when a member was added in another session. The fix refreshes the directory when opened and adds an explicit refresh control; the complete suite passed afterward. Verified screenshots from the passing run: [mobile recovery dialog](screenshots/member-recovery-mobile.png), [recovery history](screenshots/recovery-history.png), and [CSV export](screenshots/register-export.png). All use synthetic accounts, and no passwords are shown.

**Production release:** Render deploy `dep-dcl27es0916s73ch3isg` became live at 12:47 PM IST on 22 December 2026 at the exact tested source commit. The public health endpoint returned UP. In a fresh cloud browser, the synthetic preview successfully offered two attachments, requested correction (clearing current evidence), reattached both and accepted; responsibility transferred to Site operations and the receipt became available. A read-only Neon check confirmed Flyway versions 1–6 succeeded and the existing synthetic accepted record preserved revision 6, seven events and two evidence revisions. Render returned no error-level application logs during the checked deployment window. Authenticated recovery and report export were independently exercised in the real-PostgreSQL CI suite, not by changing live account credentials. Free-host cold starts, independent security review, disaster recovery, enterprise load/SLA and external malware detection remain outside the verified scope.

## Full product visual and operational release — 22 December 2026 (IST)

Application source: [`a800253`](https://github.com/Pavan3030-pr/ProofRelay/commit/a800253f6014f2c8ee8f317d71305f29df8f7c76). The whole product uses one original visual system, from public landing and sign-in through preparation, review, standards, members, recovery and account security.

| Gate | Verified result |
|---|---|
| [Foundation CI](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51065578676) | 27 backend tests, 0 failures, errors or skips; TypeScript/Vite production build passed |
| [Browser acceptance](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51065578868) | 20 browser scenarios passed in 45.5 seconds using a real isolated PostgreSQL database |
| [Dependency security](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51065578546) | Both Java and frontend jobs passed |
| [Browser screenshots / report](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51065578868/artifacts/17549198170) | 390, 768 and 1440px responsive checks and automated axe checks on covered screens, including sign-in |
| Render free deployment | `dep-dcl7e9lbedkc7393c08g` live on the exact tested commit; health returned UP |
| Production PostgreSQL | Flyway versions 1–7 all succeeded; existing accepted synthetic record preserved (revision 6, 7 events, 2 evidence revisions) |

The first design iteration passed all tests. Visual review of the actual browser screenshots uncovered unnecessary mobile navigation height, a redundant register title in detail/preparation views, heavy form text, and tightly wrapped owner emails. Those were improved in the final revision; the entire suite passed again. The draft close action now asks for confirmation when unsaved fields contain changes, with a browser assertion that choosing to continue preserves the title.

The new standards workflow uses real server-persisted checklists and work context, verified through archival and a retained historical record. The backend has a concurrent accept/return integration test. An authenticated sender/receiver flow tests evidence revisions, rejection, re-offer, locked acceptance and downloading receipts. All screenshots in [redesign evidence](screenshots/redesign/) come from the final real browser test run with synthetic records.

**Production smoke verification:** A fresh cloud browser loaded the redesigned landing and completed the synthetic public preview: attach 2/2, offer, return for correction (0/2), attach 2/2, offer and accept. Site operations became the current owner; sample receipt download became available. The production health endpoint returned `{"status":"UP","phase":"workflow"}`. The new authenticated workflows were verified using isolated real PostgreSQL browser tests, not by modifying production credentials or exposing live account data. Independent human usability validation, manual accessibility review, security penetration testing and enterprise reliability/SLA are not established by the automated test evidence. The free hosting cold-start boundary remains.

## Release: production hardening and interaction refinement — 22 December 2026 (IST)

Application source: [`a3a9155`](https://github.com/Pavan3030-pr/ProofRelay/commit/a3a9155bb6876ba13e31b1ea9eb12e8151c9e96e).

| Gate | Observed result |
|---|---|
| [Foundation CI](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51068473074) | 30 backend tests; zero failures, errors or skips; production frontend build passed |
| [Packaged browser acceptance](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51068472907) | 21 passed in 45.5 s on the production Spring Boot JAR with compiled React bundle and real isolated PostgreSQL, replacing the Vite development-server runner |
| [Dependency security](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51068472911) | Both frontend and backend jobs passed |
| [Latest screenshots and report](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51068472907/artifacts/17551975201) | Responsive checks from 320 through 1440px, including keyboard skip-link/screen focus, editor navigation guards and automated axe assertions on covered screens |
| PostgreSQL register sample | 240 fixtures, 180 visible to tested participant; 48 reads, eight concurrent, p95 27 ms, max 35 ms; authorized scope and tenant isolation checked |
| Packaged authenticated HTTP register sample | 24 requests, eight concurrent, p95 55 ms, max 56 ms; exact matching count and pagination verified |
| Database readiness | Unit-tested success, resource closure and sanitized failure, separate from process liveness; live readiness returns UP |

The preparation and evidence-standard editors guard in-app navigation, organization switching, sign-out and browser unload while unsaved edits exist; the UI preserves edits when the user chooses to continue and prevents leaving while a save is pending. The browser suite verifies preservation, discard behavior, focus and before-unload handling. The 320px landing and signed-in register screenshots were reviewed visually. CSP denies third-party scripts, embedding and object execution; referrer and browser permissions are restricted. Inline CSS remains permitted for the server-rendered sign-in page.

**Production smoke:** Render deployment `dep-dcl7kneq1p3s73edrjv0` became live on the exact tested source commit. A fresh browser loaded the public preview, attached 2/2 sample documents, offered, returned for correction (0/2), reattached both, re-offered and accepted. Site operations became the current owner, the record showed locked, and the sample receipt was offered. The [database readiness endpoint](https://proofrelay.onrender.com/api/ready) returned `{"status":"UP"}`. The preview is synthetic; authenticated feature regression and concurrent HTTP measurements were conducted against the isolated packaged app, not by changing production credentials or loading production fixtures.

The measurements verify defined correctness and modest concurrent samples, not production latency, sustained-load capacity, or a provider SLA. Independent user research, full manual accessibility review, independent penetration testing, backup/restore drills and external malware detection remain outside this release verification. Free-tier cold starts still apply.

## Release: public registration and first-workspace onboarding — 23 December 2026 (IST)

Application source: [`dec154f`](https://github.com/Pavan3030-pr/ProofRelay/commit/dec154f1581b8bfc14f05035b5f30b8da73cedf6). Render deployment `dep-dclhp5e1egvs73c05mi0` became live at 06:29 IST on 23 December.

| Gate | Observed result |
|---|---|
| [Foundation CI](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51213150939) | 34 backend tests, 0 failures/errors/skips; frontend build passed |
| [Packaged browser acceptance](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51213150950) | 22 passed in 57.4 s, including the new user journey (4.3 s) |
| [Dependency security](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51213151065) | Both jobs succeeded |
| [Browser artifact](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51213150950/artifacts/17612960978) | Desktop / 320px signup and new-workspace screenshots, automated accessibility and responsive coverage |
| PostgreSQL / packaged HTTP register samples | 48 database reads, concurrency 8: p95 31 ms, max 34 ms; 24 authenticated HTTP reads, concurrency 8: p95 56 ms, max 58 ms (isolated CI only) |
| [Live synthetic production smoke](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51214212692) | On the live Render service: signup, anonymous protection, isolated ADMIN workspace, new teammate, persisted draft, evidence upload, offer, correction, revision, acceptance, exact evidence download, receipt, sign-out and fresh sign-in; seven persisted events |

New integration coverage validates CSRF, matching passwords, case-normalized login, no orphan tenant on duplicate email, concurrent duplicate registration, byte-length password validation, quota behavior and tenant isolation. The new isolated browser test follows signup from the sign-in page, verifies validation and retained non-secret fields, provisions a workspace, adds a teammate, saves a handover and signs in again. Actual signup and empty-state screenshots were visually reviewed; [desktop signup](screenshots/redesign/signup-desktop.webp), [320px signup](screenshots/redesign/signup-320.webp), [new workspace](screenshots/redesign/new-workspace.webp).

Live browser observation verified the public landing CTA, sign-in link to registration, complete registration form and [readiness response](https://proofrelay.onrender.com/api/ready) UP. The separate production HTTP smoke is deliberately opt-in; it generated fresh random synthetic credentials in the runner and did not use or modify existing accounts. It retained one isolated synthetic test tenant and its accepted record; it did not expose credentials or tokens. No error-level Render application logs were returned for the checked deployment and smoke window. The latest application source remains the tested and deployed commit; subsequent smoke and documentation commits do not change the application binary.

Registration is bounded (30 successful public workspaces by default; 5 registration POST attempts per remote address per minute). No email verification or email-based administrator recovery; no verified invitation mechanism, external pen test, enterprise SLA or confidential-data readiness. Free-tier cold starts still apply. The workflow uses isolated synthetic data only and is not a load test.

### CI repeatability follow-up

The post-smoke repeat run exposed a real HTTP 429 when the single browser runner reached the production credential rate limit on the last sign-in. The production synthetic workflow had already passed; no production rate limit was weakened. Commit [`9abfe97`](https://github.com/Pavan3030-pr/ProofRelay/commit/9abfe9715f89764e5c4a1dbbf7eb139f3fddba75) splits browser acceptance into independent core and identity jobs, each with its own real PostgreSQL and packaged Spring Boot instance. [Repeat browser acceptance](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51214834693) passed 19 core and 3 identity scenarios (22 total, zero failures). [Repeat foundation](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51214834635) and [repeat dependency checks](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51214834778) also succeeded. [Core evidence](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51214834693/artifacts/17614435122) and [identity evidence](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51214834693/artifacts/17611399867). This is a CI-only change, so the exact live application remains `dec154f`.


## Release: account lifecycle and production acceptance — 23 December 2026 (IST)

Application source: [`d3f410b`](https://github.com/Pavan3030-pr/ProofRelay/commit/d3f410b18dd5e7aa2b670e2b4e0bc12b5fdefed9), Render deployment `dep-dcli5rss728c739kes60` live at 06:56 IST. No paid service or additional third-party credentials.

| Gate | Observed result |
|---|---|
| [Foundation CI](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51217771166) | 39 backend tests, zero failures/errors/skips; production React/TypeScript build passed |
| [Browser acceptance](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51217771112) | 24 passed: 19 core, 3 identity, 2 recovery/invitation; real isolated PostgreSQL and packaged application |
| [Dependency security](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51217771171) | Both jobs passed |
| [Actual UI evidence](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51217771112/artifacts/17614352541) | Mobile recovery and join pages passed axe checks and horizontal-overflow assertions; screenshots visually reviewed |
| [Live synthetic smoke](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51218427006) | Fresh isolated ADMIN signup, private invitation, teammate sign-in, draft/evidence/offer/correction/revision/accept, exact downloaded bytes, receipt, seven retained events, fresh sign-in, recovery and old-session invalidation |
| PostgreSQL | Flyway 1–10 succeeded. Before rollout: 1 public registration and 2 accepted records; after smoke: 2 public registrations and 3 accepted records, 0 pending invitations. Existing records preserved. |
| Render logs | No error-level app logs returned for 01:25:03–01:28:18 UTC on 23 December. |

The original invite browser run caught an ambiguous role selector name; the accessible selector label was fixed and the entire regression passed. Account recovery uses a high-entropy single-use code, stored only as its digest and issued after current-password confirmation. Users save the code privately. Invitations are bound to tenant, role and intended email and expire after 48 hours. The live smoke generated synthetic credentials in the runner, retained one isolated synthetic tenant, and neither changed existing accounts nor emitted secrets. The synthetic public preview also completed correction and acceptance in a fresh browser, showing Site operations as current owner.

Authentic invite member directory, join workspace, recovery form and mobile account security captures are available in the [browser evidence artifact](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51217771112/artifacts/17614352541). Email ownership remains unverified, actual emailed invitations/password resets and MFA are not enabled, and loss of both password and saved code may lock out a sole administrator. The demo is not a certified enterprise product; free-host quotas and cold starts remain. Automated checks do not establish independent security, accessibility or production SLA certification.


## Release: Vercel frontend + Render backend — 23 December 2026 (IST)

Primary public frontend: [proofrelay-mauve.vercel.app](https://proofrelay-mauve.vercel.app). Java backend: [proofrelay.onrender.com](https://proofrelay.onrender.com/api/ready). Both remain on their existing free-tier plans; the same PostgreSQL database is retained. Vercel connects to the repository's `main` branch and builds `frontend/`. The direct Render site remains a fallback.

- Production Vercel static bundle and public landing page were opened in Chrome. The public readiness endpoint returned HTTP 200 and `{"status":"UP"}` from Render. The login page used a Secure, HttpOnly, SameSite=Lax session cookie and no-store caching; the Vercel root serves CSP, frame, referrer and MIME-sniffing protections.
- First [live test](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51305131707) caught a cross-origin login redirect after successful signup. Fixed Spring login success/failure and logout with fixed, relative redirects; added regression coverage. No authentication, CSRF or rate limit was weakened.
- [Foundation CI](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51305449149): 40 backend tests, zero failures/errors/skips; production Vite build passed. [Dependency checks](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51305449099) passed. Render deployment `dep-dclprbbl550s73bj0mi0` on `0d53f0aa3af62cad8e1bfef33e2460cd59ad81be` reached live.
- The [repeat production smoke](https://github.com/Pavan3030-pr/ProofRelay/actions/runs/51305131707) completed successfully using the Vercel production URL: signup, anonymous protection, isolated administrator account, sign-in, one-time invitation, participant access, draft creation, actual evidence upload, correction, revision, acceptance, exact downloaded bytes, receipt, persisted register, logout and fresh sign-in, recovery, old-session revocation and consumed recovery code. Seven record events persisted. The script asserts no-store sensitive responses and same-origin redirects. Synthetic QA signups remain isolated; no actual user credentials or recovery tokens were printed.

Free-tier cold starts, bounded signup capacity, and the earlier documented deployment and identity limitations remain. Existing sessions on the direct Render host do not transfer to Vercel; sign in again there. The demo does not claim a production SLA or audited customer-data readiness.
