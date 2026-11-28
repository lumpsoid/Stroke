#!/bin/sh
# The app version lives in app/build.gradle.kts (versionName, versionCode);
# CHANGELOG.md holds one "## [X.Y.Z] - date" section per release.
#
#   scripts/version.sh show          print "versionName (versionCode)"
#   scripts/version.sh check X.Y.Z   versionName is X.Y.Z and the changelog has its section
#   scripts/version.sh notes X.Y.Z   print the changelog section's body
#   scripts/version.sh bump X.Y.Z    set versionName, versionCode += 1
set -eu
cd "$(dirname "$0")/.."
gradle=app/build.gradle.kts
changelog=CHANGELOG.md

name() { sed -n 's/^ *versionName = "\(.*\)"$/\1/p' "$gradle"; }
code() { sed -n 's/^ *versionCode = \([0-9]*\)$/\1/p' "$gradle"; }
die() { echo "version.sh: $*" >&2; exit 1; }
semver() { echo "$1" | grep -Eq '^[0-9]+\.[0-9]+\.[0-9]+$' || die "not X.Y.Z: $1"; }

notes() {
  awk -v v="$1" '
    index($0, "## [" v "]") == 1 { on = 1; next }
    on && /^## \[/ { exit }
    on { print }
  ' "$changelog" | sed '/./,$!d'
}

case "${1:-}" in
  show) echo "$(name) ($(code))" ;;
  check)
    semver "${2:?version}"
    [ "$(name)" = "$2" ] || die "versionName is $(name), not $2"
    grep -q "^## \[$2\] - " "$changelog" || die "$changelog has no dated [$2] section"
    [ -n "$(notes "$2")" ] || die "$changelog section [$2] is empty"
    ;;
  notes) notes "${2:?version}" ;;
  bump)
    semver "${2:?version}"
    next=$(( $(code) + 1 ))
    sed -i "s/^\( *versionName = \)\".*\"$/\1\"$2\"/; s/^\( *versionCode = \)[0-9]*$/\1$next/" "$gradle"
    echo "$(name) ($(code))"
    ;;
  *) sed -n '5,8s/^# *//p' "$0" >&2; exit 2 ;;
esac
