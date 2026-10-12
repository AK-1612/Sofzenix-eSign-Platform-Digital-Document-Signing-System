# Security Model

## Baseline Requirements

- TLS for all traffic.
- JWT authentication with issuer, audience, and expiration validation.
- Role-based permissions for Super Admin, Organization Admin, Business User, Individual User, Signer Guest, and API Client.
- AES-256 compatible server-side encryption for stored document files.
- Virus scan hook before documents become available for workflow use.
- Append-only audit events for security-relevant actions.
- Backup, recovery, retention, and deletion policies.

## Sensitive Data

Sensitive records include documents, signatures, certificates, OTPs, identity verification evidence, billing data, API keys, and webhook secrets.

## Audit Events

Record at minimum:

- Actor identity and role.
- Organization.
- IP address.
- Device and browser metadata.
- Timestamp.
- Event type and affected resource.
- Signature history and recipient state changes.

## Near-Term Hardening Checklist

- Use hashed OTPs and one-time signing tokens.
- Store API keys as hashed secrets.
- Add rate limits for auth, OTP, upload, and signing endpoints.
- Add object checksums and tamper-evident audit event chaining.
- Separate internal admin APIs from tenant-facing APIs.
