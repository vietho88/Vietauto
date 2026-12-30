# TubeHaus in VietAuto

The Android and shared sources are from [TubeHaus Android 3.1.0 by biolend83](https://github.com/biolend83/tubehaus/tree/710175be35a24c882d6ed81f869dfc3887453c77), commit `710175be35a24c882d6ed81f869dfc3887453c77` on the android-app branch. See [GPL v3](LICENSE), the font license in common/fonts and the license notices in common/sabr and common/ejs.

VietAuto modifications on 2026-12-29 include the Android library build, CarTube host, PCM audio output, car search keyboard, Vietnamese first-run defaults, Kotlin and Compose compatibility changes and disabling standalone APK updates. VietAuto hosts the Compose view in its own car presentation. The library manifest does not register a TubeHaus activity, notification service or background jobs. Some phone-only settings, file pickers, casting and background services are unavailable in this embedded view.

Beta 4 clamps the end padding for Shorts and other shelf headings on wide touch displays. Run `:tubehaus:testDebugUnitTest` for the padding regression tests.

Build from VietAuto using Gradle with JDK 21. The host entry points are TubeHome.kt and CarRuntime.kt. No credentials, subscriptions, viewing history or profiles from another installation are bundled.
