# Kharcha: Google Play Store par publish karne ke steps

Status (29 Dec 2026): app release build mein test ho chuka hai. targetSdk 36 hai, lint mein 0 errors hain, aur 52 tests pass hain. Neeche wale steps aapko khud karne honge, kyunki inme aapka account, password ya payment lagta hai.

---

## 0. SMS ke saath publish (tay hua: 29 Dec 2026)

Play par **`smsSync`** build jaayega, package **`com.rupeeledger.app`**, aur usme bank SMS padhne ki suvidha rahegi. `playStore` build (bina SMS) sirf backup plan hai: agar Google SMS permission mana kar de, toh wahi package bina SMS ke bhej sakte hain.

App mein Google ki "prominent disclosure" shart poori ki gayi hai. Android ke SMS popup se **pehle** app apni screen dikhata hai, **"Let Kharcha read bank SMS?"**, jisme likha hai ki kya padha jaata hai, kyun, aur kahin bheja nahi jaata. "Not now" dabane par app dobara apne aap nahi poochhta.

### Install-time par app block nahi hoga (confusion na ho)

Aksar yeh sawaal aata hai ki SMS permission ki wajah se app install karte waqt block ho jaayega. **Nahi hoga.** Do alag cheezein hain:

- **Phone par install (runtime permissions):** Android 6.0+ mein `READ_SMS`/`RECEIVE_SMS` jaise "dangerous" permissions install ke time grant hi nahi hote. App chup-chaap install ho jaata hai — koi permission screen install par nahi aati. SMS access baad mein, feature pehli baar use karte waqt, in-app disclosure ke baad maanga jaata hai.
- **Play se install (approved app):** Google review approve karke publish kar de, toh Play se install bilkul normal hai. Play Protect bhi Play-se-aaye app ko trust karta hai.

**Asli gate install nahi, review hai.** Block hone ka risk Play Console review par hai — agar Google "SMS-based money management" declaration reject kar de, toh smsSync build Play par nahi aayega. Usi case ke liye `playStore` flavor (bina SMS, same package) fallback rakha hua hai.

> Note: Agar app Play ke bahar (direct APK/sideload) install karein, toh Play Protect ek warning dikha *sakta* hai, par wo bhi hard block nahi — user "Install anyway" kar sakta hai. Play se aaye toh yeh bhi nahi hota.

### Permissions Declaration Form (Play Console → App content → Sensitive permissions)

- **Core functionality:** SMS-based money management
- **Description (English mein, copy kar sakte hain):**

  > Kharcha is a personal expense tracker. It reads SMS sent by banks, card issuers and UPI apps to automatically record the user's payments and income (amount, date, merchant, bank, last digits of the account or card, and reference number). This is the app's core feature: users see their spending, budgets, alerts and daily/weekly/monthly summaries without typing each transaction. RECEIVE_SMS adds a payment as soon as the bank SMS arrives; READ_SMS picks up bank messages received since installation that were missed while the app was not running. Messages are processed only on the device. The SMS text is never stored, uploaded or shared; only the resulting entry is saved locally and, if the user signs in, backed up to the user's own Google Drive app-data folder. Non-financial messages and OTPs are ignored. The user is shown an in-app disclosure before the permission request and can decline and add entries manually.

- **Demo video** (YouTube unlisted link, 1–2 minute; phone ki screen recording kaafi hai):
  1. App kholiye, Google se login kijiye.
  2. "Let Kharcha read bank SMS?" screen dikhaiye, phir **Allow**, phir Android ka popup.
  3. Ek asli UPI ya card payment kijiye (₹1 bhi chalega). Bank SMS aate hi Kharcha ka notification aur nayi entry dikhaiye.
  4. Stats ya Activity mein woh entry dikhaiye.

## 1. Upload key banaiye (sirf ek baar, password aap chunein)

PowerShell mein:

```powershell
& "D:\Android SetUp\android\jbr\bin\keytool.exe" -genkeypair -v -keystore D:\Figma\kharcha-upload.jks -alias kharcha -keyalg RSA -keysize 2048 -validity 10000
```

Phir `D:\Figma\keystore.properties` file banaiye:

```
storeFile=kharcha-upload.jks
storePassword=AAPKA_PASSWORD
keyAlias=kharcha
keyPassword=AAPKA_PASSWORD
```

**Yeh dono files kabhi share na karein, aur inka backup alag jagah rakhein.** Key kho gayi toh app update nahi kar paayenge (Play support se key reset karwani padegi).

Iske baad release file banaiye:

```powershell
.\gradlew.bat :app:bundleSmsSyncRelease
```

File `app\build\outputs\bundle\smsSyncRelease\app-smsSync-release.aab` mein banegi. Play Console mein yahi upload karni hai.

---

## 2. Play Console account

1. https://play.google.com/console par developer account banaiye. Ek baar ki fees $25 hai, aur identity verification hota hai.
2. **Naye personal account ka niyam:** production mein daalne se pehle **closed testing mein kam se kam 12 testers, lagatar 14 din** chahiye. Company (organisation) account par yeh niyam nahi hai.

---

## 3. Google Sign-in ko release ke liye chalu karna (zaroori)

Abhi Google login sirf debug key par chalta hai. Release ke liye:

1. Play Console → app → **Setup → App signing** se **App signing key SHA-1** copy kijiye.
2. Google Cloud Console (project "Kharcha") → **Clients → Create client → Android**:
   - Package: `com.rupeeledger.app`
   - SHA-1: upar wala App signing SHA-1
3. Upload key ke SHA-1 ka bhi ek client banaiye (internal testing ke liye):
   ```powershell
   & "D:\Android SetUp\android\jbr\bin\keytool.exe" -list -v -keystore D:\Figma\kharcha-upload.jks -alias kharcha
   ```
4. **OAuth consent screen → Audience → Publish app**, taaki "Testing" se "In production" ho jaaye. Tabhi har user login kar paayega, sirf test users nahi.
   - Branding page bharna padega: home page URL, privacy policy URL, aur domain verification.
   - Google Drive scope ke liye Google verification maang sakta hai.

---

## 4. Store listing aur forms

- **Privacy policy URL:** `website/privacy.html` apni site par daaliye. Isme SMS wala hissa ab Play version ke hisaab se sahi hai. Usme `[YOUR NAME OR COMPANY]`, `[CONTACT EMAIL]` aur `[CITY]` bharna baaki hai.
- **Data safety form:**
  - Data phone par rehta hai, aur user ke apne Google Drive (appDataFolder) mein backup hota hai.
  - Email aur naam Google login se aata hai.
  - SMS sirf phone par padhe jaate hain, kahin bheje nahi jaate.
  - Koi data bechte nahi, koi ads nahi.
- **Content rating** questionnaire, **Target audience** (18+), **Ads:** No.
- **App category:** Finance. Finance apps ke liye Play ek alag "Financial features" declaration bhi maangta hai.
- **Screenshots** (kam se kam 2), **feature graphic** 1024×500, **icon** 512×512.
- **App access:** reviewer ko login ke peeche ki screens dekhni hongi. Batana hoga ki koi bhi Google account chalega.

---

## 5. Release ke baad jaanch

- Internal testing track se install karke Google login aur "Back up now" ek baar zaroor chalaiye. SHA-1 galat hua toh login par "code 10" error aayega.
