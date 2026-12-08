#!/usr/bin/env sh
set -eu
BACKEND_URL="${BACKEND_URL:-http://localhost:8080}"
FRONTEND_URL="${FRONTEND_URL:-http://localhost:3000}"
command -v curl >/dev/null 2>&1 || { echo "curl est requis" >&2; exit 1; }
echo "==> Vérification de l'API"
health="$(curl --fail --silent --show-error "${BACKEND_URL}/api/health")"
printf '%s' "$health" | grep -q 'UP' || { echo "API non opérationnelle: $health" >&2; exit 1; }
echo "==> Vérification du frontend"
curl --fail --silent --show-error --output /dev/null "${FRONTEND_URL}/"
echo "Smoke test SmartCampus réussi."
