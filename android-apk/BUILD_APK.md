# Building the Hind Acc 10.0 Android APK

Because this workspace does not include the Android SDK / Gradle compiler, an `.apk` binary cannot be compiled directly here. All PWA assets (`manifest.json`, `sw.js`, and 192px/512px/maskable PNG icons) and the Capacitor config are ready so you can generate your Android `.apk` in minutes using any of the three options below.

---

## Option 1 — Easiest Cloud APK (PWABuilder, No Android Studio)

1. Upload these files from this project into your `https://a.dnk.co.in/` root folder on cPanel:
   - `index.html`
   - `api.php`
   - `manifest.json` (from `public/`)
   - `sw.js` (from `public/`)
   - `icon.svg`, `pwa-192x192.png`, `pwa-512x512.png`, `pwa-maskable-512x512.png`, `apple-touch-icon.png` (from `public/`)
2. Open **https://www.pwabuilder.com/** in your browser.
3. Enter `https://a.dnk.co.in/` and click **Start**.
4. Choose **Package for stores → Android → Generate Package**.
5. Download the ZIP — it contains your signed **`.apk`** (for direct sideloading on Android phones) and `.aab` (for Google Play Store).

---

## Option 2 — Local APK via Capacitor (Works Offline & Bundles `index.html`)

Requires Node.js + Android Studio on your computer:

```bash
mkdir hindacc-apk && cd hindacc-apk
npm init -y
npm install @capacitor/core @capacitor/cli @capacitor/android

# Copy capacitor.config.json from /android-apk/capacitor.config.json
# Create www/ and copy index.html + public/* into www/
mkdir www
cp ../index.html www/
cp ../public/* www/

npx cap add android
npx cap sync android
npx cap open android
```

Inside Android Studio: **Build → Build Bundle(s) / APK(s) → Build APK(s)**.  
Your `.apk` will be saved to `android/app/build/outputs/apk/debug/app-debug.apk`.

For a signed release APK, use **Build → Generate Signed Bundle / APK** in Android Studio.

---

## Option 3 — Instant Install on Android (No Build Needed)

1. Open `https://a.dnk.co.in/` in **Google Chrome** on Android.
2. Tap the **Install App** button on the Hind Acc 10.0 login screen (or inside the top-right Settings menu).
3. Chrome installs Hind Acc 10.0 directly to your home screen with its own full-screen app window and launcher icon.

On iPhone / iPad Safari: tap **Install on iPhone** (or Safari's **Share → Add to Home Screen**).
