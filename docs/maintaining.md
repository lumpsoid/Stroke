# Maintaining Stroke

## Everyday

Work on a branch cut from `trunk`. CI (`.github/workflows/ci.yml`) runs lint,
unit tests and a debug build on every push and pull request.

## Version

The version lives in `app/build.gradle.kts`: `versionName` (X.Y.Z) and
`versionCode`, which must grow with every release. `scripts/version.sh show`
prints both. Note user-facing changes under `## [Unreleased]` in
`CHANGELOG.md` as they land.

## Release

```sh
git switch trunk
scripts/release.sh X.Y.Z     # cuts release/X.Y.Z, bumps, dates the changelog, commits
git push origin release/X.Y.Z
```

The push runs `.github/workflows/release.yml`. It checks that the branch name,
`versionName` and the changelog agree, runs the gates, builds and signs the
release APK, refuses a debug-signed one, and publishes `stroke-X.Y.Z.apk` and
`SHA256SUMS` as release `vX.Y.Z`, tagged on the pushed commit, with the
changelog section as notes. Then merge it back:

```sh
git switch trunk && git merge --no-ff release/X.Y.Z && git branch -d release/X.Y.Z
git fetch --tags origin && git push origin trunk && git push origin --delete release/X.Y.Z
```

If the workflow fails, fix it on the release branch and push again. A tag is
only created when the release publishes.

## Signing key

The release key is `release.jks` at the repo root. Its alias and passwords
are in `.env`. Both are gitignored. **Back both up in a password manager**:
without the key, no update can install over an existing install.

The release workflow reads the repository secrets `ANDROID_KEYSTORE_BASE64`,
`ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD`.
To build a signed release locally:

```sh
set -a; . ./.env; set +a
./gradlew assembleRelease
```

## Dependencies

Dependabot opens weekly grouped PRs for Gradle and GitHub Actions. The
Kotlin Gradle plugin and the Compose compiler plugin share a version and move
together.
