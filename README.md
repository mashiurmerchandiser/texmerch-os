# TEXMERCH OS
*The Professional Textile & Merchandising Experience.*

A native Android launcher (Kotlin, Jetpack Compose, Material 3, Room, DataStore, Glance, WorkManager). Android 10+.

## Verification status (read first)
| Check | Status |
|---|---|
| Unit tests for calculators, AQL, T&A, summaries (`DomainTest.kt`) | 9/9 passed (Kotlin 2.0.21, with a minimal JUnit stand-in) |
| Kotlin syntax, XML well-formedness, drawable/glyph references | Passed |
| **Full Android compile (Gradle)** | **Not run**: the authoring environment had no Android SDK access |
| **APK built / tested on a device** | **No** |

Expect that the first Gradle build may report compile errors. Send the log back to get them fixed.

## Architecture
```
UI (Compose)         MainActivity → HomeScreen / Drawer / module screens
State                MainViewModel (StateFlow, simple route stack)
Domain (pure Kotlin) Calculators, Trackers, Summaries, TnaPlan, Knowledge  ← unit tested
Data                 Room (records, home_items) · DataStore (settings) · LauncherApps · Open-Meteo · your AI relay
Background           WorkManager daily digest · 6 Glance widgets
```
All thirteen trackers share one schema definition (`domain/Trackers.kt`) and one editor, so adding a field is one line.

```
texmerch-os/
├─ .github/workflows/build.yml      cloud build of the APK
├─ settings.gradle.kts, build.gradle.kts, gradle.properties, gradlew
├─ gradle/libs.versions.toml, gradle/wrapper/
├─ server/server.py                 optional AI relay
└─ app/
   ├─ build.gradle.kts
   └─ src/
      ├─ main/AndroidManifest.xml, res/ (icons, themes, widget info)
      ├─ main/java/com/texmerch/os/
      │  ├─ MainActivity.kt, TexmerchApp.kt
      │  ├─ domain/  data/  work/  widget/
      │  └─ ui/ (MainViewModel, Common, Wallpaper, theme/, home/, modules/)
      └─ test/java/com/texmerch/os/DomainTest.kt
```

## Build the debug APK
### A. In the cloud (no PC software)
1. Create a GitHub repository (private is fine).
2. Upload the **contents** of this folder, including the hidden `.github` folder, so `settings.gradle.kts` is at the top level.
3. Open **Actions → Build APK**. It runs on push, or press *Run workflow*.
4. Download the `texmerch-os-debug-apk` artifact and unzip it to get `app-debug.apk`.

### B. Android Studio
1. Install a current Android Studio. Open this folder and let Gradle sync (JDK 17 or later; install SDK 35 if asked).
2. **Build → Build APK(s)**, or run `./gradlew testDebugUnitTest assembleDebug` (Windows: `gradlew.bat ...`).
3. Output: `app/build/outputs/apk/debug/app-debug.apk`.

## Signed release APK
1. Create a key once, and back it up. Losing it means you cannot update the installed app.
   `keytool -genkeypair -v -keystore texmerch.jks -alias texmerch -keyalg RSA -keysize 4096 -validity 10000`
2. Create `keystore.properties` next to `settings.gradle.kts` (already git-ignored):
   ```
   storeFile=texmerch.jks
   storePassword=YOUR_PASSWORD
   keyAlias=texmerch
   keyPassword=YOUR_PASSWORD
   ```
3. `./gradlew assembleRelease` → `app/build/outputs/apk/release/app-release.apk`.

Without `keystore.properties` the release APK is unsigned and will not install. Code shrinking is off. Publishing on Google Play needs further work (current target SDK level, privacy policy, AAB).

## Install on your phone
1. Copy the APK to the phone and open it in the Files app.
2. When asked, allow that app to **Install unknown apps**, then tap Install.
3. Open TEXMERCH OS, finish onboarding and choose **Set as default launcher**.
4. To go back: Settings → Apps → Default apps → Home app.

With USB debugging: `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
A debug APK and a release APK use different keys; uninstall one before installing the other (back up first). Each cloud debug build also gets a new debug key, so use a signed release for daily use.

## Using it
- **Long-press empty space** or tap *Customise*: apps, textile shortcuts, widgets, wallpaper, pages, cards.
- **Long-press a shortcut**: move, rename, change icon, app info, remove.
- **Swipe up / down, double-tap**: configurable in Settings.
- **Widgets**: add from Customise → Add widget (TEXMERCH widgets are listed first).
- **T&A**: save a style with a ship date, then tap *Create T&A*.

## Device test checklist
Set as default and press Home · reboot · install and remove an app · add each widget · add a third-party widget with a setup screen · rotate · dark and light · work profile · backup then restore · turn reminders on · weather with and without network.

## Optional AI assistant
Run `server/server.py` behind HTTPS with `ANTHROPIC_API_KEY` and `APP_TOKEN` set, then enter `https://your-host/ask` and the token in Settings. The model API key stays on the server. API use is billed by the provider. Add rate limiting before sharing the address.

## Limits
- Themed icons apply inside TEXMERCH OS only; Android does not let a launcher replace system icons elsewhere.
- Shortcuts are reordered from a menu, not by drag and drop. Widgets use their default height.
- No notification badges, and "Add to home screen" requests from other apps are not accepted.
- On some manufacturer skins, third-party launchers get weaker gesture-navigation animations.
- Reminders are one daily digest and can arrive late under battery saving.
- Backups are unencrypted JSON and do not include placed widgets, pinned documents, the wallpaper photo or the AI token.
- Weather uses Open-Meteo, free for non-commercial use; check their terms before commercial distribution.
- Colour names are original and not affiliated with Pantone. Standards and reference text are summaries; verify before production decisions. Have a native speaker review the Bangla terms.
