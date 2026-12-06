# RupeeBook development handoff

Kalyan is developing an offline personal finance dashboard for an Android phone. This folder is the Java 0.1 pilot, not a React rewrite or a production release.

## Non-negotiables

- All runtime processing and storage is on-device. No INTERNET permission, backend, cloud sync, third-party analytics, or bank APIs.
- Keep the existing default Messages app and ask for only the Android SMS permissions needed for import and receipt. Explain them before requesting. Notification access is separate and optional: explain Android's broad listener capability first, then filter notification text to the exact official Axis Mobile, SBI Card, HDFC Bank and Union ease packages before reading it. Do not bypass Android protections or work-device policy.
- Do not retain or log raw SMS, notification text, OTPs, full card numbers or personal messages. Use synthetic messages in tests and screenshots.
- Supported sources are Axis Bank, SBI Card, HDFC Bank and Union Bank of India. The app is a view of supported alerts, not a live bank balance or payment app. Real message templates need validation; synthetic parser cases do not establish real-bank coverage. When matching is uncertain, show the alert as needing review; do not guess.
- Do not publish or push the repository anywhere unless Kalyan explicitly asks. RupeeBook is a pilot label; if publishing is separately requested, consider RupeeDocket only after name checks, and handle Play SMS permissions separately.

## Project map

- MainActivity.java: native dashboard, SMS consent/permission flow, and notification-access disclosure.
- Store.java: SQLite, SMS inbox import, and exact/cross-source alert deduplication.
- Incoming.java: Android SMS_RECEIVED handler for new alerts.
- BankNotificationListener.java and BankNotificationAccess.java: optional notification listener, package allowlist and access status.
- Parser.java: supported bank senders and text patterns, verified by tests/ParserSmoke.java.
- AndroidManifest.xml: app entry point, SMS receiver, SMS runtime permissions, protected notification-listener service, backup disabled.

## Next steps

1. Confirm the baseline build and parser tests with **./gradlew :app:assembleDebug :app:parserSmoke** (use **.\gradlew.bat** on Windows).
2. Verify all device flows from README on a hardware-accelerated emulator for all four supported banks: historical import, live SMS and notification capture while the app is in the background, reimport without double-counting, and cross-source deduplication. Do not treat sample-mode UI or Java unit tests as proof of Android capture behavior. Test matched and ambiguous instruments, repayment exclusion, and dated due alerts when extending the coverage.
3. Kalyan is considering a more interactive UI. If requested, prefer bundling a local React dashboard while keeping the native SMS and storage logic. Do not add a network dependency or load remote pages, and expose only the derived fields needed by the UI. The original APK was about 37 KB; React is a UX choice, not a likely size reduction.
