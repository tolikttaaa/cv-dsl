#!/usr/bin/env bash
# Prints true if a page or file of a published version exists and false if it
# does not. Fails if the server gives no clear answer, so that an outage is
# never mistaken for a version that still has to be uploaded.
#
# Usage: is-published.sh <url>
set -euo pipefail

status=$(curl --silent --show-error --output /dev/null --write-out '%{http_code}' \
  --max-time 30 --retry 5 --retry-all-errors "$1") || status="no response"

case "$status" in
  200) echo true ;;
  # The Plugin Portal answers 400 for an unknown version, Maven Central 404.
  400 | 404) echo false ;;
  *)
    echo "::error::Cannot tell whether $1 exists: $status. Try again later." >&2
    exit 1
    ;;
esac
