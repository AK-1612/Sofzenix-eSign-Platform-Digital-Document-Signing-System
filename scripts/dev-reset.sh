#!/usr/bin/env bash
# dev-reset.sh — Wipe all local volumes and restart infrastructure from scratch.
# WARNING: This deletes all persisted Postgres and MinIO data.
# Usage: ./scripts/dev-reset.sh
set -euo pipefail

echo "⚠  This will delete all local database and storage volumes."
read -p "Type 'yes' to continue: " CONFIRM
if [ "$CONFIRM" != "yes" ]; then
  echo "Aborted."
  exit 0
fi

echo "▶  Stopping and removing containers + volumes..."
docker compose down -v

echo "▶  Restarting infrastructure..."
docker compose up -d

echo "✔  Clean slate. Flyway migrations will run on next API startup."
