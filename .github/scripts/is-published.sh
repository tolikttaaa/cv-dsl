#!/usr/bin/env bash
# Prints true if a page or file of a published version exists and false if it
# does not. Fails if the server gives no clear answer, so that an outage is
# never mistaken for a version that still has to be uploaded.
#
# Usage: is-published.sh <url> <status-if-missing>
# Maven Central answers 404 for an unknown version, the Plugin Portal 400.
set -euo pipefail

url=$1
missing=$2

status=$(curl --silent --show-error --output /dev/null --write-out '%{http_code}' \
  --max-time 30 --retry 5 --retry-all-errors "$url") || status="no response"

case "$status" in
  200) echo true ;;
  "$missing") echo false ;;
  *)
    echo "::error::Cannot tell whether $url exists: $status. Try again later." >&2
    exit 1
    ;;
esac
