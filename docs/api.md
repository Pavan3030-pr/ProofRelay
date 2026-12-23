# ProofRelay API

The health and readiness endpoints and public product/authentication pages are unauthenticated. All other API routes require authentication. Browser sessions use Spring Security form login and logout with CSRF. GET /api/session returns the authenticated email and CSRF header/token. Never log or cache tokens.

| Method | Route | Authorization |
|---|---|---|
| GET | /api/health | Public |
| GET | /api/ready | Public, bounded database readiness |
| GET | /signup | Public HTML registration form and CSRF token |
| POST | /signup | Anonymous only, form CSRF and registration quota |
| GET/POST | /login | Public form/session authentication, POST requires CSRF |
| GET | /api/session | Authenticated |
| GET | /api/organizations | Own memberships |
| GET | /api/organizations/{org}/membership | Tenant member |
| GET | /api/organizations/{org}/members | Tenant admin |
| GET | /api/organizations/{org}/participants | Tenant member (eligible receiver emails) |
| POST | /api/organizations/{org}/members | Tenant admin, CSRF |
| POST | /api/organizations/{org}/members/{account}/password-reset | Tenant admin, current password, CSRF; eligible member only |
| GET | /api/organizations/{org}/recovery-history | Tenant admin; latest 20 recovery events |
| DELETE | /api/organizations/{org}/members/{account} | Tenant admin, CSRF; block active handovers |
| GET | /api/organizations/{org}/handovers | Compatibility list, latest 100 authorized records |
| GET | /api/organizations/{org}/handovers/register | Tenant-scoped search, queue totals and paginated records |
| GET | /api/organizations/{org}/handovers/register/export | Register filters, all authorized matches, CSV; no page parameters |
| POST | /api/organizations/{org}/handovers | Tenant member, CSRF |
| GET | /api/organizations/{org}/handovers/{id} | Sender, receiver, tenant admin |
| POST | /api/organizations/{org}/handovers/{id}/requirements/{requirement}/evidence | Sender; DRAFT or RETURNED; CSRF |
| POST | /api/organizations/{org}/handovers/{id}/actions | Designated participant; CSRF |
| GET | /api/organizations/{org}/handovers/{id}/evidence/{evidence} | Authorized record viewer; download |
| GET | /api/organizations/{org}/handovers/{id}/receipt | Authorized record viewer; acceptance receipt as UTF-8 plain text, only after acceptance |

Create handover request: `{"title":"Pump maintenance","receiver":"receiver@example.test","requirements":["Service report","Inspection photo"]}`.

Upload uses multipart form fields **file** and **version**, where version is the current numeric detail revision. Allowed extensions: PDF, PNG, JPG/JPEG, TXT, CSV. Bytes must be 1–1,048,576. The server hashes stored bytes. Uploads are downloads only and no inline rendering is performed.

Action request: `{"version":2,"action":"offer"}`; accepted action values: offer (sender), accept (receiver), return (receiver; nonblank reason), cancel (sender; nonblank reason). Return clears current attached proof but retains history and all revisions. Acceptance/cancellation closes the record. Version is mandatory and stale writes produce 409 rather than silently overriding another actor.

Detail contains status, owner, version, updatedAt, ordered requirements with evidence metadata (no file bytes), and event history. The current owner remains sender unless status is ACCEPTED. Historical evidence IDs are returned on audit events; downloads are scoped to the same handover and verified before delivery.

Errors: 400 invalid values, 401 unauthenticated, 403 forbidden, 404 record not visible/not found, 409 stale state / missing evidence / quota / active member removal, 413 file too large, 429 throttled. Requests carry X-Request-ID. The limiter is per instance and per remote address; deployed forwarding and multi-instance policy require separate validation.

Authenticated OpenAPI endpoints: /v3/api-docs and /swagger-ui/index.html. Production must use HTTPS.

