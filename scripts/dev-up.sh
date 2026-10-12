#!/usr/bin/env bash
# dev-up.sh — Start all local infrastructure dependencies
# Usage: ./scripts/dev-up.sh
set -euo pipefail

echo "▶  Starting Postgres, Redis, MinIO, and Mailpit..."
docker compose up -d

echo "✔  Infrastructure running:"
echo "   PostgreSQL  → localhost:5432"
echo "   Redis       → localhost:6379"
echo "   MinIO       → http://localhost:9000  (console: http://localhost:9001)"
echo "   Mailpit     → http://localhost:8025  (SMTP: localhost:1025)"
echo ""
echo "   Start the API :  cd services/api && mvn spring-boot:run"
echo "   Start the web :  cd apps/web && npm run dev"
