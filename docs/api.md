# Foundation API

All API routes except GET /api/health require authentication. Browser sessions use Spring Security login and logout with CSRF. GET /api/session returns email and CSRF header/token. Do not log or cache tokens.

| Method | Route | Access |
|---|---|---|
| GET | /api/health | Public |
| GET | /api/session | Authenticated |
| GET | /api/organizations | Own memberships |
| GET | /api/organizations/{id}/membership | Tenant member |
| GET | /api/organizations/{id}/members | Tenant admin |
| POST | /api/organizations/{id}/members | Tenant admin, CSRF |
| DELETE | /api/organizations/{id}/members/{account} | Tenant admin, CSRF |

POST body: email, password, role (SUPERVISOR or TECHNICIAN). Returns 201 with accountId. Removal revokes membership, not global account. Admin removal is prohibited. Duplicate accounts return 409. Invalid requests return 400; unauthorized requests 401 or 403. Request correlation uses X-Request-ID. Rate limiting returns 429; current limiter is per instance and remote address, not distributed. Production proxy configuration must be verified.

Authenticated OpenAPI: /v3/api-docs and /swagger-ui/index.html. No public registration. HTTPS required in production. Independent security review remains a separate acceptance gate.
