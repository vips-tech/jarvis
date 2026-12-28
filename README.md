# Jarvis for Realme P1 5G (Android 16)

## Build APK with GitHub Actions
1. Create a new **private** GitHub repository.
2. Upload the contents of this folder to the repository root (not the containing folder).
3. Open **Actions** → **Build Jarvis APK** → **Run workflow** (or push to `main`).
4. When the run finishes, open the run and download **Jarvis-Realme-debug-apk** under Artifacts.
5. Extract the ZIP and install `app-debug.apk` on your phone. You may need to allow installs from that browser/file manager.

## First setup
1. Open Jarvis and tap **Start Listening**. Grant microphone permission. Keep the persistent listening notification visible.
2. Tap **Enable Jarvis Accessibility** and enable Jarvis in Android Accessibility settings.
3. Say “Jarvis”. The prototype responds “Yes Boss”.
4. This first build recognises a combined phrase such as “Jarvis unlock phone”. It is not a production-grade always-on hotword engine; Android speech recognition may stop/restart or be restricted by the device's battery manager.

## Important Android security limits
- Android does not permit an app to bypass a PIN, password, pattern, biometric prompt, or other secure lock credential.
- `requestDismissKeyguard()` asks Android to dismiss the keyguard; it cannot guarantee dismissal. Accessibility swipe is only a best-effort gesture for a swipe-only lock screen.
- Android/Realme may block background activity launches or microphone use. Start listening while Jarvis is visible, and disable battery optimization only if the OS permits it.
- This project is an unsigned debug APK. Do not install APKs from repositories you do not trust.
