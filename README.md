# RupeeBook · 0.1 pilot

Native Android app for reading supported Axis Bank, SBI Card, HDFC Bank and Union Bank of India SMS and app notification alerts, locally. The app has no server, network permission, analytics or cloud sync. It does not become the default Messages app. Synthetic end-to-end checks cover all four banks; real bank message wording still needs confirmation.

The dashboard has four top tabs below the logo: **Accounts** shows total captured spending in a bank-by-bank pie chart plus account-level flow (not a live balance), **Credit** shows incoming money and refunds, **Debit** shows outgoing and payment alerts, and **Upcoming** shows explicitly dated statement and autopay alerts. The headline amount rolls when a tab opens. Recurring subscriptions are not inferred from past purchases.

## Build from VS Code

1. Install a **JDK 17** and set **JAVA_HOME** to it. **java -version** should report Java 17 in your terminal.
2. Install **Android SDK Platform 35**, **Build-Tools 35.0.0** and **Platform-Tools**. The simplest setup is through **Android Studio → SDK Manager**; you can still edit and build the project in VS Code. Accept the SDK licenses there. Set **ANDROID_HOME** to the SDK directory and add its **platform-tools** folder to your PATH if you want to use **adb**.
3. Extract the ZIP and open the **RupeeBook** folder (the one containing **settings.gradle**) in VS Code. In its terminal:

   - Windows PowerShell: **.\gradlew.bat :app:assembleDebug :app:parserSmoke**
   - macOS/Linux: **./gradlew :app:assembleDebug :app:parserSmoke**

   If the launcher lost its executable bit on macOS/Linux, run **chmod +x gradlew** first. You can also use VS Code's **Terminal → Run Task** and pick a RupeeBook task.

The debug APK is **app/build/outputs/apk/debug/app-debug.apk**. Gradle may need internet to download the build tools and dependencies the first time. This is separate from the app itself, which runs offline. The project pins Gradle 8.11.1 and Android Gradle Plugin 8.9.2.

## Run on an emulator

Create and start an Android virtual device in Android Studio Device Manager. A hardware-accelerated Android 14 virtual device is a good test starting point. Use an emulator or another device where installation is permitted. Do not change Play Protect or a device management policy to install it.

With one emulator running, install with **adb -e install -r app/build/outputs/apk/debug/app-debug.apk**, then open RupeeBook from the launcher. This debug APK uses a local debug key and will not install over a pilot signed by another key. Use a fresh emulator rather than deleting a real device's app data.

## What to test next

- With SMS access denied, SMS inbox import and live SMS capture are unavailable. Notification capture is separate and works only if enabled in Android notification settings. No Android runtime permission beyond the SMS group should be requested.
- Notification access is a separate, optional Android setting. Read the in-app disclosure before opening it; Android's listener access is broad, while RupeeBook filters notification text on-device to the exact official app package names for Axis, SBI Card, HDFC Bank and Union ease.
- Send a synthetic supported transaction through an allowlisted app notification and confirm the extracted alert appears. Notifications from other packages must be ignored. RupeeBook does not save or log raw notification text.
- Deliver one synthetic transaction through both SMS and notification. Exact normalized text or matching bank, instrument, last four, kind and amount within five minutes should appear once. If a match is ambiguous, it should remain separate rather than being guessed.
- Seed the emulator inbox with synthetic alerts using one of the supported bank sender IDs. Plain numeric sender IDs are deliberately ignored. Examples: **AX-AXISBK**, **VM-SBICRD**, **HDFCBK**, **HDFCBN**, **VM-UNIONB**.
- Tap **Enable SMS access**, read the disclosure and allow SMS access on the test device. Confirm the two old supported messages for ₹50 and ₹30 produce ₹80.
- Return to the launcher without force-stopping RupeeBook. Inject a distinct ₹20 alert for the same card, reopen RupeeBook and check **Last live capture** and the ₹100 total. Reimport; it should add zero already-seen alerts and the total should stay ₹100.
- Use synthetic alert data only. A statement or autopay amount is a report from the SMS, not confirmation that money is still owed.

## Results so far

- The previously delivered signed pilot APK installed and launched on an Android 14 emulator.
- All 70 synthetic parser and source allowlist use cases passed across Axis Bank, SBI Card, HDFC Bank and Union Bank of India, including incoming money, repayments, dated autopay, unsupported senders and bank amount totals. See **TEST_REPORT.md** for the case list and emulator results.
- On an Android 14 emulator, synthetic SMS, allowlisted notification matching, incoming credit capture, ignored unsupported sources, and SMS reimport without double-counting were checked. No real bank account or message data was used.
- The work-managed phone blocked installation; its settings were not changed. Real notification and transaction SMS wording for all four banks still needs confirmation against those apps.
- The source ZIP does not contain the previous signing key, APK, emulator image, local database, or personal SMS.
- The four dashboard tabs were opened in the Android 14 emulator. The Credit tab showed the synthetic ₹725 incoming credit; Debit showed the ₹50 purchase; Upcoming showed an empty state when there were no dated future alerts. Accounts exposes the captured-flow graph and access controls.
- Synthetic emulator alerts across four banks were used to verify the pie chart and Credit/Debit bank breakdowns. See **TEST_REPORT.md** for the four-bank amounts and account identifiers.

See **AGENTS.md** for the coding handoff.
# RupeeBook
# RupeeBook
