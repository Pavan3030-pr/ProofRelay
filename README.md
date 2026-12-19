# ProofRelay

Evidence-backed operational handovers.

- backend/: Java 21, Spring Boot, PostgreSQL, Flyway, Spring Security.
- frontend/: React and TypeScript.
- infrastructure/: local PostgreSQL compose configuration.

## Development
Set DATABASE_PASSWORD in the environment. Start PostgreSQL with docker compose -f infrastructure/compose.yml up -d. Run Maven verify from backend/ and npm install followed by npm run build from frontend/.

## Initial organization
For a trusted operator only, set PROOFRELAY_BOOTSTRAP_ENABLED=true, PROOFRELAY_BOOTSTRAP_ORGANIZATION, PROOFRELAY_BOOTSTRAP_EMAIL and PROOFRELAY_BOOTSTRAP_PASSWORD for a single backend startup. Disable bootstrap after provisioning and remove the password from the environment. Duplicate accounts fail transactionally. No public registration endpoint is exposed.

## Foundation API
GET /api/health is public. GET /api/organizations/{id}/membership requires HTTP Basic authentication and organization membership. Use TLS outside local development. HTTP Basic is temporary; browser session authentication and full workflow authorization remain future work.

CI runs Maven tests with PostgreSQL and builds the frontend. The frontend is a foundation preview, not a functional workspace.
