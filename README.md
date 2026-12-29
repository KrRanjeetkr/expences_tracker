<<<<<<< HEAD
# RupeeLedger — Android Expense & Income Tracker

A dark-minimalist, offline-first Expense & Income Tracker for Android built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, **Coroutines/Flow**, and **Hilt DI**.

## Features Implemented

### 1. Automatic SMS Reader & Duplicate Prevention
- **Historical Sync (`ContentResolver`)**: Scans `Telephony.Sms.Inbox.CONTENT_URI` on demand and during onboarding, with incremental sync overlap.
- **Live Capture (`BroadcastReceiver`)**: `SmsBroadcastReceiver` (`SMS_RECEIVED`) concatenates multipart SMS messages, parses transactions off the main thread (`goAsync()` + `Dispatchers.IO`), and inserts directly into Room.
- **Indian Bank / UPI / Card Parser (`SmsParser`)**:
  - Supports **HDFC, SBI, ICICI, Axis, Kotak, IDFC FIRST, IndusInd, PNB, Bank of Baroda, Yes Bank, Canara, Federal, Union Bank, RBL, OneCard, Amex, AU Bank, Bandhan, HSBC, Standard Chartered, Citi, Paytm, Jupiter, Slice**, and generic DLT headers.
  - Detects **Debit** (expense) and **Credit** (income, refund, cashback, salary, interest).
  - Classifies payment mode: **UPI**, **Credit Card**, **Bank Account**, or **Manual / Cash**.
  - Extracts Amount (INR), Type, Mode, Bank Name, Last 4 digits, UPI ID, Merchant/Sender, Timestamp, and Reference ID.
  - Filters out OTPs, failed/declined transactions, credit-limit alerts, bill reminders, balance-only SMS, and promotional offers.
- **SHA-256 Deduplication (`SmsHashGenerator`)**: Unique Room index on `sha256(timestamp_minute | normalized_amount | trimmed_raw_body)` with `OnConflictStrategy.IGNORE`.

### 2. Full Records, Accounts & Analytics
- **Dashboard**: Net Monthly Balance hero card, side-by-side Total Credited vs. Total Debited cards, horizontal payment-mode chips, interactive Compose `Canvas` **Donut Chart** (tap slices to inspect), and 5 most recent transactions.
- **All Records**: Sticky date-grouped transaction list, live search (merchant, UPI ID, bank, reference ID, amount, note), filters (Today / This Week / This Month / All Time / Custom date range picker, Type, Mode, Category), swipe-right to edit, swipe-left to delete, and manual entry with built-in **Split Bill** calculator.
- **Accounts**: Cards grouped by detected **Credit Card**, **Bank Account**, **UPI Handle**, and **Cash/Manual** showing total credited, total spent, net flow, and monthly credit card spend vs. editable billing limit progress bar.
- **Analytics**: **Daily (7 days)** / **Monthly (6 months)** toggle, grouped Credits vs. Debits `Canvas` **Bar Chart**, summary KPIs, Top Categories & Top Merchants breakdowns.
- **CSV / Excel Export**: RFC 4180 CSV prefixed with **UTF-8 BOM** (`\uFEFF`) so Excel opens `₹` cleanly, plus formula-injection protection. Export via Android **Save file** (`CreateDocument`) or **Share sheet** (`FileProvider`).

### 3. Dark Minimalist Material 3 Palette
| Token | Hex |
|---|---|
| Background | `#0D1117` |
| Card Surface | `#161B22` |
| Subtle Border | `#30363D` |
| Credit Accent | `#22C55E` |
| Debit Accent | `#EF4444` |
| UPI Accent | `#38BDF8` |
| Credit Card Accent | `#A855F7` |

### 4. Architecture
```
app/src/main/java/com/rupeeledger/app/
├── domain/        # Pure Kotlin models, repository interfaces, use cases
├── data/          # Room DB/DAOs/entities, SMS parser/reader/receiver, CSV exporter, DataStore, repository impls
├── di/            # Hilt modules (DatabaseModule, RepositoryModule, AppModule)
└── ui/            # Material 3 theme, Compose Canvas charts, navigation, Onboarding, Dashboard, Records, Accounts, Analytics
```

## Build Flavors (Play Store & Sideload Friendly)
| Flavor | Package ID | SMS Permissions | Best For |
|---|---|---|---|
| **`playStore`** *(default)* | `com.rupeeledger.app` | **None** (uses Share-to-App & Paste SMS parser) | Google Play Store publishing & sharing APKs on WhatsApp without Play Protect blocks |
| **`smsSync`** | `com.rupeeledger.app.sms` | `READ_SMS` + `RECEIVE_SMS` | Personal testing via Android Studio USB (`adb install`) with full live inbox sync |

## Opening & Building in Android Studio
1. Open the `d:\Figma` folder in **Android Studio** (Ladybug or newer recommended, JDK 17).
2. Let Gradle sync (it will bootstrap the wrapper JAR from `gradle/wrapper/gradle-wrapper.properties` for Gradle 8.10.2).
3. Select the variant in **Build Variants** (`playStoreDebug` by default for clean APK install, or `playStoreRelease` for Play Store AAB upload).
4. Run unit tests: `./gradlew testPlayStoreDebugUnitTest`
5. Run on device/emulator (API 26+): `./gradlew installPlayStoreDebug`
   - To test `smsSync` live SMS on an emulator/USB phone: `./gradlew installSmsSyncDebug` and send e.g.:
     `Sent Rs.450.00 From HDFC Bank A/C *1234 To SWIGGY On 15/12/24 Ref 435012345678`

## Privacy & Security Notes
- `android:allowBackup="false"` and `data_extraction_rules.xml` prevent unencrypted cloud backup of financial records.
- `SmsBroadcastReceiver` requires `android.permission.BROADCAST_SMS` so only the system telephony service can trigger it.
- Zero network permissions (`INTERNET` is not requested) — 100% on-device processing.
=======
# expences_tracker
>>>>>>> a2a4eba29508e1c9b82804f4a0440719332b80fd
