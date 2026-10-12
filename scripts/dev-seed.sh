#!/usr/bin/env bash
# dev-seed.sh — Register a demo organization and admin user, then print the JWT.
# Requires: curl, jq, a running API at localhost:8080
# Usage: ./scripts/dev-seed.sh
set -euo pipefail

API="http://localhost:8080/api/v1"

echo "▶  Registering demo organization..."
RESPONSE=$(curl -sf -X POST "$API/auth/register" \
  -H "Content-Type: application/json" \
  -d '{
    "organizationName": "Demo Corp",
    "fullName": "Demo Admin",
    "email": "admin@demo.sofzenix.dev",
    "password": "demo1234!"
  }') || {
  echo "✖  Registration failed — API may not be running or email already exists."
  exit 1
}

TOKEN=$(echo "$RESPONSE" | jq -r '.accessToken')
ORG=$(echo "$RESPONSE" | jq -r '.user.organizationName')
EMAIL=$(echo "$RESPONSE" | jq -r '.user.email')

echo "✔  Created organization: $ORG"
echo "   Email   : $EMAIL"
echo "   Password: demo1234!"
echo "   Token   : $TOKEN"
echo ""
echo "   You can now log in at http://localhost:3000/login"
