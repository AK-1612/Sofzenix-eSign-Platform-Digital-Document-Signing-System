# Product Requirements

## Vision

Sofzenix eSign Platform replaces paper-based documentation with secure, legally defensible, auditable electronic signatures.

## Personas

- Super Admin: operates the platform across organizations.
- Organization Admin: manages users, templates, billing, policies, and reports for one tenant.
- Business User: uploads documents and sends signature requests.
- Individual User: signs and manages personal documents.
- Signer Guest: receives a signing link and completes assigned actions.
- API Client: integrates signing workflows through REST APIs and webhooks.

## Core Capabilities

### Identity and Access

- Registration, login, logout, password reset.
- Email and mobile OTP verification.
- Role-based access control.
- MFA-ready authentication flow.

### Document Management

- PDF and DOCX upload.
- Drag-and-drop and multi-file upload.
- Search, preview, archive, delete, and version history.
- Secure object storage with encryption and virus scanning hook.

### Signing

- Single, sequential, and parallel workflows.
- Drawn, typed, image, certificate, initials, date stamp, seal, and QR verification fields.
- Expiry, reminders, rejection, approval, and signer comments.
- Optional Aadhaar eSign integration.

### Platform

- Dashboards, reports, audit trails, notifications, templates, admin controls, API keys, OAuth, webhooks, SDK support, and optional billing.

## Initial MVP

- Tenant-aware auth and RBAC. Initial register/login/JWT foundation is scaffolded.
- Upload and list documents. Initial tenant-aware metadata and local file storage are scaffolded.
- Create a signature request with one or more recipients. Initial tenant-aware request and recipient persistence is scaffolded.
- Complete a guest signing session. Initial tokenized guest view, complete, and reject endpoints are scaffolded.
- Generate an audit trail and signed document status. Initial append-only document audit events with hash chaining are scaffolded.
- Admin dashboard summary. Initial tenant-aware aggregate endpoint is scaffolded.
