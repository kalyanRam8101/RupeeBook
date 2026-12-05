# RupeeBook · 0.1 pilot

Native Android app for reading supported Axis Bank and SBI Card SMS alerts, locally. The app has no server, network permission, analytics or cloud sync. It does not become the default Messages app. The SMS permission and actual capture behavior still need an end-to-end device check.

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

- With access denied, nothing is imported. No permission other than Android's SMS group should be requested.
- Seed the emulator inbox with synthetic alerts using an Axis or SBI bank sender ID. Plain numeric sender IDs are deliberately ignored. Example sender: **AX-AXISBK**. Example body: **INR 50 spent on Axis Credit Card XX4535 at Test Shop.**
- Tap **Enable SMS access**, read the disclosure and allow SMS access on the test device. Confirm the two old supported messages for ₹50 and ₹30 produce ₹80.
- Return to the launcher without force-stopping RupeeBook. Inject a distinct ₹20 alert for the same card, reopen RupeeBook and check **Last live capture** and the ₹100 total. Reimport; it should add zero already-seen alerts and the total should stay ₹100.
- Use synthetic alert data only. A statement or autopay amount is a report from the SMS, not confirmation that money is still owed.

## Results so far

- The previously delivered signed pilot APK installed and launched on an Android 14 emulator.
- Synthetic parser tests passed, including ₹50 + ₹30 + ₹20 = ₹100. The database's exact duplicate and repayment exclusion were also checked with synthetic records.
- The emulator's own System UI froze before the permission flow could be completed. Inbox import and live receipt are not verified yet. The work-managed phone blocked installation; its settings were not changed.
- The source ZIP does not contain the previous signing key, APK, emulator image, local database, or personal SMS.

See **AGENTS.md** for the coding handoff.
