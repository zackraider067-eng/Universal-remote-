# Universal IR Remote

An offline-first native Android application for controlling infrared (IR) devices through a unified remote interface.

## Product decisions
- Kotlin + Jetpack Compose.
- IR-only transport for the first release.
- Device-specific remote profiles; no generic codes are guessed.
- Local-first operation. The installed app can browse and import its bundled signal catalog without internet.
- Hardware capability is checked at runtime. Devices without an IR emitter can browse profiles but cannot transmit.

## Offline IR catalog

A manually triggered GitHub Actions workflow downloads the public `Lucaslhm/Flipper-IRDB` database, filters candidate files using the upstream README's CC0 cutoff commit, creates a compressed `.ir` archive and searchable TSV index, then bundles both into the debug APK. The filter is conservative provenance screening, not a legal guarantee for every file. The installed app searches the index offline and extracts a selected profile locally. The catalog is refreshed whenever that workflow is run; it is not committed as a large binary asset.

The catalog covers TVs, air conditioners, receivers, audio/video equipment, fans, heaters, projectors, lighting, and many additional device categories. Coverage depends on the upstream community database; it is not a guarantee that every model or every unknown remote exists.

Supported parsed protocol families currently include NEC, NEC extended, NEC42, NEC42 extended, RC5, RC6, Samsung32, Sony SIRC (12/15/20-bit), Kaseikyo, RCA, and Pioneer, plus supported raw timing records. Unknown parsed protocols are skipped rather than translated into a different protocol. Raw frames outside Android's supported carrier-frequency or per-transmission duration range are omitted rather than altered.

All imported profiles remain unverified until the user tests them on the target device. See `THIRD_PARTY_NOTICES.md` and the license bundled in the APK assets.

## Important IR limitations
- Android's `ConsumerIrManager` sends IR patterns; it does not receive signals.
- Learning a physical remote requires a separate IR receiver accessory.
- Most devices do not report whether they received a command, so verification requires observing the target device.
- Air conditioners often require complete state frames rather than isolated button codes.
- Some phones do not contain an IR emitter; hardware availability is checked at runtime.

## Build
Open this repository in Android Studio with Android SDK 36 and JDK 17, then sync Gradle and run the `app` configuration.

## Architecture
- `ui/`: Compose screens.
- `hardware/ir/`: Android IR capability detection and transmission.
- `domain/`: device categories, profiles, protocol encoders, and validation.
- `data/catalog/`: offline catalog import and parsing.
