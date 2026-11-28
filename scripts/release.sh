#!/bin/sh
# Cut a release: scripts/release.sh X.Y.Z
#
# From a clean, current trunk: creates release/X.Y.Z, bumps the version if it
# isn't X.Y.Z yet, dates the [Unreleased] changelog section, and commits
# "chore(release): X.Y.Z". Pushing the branch runs .github/workflows/release.yml,
# which builds, signs, tags vX.Y.Z and publishes the GitHub release. Never pushes.
set -eu
cd "$(dirname "$0")/.."
version=${1:?usage: scripts/release.sh X.Y.Z}
branch=release/$version
die() { echo "release.sh: $*" >&2; exit 1; }

echo "$version" | grep -Eq '^[0-9]+\.[0-9]+\.[0-9]+$' || die "not X.Y.Z: $version"
[ "$(git branch --show-current)" = trunk ] || die "not on trunk"
[ -z "$(git status --porcelain)" ] || die "working tree is not clean"
! git rev-parse -q --verify "refs/tags/v$version" >/dev/null || die "tag v$version exists"
! git rev-parse -q --verify "refs/heads/$branch" >/dev/null || die "branch $branch exists"
grep -q '^## \[Unreleased\]$' CHANGELOG.md || die "CHANGELOG.md has no [Unreleased] section"
[ -n "$(scripts/version.sh notes Unreleased)" ] || die "CHANGELOG.md [Unreleased] is empty"

git switch -c "$branch"
current=$(scripts/version.sh show | cut -d' ' -f1)
[ "$current" = "$version" ] || scripts/version.sh bump "$version"
sed -i "s/^## \[Unreleased\]$/## [Unreleased]\n\n## [$version] - $(date +%F)/" CHANGELOG.md
scripts/version.sh check "$version"

git commit -q -am "chore(release): $version"
echo "Release $version committed on $branch. Publish it with:"
echo "  git push origin $branch"
