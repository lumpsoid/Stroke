# Stroke

A minimal Android launcher where every launch is a single stroke.

- **Press anywhere** on the home screen. The apps you're likeliest to want right now fan out above your thumb.
- **Slide onto one and let go** to launch it.
- **Slide further out** to the letter ring to swap in the apps under that letter, then slide back in to pick one. You never lift your finger.
- **Tap** to search. If only one app matches, it opens straight away.

Predictions are made on the device from your own launch history: recent launches count more, and so do launches at the same time of day. No permissions are needed.

## Install

Download `stroke-X.Y.Z.apk` from [Releases](https://github.com/lumpsoid/Stroke/releases) and check it against `SHA256SUMS` (`sha256sum -c SHA256SUMS`). Install it, open **Stroke** from your current launcher to try it, then pick it under *Settings → Apps → Default apps → Home app*.

## Build

```sh
./gradlew assembleDebug
```

The debug APK is in `app/build/outputs/apk/debug/`.

## License

MIT, see [LICENSE](LICENSE).
