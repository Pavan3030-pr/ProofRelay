# ProofRelay architecture

## Context
Property-maintenance teams transfer operational responsibility only after evidence-backed acceptance. A modular monolith is selected for transactional consistency and low-cost deployment; microservices would introduce unnecessary distributed failure modes.

## Runtime topology
Browser (React/TypeScript) -> same-origin HTTPS gateway -> Spring Boot Java 21 -> PostgreSQL 16. The gateway serves the frontend and proxies /api and authentication routes. PostgreSQL is private in production. This is the target topology; gateway deployment is not yet implemented.

## Backend boundaries
| Module | Responsibility | Allowed dependencies |
|---|---|---|
| identity | Accounts, credentials, sessions, provisioning | organization only through explicit provisioning contract |
| organization | Tenant membership and role checks | shared |
| core | Pure handover state machine | Java standard library |
| web | HTTP transport and preview | core, organization, identity |
| handover (planned) | Persistent handover orchestration | core, organization, evidence, audit |
| evidence (planned) | Evidence metadata and integrity | organization, shared |
| audit (planned) | Append-only business events | shared |
| reporting (planned) | Read-only operational projections | handover read contract, organization |

Existing modules are identity, organization, core and web. Planned modules are not claimed as implemented. Core must never import Spring, JDBC, HTTP or identity. Transport must not execute SQL. Tenant-scoped services must authorize membership before accessing business records.

## Data and transactions
Flyway owns schema changes. PostgreSQL is the authoritative store for accounts and memberships. Provisioning creates organization, account and ADMIN membership in one transaction. Handover persistence and optimistic concurrency are planned for Phase 2. Evidence bytes will use a storage abstraction; audit records will be committed with business changes.

## Configuration
Environment variables provide credentials and deployment-specific settings. Local HTTP may explicitly disable secure cookies; production requires HTTPS. Bootstrap is operator-only and disabled by default. Never commit secrets.

## Security boundaries
Browser session + CSRF, BCrypt, parameterized SQL, role allowlists, deny-by-default HTTP security. Every tenant query must use the authorized organization identifier. Independent security audit and deployed browser verification remain required.

## Decisions
- ADR-001: modular monolith over microservices.
- ADR-002: PostgreSQL and Flyway over in-memory persistence.
- ADR-003: same-origin browser sessions over browser-stored bearer tokens.
- ADR-004: no paid AI or mandatory external AI service.
- ADR-005: pure domain state machine separated from transport and persistence.

## Verification
CI compiles both applications, runs PostgreSQL-backed integration tests and audits dependencies. Architecture boundary tests enforce the pure core and transport separation. Deployment, full workflow and security acceptance are separate gates.
