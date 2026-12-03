## ScrollEd — Stops Doomscrolling

### Which APK should I download?

| APK | Installs from a browser? | What it blocks | Needs |
| --- | --- | --- | --- |
| **ScrollEd-Lite** ✅ recommended | Yes, on every phone | Whole Instagram / YouTube / TikTok during focus hours, with a short "Just checking DMs" pass (2 min, 5× a day by default) | Usage access + Display over other apps |
| **ScrollEd-Full** | Blocked by Play Protect in India and some other countries (see below) | Only Reels, Shorts and the TikTok feed — DMs keep working | Accessibility |

Both need Android 10+ and include note scanning, AI micro-quizzes, Study Reels, streaks and stats.
They can be installed side by side.

### Installing ScrollEd Lite
1. Download `ScrollEd-Lite-*.apk` below and open it.
2. If asked, allow your browser / Files app to "Install unknown apps".
3. If Play Protect says it hasn't seen the app before, tap **Scan app** and then **Install**.
4. Open ScrollEd Lite → finish the setup screen (Display over other apps, Usage access, Camera).
5. Allow **Battery: unrestricted** when asked. On Xiaomi / Redmi / POCO / Realme / Oppo / Vivo also open
   App info and turn on **Autostart** and **Display pop-up windows while running in background**.
6. Check **Settings → Shield status**: it should say *Running · last app seen: …*. Open Instagram, and it locks
   within about a second.

### Better note scanning
- Photos are now straightened and sized properly before reading.
- Tap the preview to focus, and use the flash button in dim light.
- For handwritten notes, add a free Gemini key in Settings → Quiz engine: the photo is then read by Gemini,
  which handles handwriting far better than on-device OCR. Without a key, on-device OCR is used.

### Why the Full APK shows "App blocked to protect your device"
In India (and Brazil, Singapore, Thailand and other pilot regions) Google Play Protect's *enhanced fraud
protection* automatically blocks any app installed from a browser, chat app or file manager if it declares
an **Accessibility** service — even when the app is safe. ScrollEd Full needs Accessibility to tell Reels
apart from DMs, so it hits this rule. ScrollEd Lite doesn't use Accessibility, so it isn't affected.

Ways to install ScrollEd Full:
- **With a computer (cleanest):** enable USB debugging, then run `adb install ScrollEd-Full-*.apk`.
  ADB installs are not blocked.
- **On the phone (your choice, at your own risk):** Play Store → profile icon → Play Protect → ⚙️ →
  turn off *Scan apps with Play Protect*, install the APK, then **turn it back on**. After installing,
  if the Accessibility switch is greyed out: App info → ⋮ → *Allow restricted settings*.
- **Long term:** a Google Play (or Play internal-testing) release removes this block for everyone.
