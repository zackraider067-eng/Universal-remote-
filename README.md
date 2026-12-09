# Universal IR Remote

An offline-first Android application for controlling infrared (IR) devices through a unified remote interface.

## Product decisions
- Android Native: Kotlin + Jetpack Compose.
- IR-only transport for the first release.
- Shared remote templates per device category; device-specific command profiles.
- Local-first operation. Internet is not required to transmit commands.
- Hardware capability is checked at runtime. Devices without an IR emitter remain able to browse the app but cannot transmit.

## Current development status
**Foundation / bootstrap** — project structure, Compose home screen, and initial IR hardware capability layer.

No device profile is marked as supported until its commands have been tested on real hardware.

## Build
Open this repository in Android Studio with Android SDK 36 and JDK 17, then sync Gradle and run the `app` configuration.

## Offline IR catalog

The Android CI build snapshots the `flipperdevices/IRDB` public catalog and bundles its
`.ir` files into the APK under `assets/ir_catalog`. The app can therefore browse the
bundled signal files without an internet connection. The upstream repository is MIT-licensed;
the original license is copied into the APK assets and documented in
`THIRD_PARTY_NOTICES.md`.

The current parser imports common NEC, NEC extended, Samsung32, Sony SIRC, and raw
timing records. Unsupported parsed protocols are not silently converted. Long raw
frames that exceed Android's per-transmission limit are omitted rather than truncated.
All imported profiles remain unverified until tested on real hardware.

## Important IR limitations
- Android's `ConsumerIrManager` sends IR patterns; it does not receive signals.
- Learning an existing physical remote requires a separate IR receiver accessory.
- Most devices do not report whether they received a command, so setup confirmation is user-driven.
- Air conditioners often require complete state frames rather than isolated button codes.

## Architecture
- `ui/`: Compose screens and reusable components.
- `hardware/ir/`: Android IR capability detection and transmission boundary.
- `domain/`: device categories and shared models.
- Future layers: Room persistence, code catalog, setup wizard, protocol encoders, and device profiles.
