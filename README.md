# God's Gym — Gym Management App

Native Android application built with **Kotlin**, **Jetpack Compose (Material 3)**, **Offline Room SQLite Storage**, **Separate Hashed Owner & Trainer PIN Locks (DataStore + PBKDF2WithHmacSHA256)**, **Dedicated Fast QR Attendance Kiosk (CameraX + ZXing)**, **Direct WhatsApp + UPI Pay Link & PDF Receipt Sharing**, **PDF/CSV Reporting**, and **Official Meta WhatsApp Business Cloud API** backend integration.

## Branding & Support
- **App Name:** `God's Gym`
- **Developer:** Shivaraj Biradar
- **Developer Contact:** `6366675503`
- **Bug Reporting Contact:** `6366675503`
- **WhatsApp Contact:** `6366675503`
- **Currency:** Indian Rupees (`₹` / `INR`)
- **Minimum Android Version:** Android 13 (`minSdk = 33`)
- **Initial Database:** Completely empty (no seeded members or fake analytics)

## Included Modules
1. **Owner PIN Lock** — No Google account required. On first launch, the owner sets and confirms a 4-digit PIN (hashed with salted `PBKDF2WithHmacSHA256` in DataStore). Data is stored offline on the device in Room SQLite, with JSON backup/restore in Reports & Backup and PIN change / Lock App controls in Settings.
2. **Owner Dashboard** — Live database aggregates (total, active, expiring soon, expired, fees collected, pending dues, monthly revenue, today's attendance), 6-month revenue bar chart, membership growth line chart, recent registrations, recent payments, and renewal reminders.
3. **Member Management** — Full CRUD, search by name/phone, Active/Expiring/Expired filters, Photo Picker upload, auto-calculated expiry dates, renewal flow, payment/attendance history, WhatsApp consent & opt-out controls, and printable/shareable QR pass.
4. **Membership Plans** — Monthly, 3 Months, 6 Months, 12 Months, or custom duration plans with active/inactive status (plus optional manual template adder).
5. **Payment Management** — Partial & full INR payments (Cash, UPI, Bank Transfer, Other), automatic pending balance calculation, Daily/Monthly/Yearly filters, immutable ledger records, printable & PDF receipt export.
6. **QR Attendance** — Unique cryptographically generated member QR passes, offline CameraX + ZXing scanner with runtime camera permission, manual fallback check-in/out, duplicate entry prevention, Today's list, and monthly history.
7. **WhatsApp Cloud API Integration** — Safe Sandbox Test Mode + real HTTPS Firebase Cloud Function proxy (`backend/functions/index.js`). Meta access tokens are never bundled in the APK. Includes consent/opt-out gating, duplicate prevention, delivery logs, retry, and approved template previews.
8. **Trainer & Workout Management** — Trainer CRUD with assigned member counts + Monday–Sunday workout planner assignable directly to members.
9. **Member Portal** — Isolated self-service pass preview showing only one member's profile, status, expiry date, payment history, attendance history, and QR code.
10. **Notification Center** — Expiring, expired, pending dues, failed WhatsApp alerts, and new registrations with sweep & mark-read actions.
11. **Reports & Backup** — Date filters, PDF summary report export, CSV exports (Members & Payments), JSON backup & restore.
12. **Settings & Audit Logs** — Gym branding, logo upload, reminder thresholds, WhatsApp backend URL, immutable admin audit log viewer, and privacy/consent disclosures.

## Setup & Deployment Instructions

### 1. Firebase Database & Rules
Firestore and Google Sign-In are provisioned automatically in AI Studio (`app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml`).
Security rules live in `firestore.rules` and are validated with:
```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

### 2. Optional Email/Password Auth & Firebase Storage
If you want email/password login, password resets, or cloud-hosted member photos across multiple devices:
1. Open the **Firebase Console** for your project.
2. Enable **Authentication → Email/Password** and **Firebase Storage** (and/or multi-user member email security rules).

### 3. Deploy Official Meta WhatsApp Cloud API Backend
1. Go to **Meta for Developers → WhatsApp Business Cloud API** and create a permanent System User Access Token and Phone Number ID.
2. Submit your approved message templates (`gym_welcome_v1`, `gym_expiry_7d_v1`, `gym_expiry_3d_v1`, `gym_expiry_today_v1`, `gym_pending_fee_v1`, `gym_payment_confirm_v1`, `gym_payment_receipt_v1`, `gym_renewal_v1`, `gym_expired_v1`, `gym_birthday_v1`, `gym_announcement_v1`).
3. Configure `backend/functions/.env` from `backend/functions/.env.example`.
4. Deploy:
   ```bash
   cd backend/functions && npm install
   firebase deploy --only functions
   ```
5. Paste the deployed HTTPS `sendWhatsapp` URL into **GYM PRO → Settings → WhatsApp Cloud API Backend**, then switch off **Safe Sandbox Test Mode**.

### 4. Build Android APK / AAB
In AI Studio, use the **Settings → Export APK / AAB** option, or locally:
```bash
./gradlew :app:assembleDebug
```

## Security Safeguards
- Zero hardcoded passwords or Meta API keys in the APK.
- Owner-isolated Firestore rules (`isOwner(userId)`) with strict schema validation, immutable `payments` and `auditLogs`, and timestamp upper-bound checks.
- Member consent & opt-out enforcement before any WhatsApp dispatch.
- Zero-permission Android Photo Picker for member photos and gym logo.
