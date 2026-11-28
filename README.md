# Stroke

A minimal Android launcher where every launch is a single stroke.

- **Press anywhere** on the home screen. The apps you're likeliest to want right now fan out above your thumb.
- **Slide onto one and let go** to launch it.
- **Slide further out** to the letter ring to swap in the apps under that letter, then slide back in to pick one. You never lift your finger.
- **Tap** to search. If only one app matches, it opens straight away.

Predictions are made on the device from your own launch history: recent launches count more, and so do launches at the same time of day. No permissions are needed.

## Build

```sh
./gradlew assembleDebug
```

Install the APK, open **Stroke** from your current launcher to try it, then pick it under *Settings → Apps → Default apps → Home app*.
