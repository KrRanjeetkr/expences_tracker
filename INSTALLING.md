# Installing Kharcha (RupeeLedger) on a test phone

This build reads bank SMS, so when you install the APK from outside the Play Store,
**Google Play Protect may show "App blocked" or "Blocked by Play Protect"** and stop the
install. This is expected for an SMS app installed from a file — it is not a virus and
nothing is wrong with the app. Follow the steps below to install it anyway.

---

## 1. Allow installing from this source

If you see *"For your security, your phone is not allowed to install unknown apps"*:

1. Tap **Settings** on that dialog.
2. Turn on **Allow from this source** for the app you're installing from
   (Files, Chrome, Drive, WhatsApp, etc.).
3. Go **Back** and tap **Install** again.

---

## 2. Get past the "App blocked" / Play Protect screen

### Most phones (stock Android, Pixel, Motorola, Nokia…)

1. When **"App blocked"** or **"Blocked by Play Protect"** appears, tap **More details**.
2. Tap **Install anyway** (sometimes **Install without scanning**).
3. If prompted to send the app to Google, you can tap **Don't send**.

### If there is no "Install anyway" option

Turn Play Protect off, install, then turn it back on:

1. Open the **Play Store**.
2. Tap your **profile icon** (top right) → **Play Protect**.
3. Tap the **⚙ settings icon** (top right).
4. Turn **off** *"Scan apps with Play Protect"*.
5. Install the APK.
6. **Turn Play Protect back on** after the app is installed.

---

## 3. Phone-specific extra steps

### Xiaomi / Redmi / POCO (MIUI / HyperOS)
- During install you may see *"Scan before installing"* — tap **Install anyway** / **Cancel scan**.
- If it still blocks: **Settings → Privacy protection → Special permissions →
  Install unknown apps** (or **Settings → Apps → Permissions**) and allow the source app.
- Optional: **Settings → Passwords & security → Privacy → Enhanced malware scan** → turn off while installing.

### Samsung (One UI)
- If **Auto Blocker** is on: **Settings → Security and privacy → Auto Blocker → turn off**, install, then turn back on.
- Allow the source under **Settings → Apps → ⋮ → Special access → Install unknown apps**.

### Oppo / Realme / OnePlus (ColorOS / OxygenOS)
- Disable **"Scan installation packages"** / payment-protection scan in Security settings during install.
- Allow unknown apps for the source app as above.

### Vivo / iQOO (Funtouch OS)
- Turn off **"Internet session / install check"** in the **i Manager** / Security app during install.

---

## 4. If it still won't install

Check these, in order:

- **"App not installed" (not "blocked")** → a different version signed with another key is
  already installed. Uninstall the old one first, then install again.
- **Android version too old** → this build needs **Android 8.0 (API 26)** or newer.
- **Download got corrupted** → re-download the APK and retry.

---

## Note for distribution

Getting past Play Protect by hand is fine for **testers**, but you cannot ask every real
user to do it. For a build that installs on any phone without this screen, use a version
**without the SMS permissions** (bank messages are pasted/shared into the app instead).
Ask the developer for the no-SMS build if you need to hand it to non-technical users.
