# FakeANC Lab — v0.3

This is a routing and microphone feasibility diagnostic, not an ANC implementation.

Scope:
- Requests the Galaxy phone's built-in microphone as the input.
- Measures its live input level in dBFS.
- Detects whether Android exposes a wired/USB headphone output.
- Shows the active input route when Android reports it.

It deliberately does not monitor microphone audio through the headphones, generate anti-noise, or claim to cancel sound. A phone microphone is not an ear-level error microphone, and naive live monitoring or phase inversion can create unsafe feedback or louder sound.

Build artifact: `FakeANC-debug-v0.3`