The receipt reports the accepted owner, acceptance actor and time, evidence identifiers and SHA-256 digests, and recorded decisions in chronological order. It is an application audit record, not a cryptographically signed certificate.

Register query parameters: `queue=all|action|waiting|closed`, `status=ALL|DRAFT|OFFERED|RETURNED|ACCEPTED|CANCELLED`, literal case-insensitive `search` (max 160 characters), zero-based `page`, and `size` (1–50; default 25). The response contains `records`, `counts` for the entire authorized scope, `totalMatches`, `page`, and `size`. Results are sorted by latest update and record ID, and counts and page are read in one repeatable-read transaction.

### Account and acceptance targets

- `POST /api/account/password`: current authenticated account, CSRF required; JSON `currentPassword`, `newPassword`. Returns 204 and invalidates the current session; older sessions are rejected by credential version. Wrong current password, reused or invalid password returns 400.
- The draft request accepts optional ISO-8601 `acceptanceTarget` (timestamp with offset, future only). Existing records and clients may omit it.
- The paginated register supports `deadline=ALL|OVERDUE|DUE_SOON|ON_TRACK|NONE|MET|MISSED|CANCELLED`. `counts.overdue` is the whole authorized scope, independent of search filters. Rows and detail include `acceptanceTarget` and `deadlineState`. DUE_SOON means within 24 hours; overdue is open past target. Acceptance is still manual; closed records indicate MET/MISSED rather than overdue.

### Member recovery and reporting

- The recovery request accepts an administrator current password and a distinct temporary member password (16 characters minimum, 72 UTF-8 bytes maximum). Eligible active single-tenant non-administrator accounts receive an expiring credential; existing sessions are invalidated. The session response exposes `passwordChangeRequired`; protected workspace requests return 403 until the member changes the password. Credentials are not returned by the API or recorded in recovery history.
- The CSV export accepts register search, status, queue and deadline filters. It ignores pagination, emits all authorized matching rows up to 5,000, and returns 400 for larger sets so the caller can narrow the filters. UTF-8 attachment, no-store, spreadsheet formula prefixes neutralized.

### Reusable evidence standards and work context

- GET `/api/organizations/{org}/handover-standards`: active standards for tenant members; `?includeArchived=true` is administrator-only. Each includes id, name, description, ordered requirements, createdAt and archivedAt.
- POST `/api/organizations/{org}/handover-standards`: administrator + CSRF. JSON `name` (1–100), `description` (0–500), `requirements` (1–20 distinct descriptions, each 1–300 characters). An active name is unique case-insensitively. Up to 200 standards per organization, including archives. Returns 201.
- POST `/api/organizations/{org}/handover-standards/{id}/archive`: administrator + CSRF; 204. Immutable published standards are archived rather than edited. Existing handovers retain their original policy and requirements.
- Creating a draft may additionally include `standardId` (active tenant standard), `site` (0–160) and `workContext` (0–1200). If the standard is present, the submitted `requirements` are **additional items only**. The server prepends every mandatory standard item, verifies no duplicates and enforces a combined maximum of 20. Unavailable, archived or foreign standards produce 409. Omitting standardId preserves the existing custom checklist contract.
- Detail includes site, workContext, standardId and standardName. Register search also matches site and standard name; CSV includes both. The acceptance receipt includes recorded context and the immutable standard identifier.

### Public workspace registration

Submit URL-encoded `organization`, `email`, `password`, `confirmation` and the hidden CSRF field from GET /signup. A successful transaction creates one new organization with one ADMIN account and redirects (303) to /login?registered=1. Sign in separately; no session is established by registration. Passwords must match, contain at least 12 characters, and fit in 72 UTF-8 bytes. Email identifiers are normalized to lowercase; email ownership is not verified. Invalid input is 400, duplicate account is 409, capacity is 503, and rate limit is 429. No password is echoed on failure. Existing signed-in accounts redirect to their current workspace. No existing membership can be claimed by registering.
