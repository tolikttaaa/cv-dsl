#!/usr/bin/env bash
# Checks that a local Maven repository holds the complete release and that every
# file is signed by the key with the given fingerprint. The public key comes
# from the keyserver that Maven Central reads.
#
# Usage: verify-artifacts.sh <repository-directory> <version> <fingerprint> [public-key-file]
set -euo pipefail

repository=$1
version=$2
fingerprint=$3
public_key=${4:-}

library="$repository/io/github/tolikttaaa/cv-dsl/$version/cv-dsl-$version"
marker=io.github.tolikttaaa.cv-dsl.gradle.plugin
expected=(
  "$library.jar"
  "$library-sources.jar"
  "$library-javadoc.jar"
  "$library.pom"
  "$library.module"
  "$repository/io/github/tolikttaaa/cv-dsl/$marker/$version/$marker-$version.pom"
)

GNUPGHOME=$(mktemp -d)
export GNUPGHOME
trap 'gpgconf --kill all; rm -rf "$GNUPGHOME"' EXIT

if [[ -z "$public_key" ]]; then
  public_key="$GNUPGHOME/public-key.asc"
  curl --silent --show-error --fail --retry 3 --output "$public_key" \
    "https://keyserver.ubuntu.com/pks/lookup?op=get&options=mr&search=0x$fingerprint"
fi
gpg --batch --quiet --import "$public_key"

# VALIDSIG alone is not enough: gpg also reports it for an expired or revoked
# key, but GOODSIG only for a usable one.
has_good_signature() {
  local status
  status=$(gpg --batch --status-fd 1 --verify "$1.asc" "$1" 2>/dev/null) || return 1
  grep -q '^\[GNUPG:\] GOODSIG ' <<<"$status" &&
    grep -q "^\[GNUPG:\] VALIDSIG .*$fingerprint\$" <<<"$status"
}

failures=0
fail() {
  echo "::error::$1"
  failures=$((failures + 1))
}

for artifact in "${expected[@]}"; do
  [[ -f "$artifact" ]] || fail "Missing: $artifact"
done

# A file instead of a pipe: set -e does not notice when find fails in a pipe.
find "$repository" -type f \( -name '*.jar' -o -name '*.pom' -o -name '*.module' \) \
  -print0 > "$GNUPGHOME/artifacts"
while IFS= read -r -d '' artifact; do
  if [[ ! -f "$artifact.asc" ]]; then
    fail "Not signed: $artifact"
  elif ! has_good_signature "$artifact"; then
    fail "No valid signature by $fingerprint: $artifact"
  fi
done < "$GNUPGHOME/artifacts"

if [[ -f "$library-javadoc.jar" ]] && ! unzip -l "$library-javadoc.jar" index.html >/dev/null; then
  fail "No API documentation in $library-javadoc.jar"
fi

((failures == 0)) || exit 1
echo "The release is complete and signed by $fingerprint."
