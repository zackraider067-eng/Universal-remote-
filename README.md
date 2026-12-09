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
