# Architecture Overview

## System Shape

The platform is a multi-tenant web application with a Next.js frontend, Spring Boot backend, PostgreSQL primary database, Redis for short-lived workflow state, and S3-compatible object storage for document files.

```mermaid
flowchart LR
  Web[Next.js Web App] --> API[Spring Boot API]
  API --> DB[(PostgreSQL)]
  API --> Cache[(Redis)]
  API --> Storage[(S3 or Blob Storage)]
  API --> Mail[SMTP]
  API --> SMS[SMS Gateway]
  API --> WA[WhatsApp Business API]
  API --> Pay[Stripe or Razorpay]
  API --> Webhooks[Customer Webhooks]
```

## Backend Modules

- `auth`: registration, login, OTP, MFA hooks, JWT issuance, RBAC.
- `documents`: upload, metadata, preview, archive, version management.
- `signatures`: workflow orchestration, recipients, fields, completion.
- `audit`: append-only event trail and report generation.
- `templates`: reusable agreements, offer letters, NDAs, HR documents, legal contracts.
- `notifications`: email, SMS, WhatsApp, push notification adapters.
- `reports`: document, activity, monthly, and organization reports.
- `billing`: subscription plans, invoices, provider adapters.
- `admin`: platform and tenant administration.

## Data Boundaries

Every tenant-owned row must include an `organization_id` unless it is global platform configuration. Guest signer access is scoped to short-lived signing tokens and the specific recipient assignment.

## Storage Strategy

Original uploads, generated previews, signed outputs, certificates, and audit reports are stored as immutable object versions. Database records store metadata, ownership, checksums, and lifecycle state.
