# Security

Use HTTPS and secure cookies. Database and operator bootstrap credentials belong in runtime secrets, never Git. Disable bootstrap after provisioning. CSRF remains enabled for session mutations; HTTP Basic exists for authenticated API clients and requires TLS.

## Implemented controls

- Public signup is CSRF-protected and atomically provisions a fresh organization, administrator and membership. A database lock enforces a bounded count of successful public registrations (30 by default, configurable with `PROOFRELAY_SIGNUP_MAX_WORKSPACES`); duplicates roll back the whole transaction. Registration has a separate five-attempt per-remote-address per-minute limiter. Already-signed-in users cannot create another account through the public form.
- BCrypt, session rotation, HttpOnly/SameSite cookies, parameterized SQL. Self-service password changes require the current password, CSRF, a distinct 12-character minimum password (72 UTF-8 byte maximum), and increment a credential version. Previously issued sessions are rejected on their next authenticated request.
- Single-use account recovery secrets use 256 bits of randomness, stored SHA-256 digests, and current-password confirmation before issuance. The CSRF-protected recovery form is separately rate-limited. Recovery consumes the code and increments the credential version atomically; rotation, password changes and administrator resets invalidate previous codes. A lost code cannot be retrieved.
- Administrator-issued invitations use 256-bit random secrets, stored digests, a 48-hour expiry, tenant/role binding, a cap of 25 outstanding invites per organization and CSRF protection. Redemption atomically creates a new account/membership and consumes the invitation; it never overwrites an existing account. This is privately shared invitation proof, not verified email delivery.
- Administrator-assisted recovery requires current administrator credentials and tenant authorization. It is limited to active, single-tenant, non-admin members; temporary credentials expire in 24 hours, revoke existing sessions and force password change before other API access. Recovery history records actor, target and time, never passwords. Administrators must share temporary credentials privately.
- Evidence standards are tenant-scoped, administrator-published, immutable and archived rather than edited. Mandatory checklists are copied server-side, validated and scoped by a composite tenant FK; the creation/archive transaction shares the organization lock.
- Export uses the same tenant/participant filters as the register, bounds results to 5,000 rows without silent truncation and neutralizes spreadsheet formula prefixes.
- Tenant membership and participant authorization; tenant admin may read the tenant register but cannot accept or offer work for a different participant.
- Transactional state changes with optimistic revision checks; accepted and cancelled records are locked.
- Evidence size, extension and organization storage limits; sanitized filenames; attachment-only downloads and server SHA-256 verification. No inline rendering or automatic execution.
- Transactional evidence revision and actor event history; return invalidates current proof but retains old revisions.
- Rate limits per remote address and application instance, request correlation, safe API errors.
- Same-origin Content Security Policy restricts scripts, object execution, embedding and form submissions; referrers and camera, microphone, geolocation and payment permissions are disabled. Inline styles remain allowed for the server-rendered sign-in page.
- Database readiness uses a bounded connection acquisition and SELECT 1, returns only UP/DOWN, and is separate from process liveness. Responses are not cacheable.

## Scope

Public signup creates fresh, isolated workspaces only; administrators invite teammates or provision member accounts manually. Email addresses are unverified sign-in identifiers, so public registration is not proof of identity and can reserve an otherwise-unused address; an existing account cannot be overwritten or joined through signup. Email-delivered verification and reset, MFA, and verified email ownership are not provided. Administrators should keep unique passwords and recovery codes securely; losing both may lock a sole administrator out. The free demo is not intended for confidential customer data. Previously started requests may complete before password revocation takes effect. Uploads have no external malware scanning; do not open unexpected or untrusted downloads. File extension filtering is not content scanning. SHA-256 is byte integrity, not evidence authenticity. Audit history is append-only in application code, not tamper-proof against database operators. Production deployment should add sustained load/abuse testing, external audit, backup/restore drills, monitoring, stronger incident response and data retention policies. Free infrastructure is for demonstration, not customer production SLA.

Report vulnerabilities privately to the repository owner. Do not include credentials or real customer data in public issues.
