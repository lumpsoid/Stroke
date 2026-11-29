# Changelog

All notable changes to this project are documented here. The format is based
on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project
uses [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Fixed

- Sliding back in from the letter ring is easier: a letter's apps now fan out
  towards it, so its likeliest app sits straight in from the letter instead of
  across the neighbouring letters.

### Added

- While a letter is picked, its apps also show in a row across the top of the
  screen, where the thumb doesn't cover them.

## [0.1.1] - 2026-11-28

### Fixed

- The letter ring now fits on screen: on narrow phones and near the edges it
  narrows to the part that's visible instead of running off the sides.

## [0.1.0] - 2026-11-28

### Added

- Home screen launcher: press anywhere and the apps you're likeliest to want
  fan out above your thumb; slide onto one and let go to launch it.
- Letter ring: slide further out to swap in the apps under a letter, then
  slide back in to pick one, without lifting your finger.
- Tap to search; a single match opens straight away.
- On-device predictions from your launch history, weighted by recency and
  time of day. No permissions needed.
