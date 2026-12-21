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
