# Verification evidence

Local Java 21 build against PostgreSQL 16.11 (21 December 2026): all three Flyway migrations succeeded; Maven verify completed with 17 tests, 0 failures, 0 errors, 0 skipped. Includes identity/session authorization, domain and boundary coverage, stale-version rejection, missing evidence, wrong participant/tenant, return for correction, retained revision download, acceptance, cancellation and member-removal guard.

React production build: TypeScript and Vite build passed. Browser acceptance uses actual Spring Boot and PostgreSQL in CI. Initial local browser execution failed before page load because the system Chromium executable was missing; use the installed headless Chromium binary or CI-supported browser. See Actions runs for current results. This note does not claim completed browser or live deployment verification.
