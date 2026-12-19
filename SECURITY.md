# Security

Use HTTPS and secure cookies in deployed environments. Keep database and bootstrap credentials outside source control. Disable bootstrap after initial provisioning. CSRF protection must remain enabled for browser requests. Every tenant-scoped endpoint must verify membership and an explicit role allowlist where privileged actions are involved.

Current controls: BCrypt, parameterized SQL, transactional provisioning, session rotation, HTTP-only SameSite cookies, tenant membership checks. HTTP Basic remains supported for API clients. Production rate limiting, dependency vulnerability assessment and independent penetration testing are not yet verified.

Report vulnerabilities privately to the repository owner. Do not include credentials or personal data in public issues.
