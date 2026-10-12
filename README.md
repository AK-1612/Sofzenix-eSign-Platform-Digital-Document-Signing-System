# Sofzenix eSign Platform

Secure cloud-based digital document signing system for individuals, businesses, educational institutions, enterprises, and API clients.

This repository is scaffolded from the project description in `Project Description..docx`.

## Product Scope

- Upload, preview, manage, archive, and version PDF/DOCX documents.
- Send single, sequential, and parallel signature requests.
- Support drawn, typed, uploaded image, certificate-backed, seal, initials, date stamp, QR verification, and optional Aadhaar eSign flows.
- Provide audit trails with IP, device, browser, timestamps, geolocation hooks, and downloadable audit reports.
- Support multi-tenant organizations, role-based access, MFA, API keys, OAuth, webhooks, reports, billing, and admin controls.

## Repository Layout

```text
apps/web                 Next.js frontend
services/api             Java Spring Boot API
contracts/openapi        API contract source
docs                     Product, architecture, security, and operations docs
infra                    Docker, Kubernetes, and CI/CD assets
scripts                  Local automation helpers
```

## Local Development

Prerequisites:

- Node.js 20+
- Java 21+
- Docker Desktop

Start dependencies:

```bash
docker compose up -d
```

Run the backend:

```bash
cd services/api
mvn spring-boot:run
```

Run the frontend:

```bash
cd apps/web
npm install
npm run dev
```

## Initial Milestones

1. Authentication, tenant model, RBAC, MFA-ready account lifecycle. Initial register/login/JWT foundation is scaffolded.
2. Document upload, storage abstraction, preview metadata, virus-scan hook. Initial upload/list plus local storage are scaffolded.
3. Signature request workflow for single and multiple signers. Initial tenant-aware workflow and recipient persistence are scaffolded.
4. Guest signer flow. Initial tokenized view, complete, and reject endpoints are scaffolded.
5. Audit trail and tamper-evident event logging. Initial document audit endpoint and hash-chained events are scaffolded.
6. Admin dashboard, reports, API keys, webhooks, and billing. Initial dashboard aggregate endpoint is scaffolded.
