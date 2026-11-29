# FakeANC Lab — Android prototype

Version 0.2 fixes the Kotlin compilation configuration that was missing in v0.1.

**Important:** this is a microphone-input feasibility tester, not an ANC implementation.
It checks whether Android can access a microphone and reports its live input level.
It does not generate anti-noise, cancel environmental sound, or play microphone audio
back into the headphones.

Real ANC needs a reference microphone, an error microphone near the ear, a known
speaker-to-ear acoustic path, and sufficiently low and predictable processing latency.
A phone microphone alone is not an adequate error microphone at the eardrum. Simply
inverting microphone audio can increase sound exposure rather than cancel noise.

The included GitHub Actions workflow builds a debug APK whenever code is pushed to
the `main` branch, or when manually started from the Actions tab.

Artifact name: `FakeANC-debug-v0.2`

Designed for Android 8.0+ and targets Android 15 (API 35), including the Galaxy A16 5G,
subject to device and USB audio routing behavior.
