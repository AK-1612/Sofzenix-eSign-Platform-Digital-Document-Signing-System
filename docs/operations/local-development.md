# Local Development

## Start Dependencies

```bash
docker compose up -d
```

Services:

- PostgreSQL: `localhost:5432`
- Redis: `localhost:6379`
- MinIO: `localhost:9000`
- MinIO Console: `localhost:9001`
- Mailpit SMTP: `localhost:1025`
- Mailpit UI: `localhost:8025`

## Backend

```bash
cd services/api
mvn spring-boot:run
```

## Frontend

```bash
cd apps/web
npm install
npm run dev
```

## Environment

Copy `.env.example` to `.env` for local overrides. Never commit real keys, OTP provider credentials, signing certificates, payment secrets, or webhook secrets.

## Auth Smoke Test

After starting PostgreSQL and the API, create the first organization admin:

```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "organizationName": "Acme Legal",
    "fullName": "Admin User",
    "email": "admin@example.com",
    "mobile": "+15551234567",
    "password": "change-me-now"
  }'
```

Use the returned `accessToken` as a bearer token for protected endpoints:

```bash
curl http://localhost:8080/api/v1/auth/me \
  -H "Authorization: Bearer <accessToken>"
```

Upload a PDF or DOCX document:

```bash
curl -X POST http://localhost:8080/api/v1/documents \
  -H "Authorization: Bearer <accessToken>" \
  -F "file=@/path/to/sample.pdf"
```

List documents for the authenticated organization:

```bash
curl http://localhost:8080/api/v1/documents \
  -H "Authorization: Bearer <accessToken>"
```

Create a signature request using an uploaded document id:

```bash
curl -X POST http://localhost:8080/api/v1/signature-requests \
  -H "Authorization: Bearer <accessToken>" \
  -H "Content-Type: application/json" \
  -d '{
    "documentId": "<documentId>",
    "signingMode": "SEQUENTIAL",
    "recipients": [
      { "name": "Signer One", "email": "signer1@example.com", "signingOrder": 1 },
      { "name": "Signer Two", "email": "signer2@example.com", "signingOrder": 2 }
    ]
  }'
```

For the local MVP, the create response includes a `signingToken` for each recipient. Use it to simulate a guest signer opening and completing the signing session:

```bash
curl http://localhost:8080/api/v1/signing-sessions/<signingToken>

curl -X POST http://localhost:8080/api/v1/signing-sessions/<signingToken>/complete
```

Or reject the request:

```bash
curl -X POST http://localhost:8080/api/v1/signing-sessions/<signingToken>/reject
```

View the document audit trail:

```bash
curl http://localhost:8080/api/v1/audit/documents/<documentId> \
  -H "Authorization: Bearer <accessToken>"
```

View dashboard metrics:

```bash
curl http://localhost:8080/api/v1/dashboard/summary \
  -H "Authorization: Bearer <accessToken>"
```
