# FakeANC Lab — Android prototype

**Important:** this is a microphone-input feasibility tester, not an ANC implementation.
It checks whether Android can access a microphone and reports its live input level.
It does not generate anti-noise, cancel environmental sound, or play microphone audio
back into the headphones.

## Why this first build is limited

Real ANC needs a reference microphone, an error microphone near the ear, a known
speaker-to-ear acoustic path, and sufficiently low and predictable processing latency.
A phone microphone alone is not an adequate error microphone at the eardrum. Simply
inverting microphone audio can increase sound exposure rather than cancel noise.

This first APK is deliberately limited to safe input-path verification. A later ANC
prototype should only be attempted after measuring the actual audio route and adding
appropriate near-ear error sensing and calibration.

## Build

The included GitHub Actions workflow builds a debug APK whenever code is pushed to
the `main` branch, or when manually started from the Actions tab.

Artifact name: `FakeANC-debug`

## Device

Designed for Android 8.0+ and targets Android 15 (API 35). It should install on the
Galaxy A16 5G running Android 16, subject to device/USB audio routing behavior.
