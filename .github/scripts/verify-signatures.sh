#!/usr/bin/env bash
# Checks that every artifact in a local Maven repository is signed by the key
# with the given fingerprint, using the public key from the keyserver that
# Maven Central reads.
#
# Usage: verify-signatures.sh <repository-directory> <fingerprint> [public-key-file]
set -euo pipefail

repository=$1
fingerprint=$2
public_key=${3:-}

GNUPGHOME=$(mktemp -d)
export GNUPGHOME
trap 'gpgconf --kill all; rm -rf "$GNUPGHOME"' EXIT

if [[ -z "$public_key" ]]; then
  public_key="$GNUPGHOME/public-key.asc"
  curl --silent --show-error --fail --retry 3 --output "$public_key" \
    "https://keyserver.ubuntu.com/pks/lookup?op=get&options=mr&search=0x$fingerprint"
fi
gpg --batch --quiet --import "$public_key"

artifacts=0
failures=0
while IFS= read -r -d '' artifact; do
  artifacts=$((artifacts + 1))
  if [[ ! -f "$artifact.asc" ]]; then
    echo "::error::Not signed: $artifact"
    failures=$((failures + 1))
  elif ! gpg --batch --status-fd 1 --verify "$artifact.asc" "$artifact" 2>/dev/null |
    grep -q "^\[GNUPG:\] VALIDSIG .*$fingerprint\$"; then
    echo "::error::Not signed by $fingerprint: $artifact"
    failures=$((failures + 1))
  fi
done < <(find "$repository" -type f \( -name '*.jar' -o -name '*.pom' -o -name '*.module' \) -print0)

if ((artifacts == 0)); then
  echo "::error::No artifacts found in $repository"
  exit 1
fi
((failures == 0)) || exit 1
echo "All $artifacts artifacts are signed by $fingerprint."
