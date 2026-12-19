# ProofRelay

Evidence-backed shift handovers for small operations teams. Instead of simply marking work complete, ProofRelay makes incomplete requirements explicit and preserves accountability until the next owner accepts the work.

## Foundation
Java 21 / Spring Boot. The domain policy and a stateless readiness preview are implemented in the recovered source checkpoint. Source publication is in progress; database, authentication, evidence uploads, audit persistence and real handover endpoints are planned.

## Run (after source publication)
Requirements: Java 21 and Maven 3.9+.
```sh
mvn verify
mvn spring-boot:run
```
Visit http://localhost:8080. GET /api/health returns foundation health. POST /api/preview/readiness accepts JSON:
```json
{"requirements":["stock count","photo"],"supplied":["photo"]}
```
The preview checks requirement names only; it does not verify underlying evidence.
