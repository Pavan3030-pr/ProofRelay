# Architecture

Separate React frontend and Spring Boot modular monolith. PostgreSQL stores identity and tenant membership. Membership checks must precede every tenant-scoped operation. Domain handover policy is independent of persistence. Future evidence storage and audit modules must enforce tenant ownership. Current foundation does not expose tenant-scoped handover endpoints.
