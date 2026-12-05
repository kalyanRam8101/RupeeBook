# RupeeBook development handoff

Kalyan is developing an offline personal finance dashboard for an Android phone. This folder is the Java 0.1 pilot, not a React rewrite or a production release.

## Non-negotiables

- All runtime processing and storage is on-device. No INTERNET permission, backend, cloud sync, third-party analytics, or bank APIs.
- Keep the existing default Messages app and ask for only the Android SMS permissions needed for import and receipt. Explain them before requesting. Do not bypass Android protections or work-device policy.
- Do not retain or log raw SMS, OTPs, full card numbers or personal messages. Use synthetic messages in tests and screenshots.
- Start with Axis Bank and SBI Card. The app is a view of supported alerts, not a live bank balance or payment app. When matching is uncertain, show the alert as needing review; do not guess.
- Do not publish or push the repository anywhere unless Kalyan explicitly asks. RupeeBook is a pilot label; if publishing is separately requested, consider RupeeDocket only after name checks, and handle Play SMS permissions separately.

## Project map

- MainActivity.java: native dashboard and SMS consent/permission flow.
- Store.java: SQLite, SMS inbox import, and exact deduplication.
- Incoming.java: Android SMS_RECEIVED handler for new alerts.
- Parser.java: supported bank senders and text patterns, verified by tests/ParserSmoke.java.
- AndroidManifest.xml: app entry point, receiver, SMS-only permissions, backup disabled.

## Next steps

1. Confirm the baseline build and parser tests with **./gradlew :app:assembleDebug :app:parserSmoke** (use **.\gradlew.bat** on Windows).
2. Verify all three device flows from README on a hardware-accelerated emulator: historical import, live capture while the app is in the background, and reimport without double-counting. Do not treat sample-mode UI or Java unit tests as proof of Android SMS behavior. Test matched and ambiguous instruments, repayment exclusion, and dated due alerts when extending the coverage.
3. Kalyan is considering a more interactive UI. If requested, prefer bundling a local React dashboard while keeping the native SMS and storage logic. Do not add a network dependency or load remote pages, and expose only the derived fields needed by the UI. The original APK was about 37 KB; React is a UX choice, not a likely size reduction.
