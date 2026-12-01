<div align="center">

# 🩸 Blood Network Bangladesh

### Connecting donors and recipients across Bangladesh

[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack_Compose-Material3-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Backend](https://img.shields.io/badge/Backend-.NET-512BD4?style=for-the-badge&logo=dotnet&logoColor=white)](https://dotnet.microsoft.com)

**A native Android app that connects blood donors with people in need across Bangladesh.**

[What makes it different](#-what-makes-it-different) • [Features](#-features) • [How distance works](#-how-distance-is-measured) • [Tech Stack](#-tech-stack) • [Getting Started](#-getting-started) • [About](#-about-the-developer)

</div>

---

## 🎯 Why I Built This

Every year, thousands of Bangladeshis struggle to find compatible blood donors during emergencies. Today the search happens in Facebook groups, forwarded WhatsApp messages and phone trees: posts get buried, numbers are out of date, and nobody knows who actually donated last week.

**Blood Network Bangladesh** replaces that with one verified donor network that does the searching *for* you: post a request once, and the donors who can actually help are alerted on their phones.

Built with **Kotlin + Jetpack Compose (Material 3)**, talking to a .NET 10 backend API (`https://blood-network-api.onrender.com/api`). A companion web app uses the same backend.

Package: `com.bloodnetwork.bangladesh` • Min SDK 26 (Android 8.0+) • Target SDK 36 • Current version **1.1.0**

---

## 🌟 What Makes It Different

Most blood-donation apps and groups are **directories**: a list of names and numbers you scroll and call one by one. Blood Network BD works the other way round.

| | Typical donor apps / Facebook groups | Blood Network BD |
|---|---|---|
| **Finding donors** | You scroll a list and call strangers | Posting a request **automatically matches** compatible donors and alerts them |
| **Who gets asked** | Anyone with the same blood group | A **match score** ranks donors by blood compatibility (including universal donors like O-), distance, availability and verification |
| **Blood compatibility** | Exact group only | Uses red-cell compatibility rules, so an O- donor is matched to an A+ patient, but Rh+ blood is never offered to an Rh- patient |
| **Phone numbers** | Posted publicly for anyone to collect | **Private until a donor accepts**, then shown to both sides only |
| **Safe gap between donations** | Up to the donor to remember | **90-day rule enforced**: a donor is marked "Recently donated" and hidden from requests until they're eligible again |
| **Trust** | Anyone can post | Donors are **verified by an admin**, accounts are confirmed by **email code**, and fake requests / donors can be **reported** |
| **Distance** | "Dhaka" for everyone in the city | Real **distance in km** from the phone's approximate location, nearest donors first |
| **Language** | English only | Full **English and Bangla** in every screen |
| **Health check** | None | Built-in **eligibility self-check** (bilingual) before someone signs up to donate |
| **Spreading the word** | Copy-paste text by hand | One-tap **Share** to WhatsApp / Messenger with a ready-made message |
| **Cost** | — | Free for everyone, no ads |

---

## ✨ Features

### 1. 🔐 Accounts & sign-in
- **Phone + password** sign-in with Bangladeshi number validation, or **Continue with Google**
- **Email verification**: new accounts confirm a 6-digit code sent by email before they can sign in
- **Forgot password**: a reset code is emailed, then you choose a new password (also works for the admin)
- Roles: **Donor**, **Requester** (a requester becomes a donor by creating a donor profile) and **Admin**
- Admins on a seeded password are forced to choose their own before using the app

### 2. 🩸 Find Blood
- Filter by blood group, division → district → upazila (searchable pickers)
- **"Show distance from me"**: shows each donor's distance and lists the nearest first
- Only admin-verified donors are listed; phone numbers are never shown in search
- Clear "No donors found" screen with a shortcut to post a request

### 3. 📝 Request Blood
- Blood group, bags (1–10), hospital, location, urgency (Critical / Urgent / Normal), needed-by date
- Contact phone pre-filled with your own number; every missing field is named on submit
- Posting a request immediately alerts matching donors; you land on **My Requests** to follow it
- **Share** any open request to WhatsApp, Messenger, Facebook or SMS in English or Bangla

### 4. 🤝 Matches
- **Donors** see each match with the blood group needed, bags, urgency, area and date before choosing **Accept** or **Decline**
- Accepting reveals both phone numbers so requester and donor can call each other
- **Requesters** see every matched donor, their response, and a **Call** button once accepted
- **Mark as fulfilled** records the donation for each donor who accepted

### 5. 📍 Requests Near Me (donors)
- Browse open requests by blood group and district, even if you weren't matched automatically
- **"I can donate"** offers your help: the requester is notified and you're added as an accepted donor
- The server refuses offers your blood group can't safely give

### 6. 👤 Donor Profile
- Availability switch at the top (turns green when you're available)
- **Your donations**: count and history of recorded donations
- Optional **"Use my current location"** for accurate distances
- 90-day gap between donations enforced automatically

### 7. ✅ Eligibility self-check
- Bilingual questionnaire (weight, illness, medication, pregnancy, surgery…), editable by admins
- Progress bar and a clear result; leads straight into creating a donor profile

### 8. 🔔 Notifications
- Push notifications (Firebase Cloud Messaging) plus live in-app updates (SignalR)
- Short explanation before asking for notification permission, asked only once
- Tapping a notification opens the related match or request

### 9. 🤖 AI assistant
- Answers questions about donating blood in English or Bangla (Groq, proxied by the backend; no key in the app)

### 10. 📊 Admin
- Dashboard with live counts; pending donor verifications highlighted
- Users (verify donors, deactivate with confirmation), blood requests, matches, reports, analytics, audit logs
- Eligibility questions, match-score weights and business rules are editable without a new release

### 11. 🧭 Built for real-world conditions
- **No internet?** A banner appears on every screen and disappears when the connection returns
- **Sleeping server?** The app wakes the free-tier server the moment it opens and explains any wait
- **In-app updates** from Google Play, **crash reporting** (Firebase Crashlytics), light / dark theme

---

## 📏 How Distance Is Measured

Distance is optional and privacy-friendly. The app never tracks you in the background and never shows anyone's exact location.

1. **Where the position comes from.** Only when you tap **"Use my current location"** (Donor Profile) or **"Show distance from me"** (Find Blood), the app asks Android for an **approximate** position (`ACCESS_COARSE_LOCATION`, from mobile network / Wi-Fi / GPS, accurate to roughly a few hundred metres). It asks for a fresh position first and only falls back to one taken in the last 10 minutes.
2. **What is stored.** A donor's approximate latitude/longitude is saved on their donor profile so others can see how far away they are. The "Show distance from me" position is used for that one search only and is not saved. Donors can remove their location at any time.
3. **How it's calculated.** The server works out the **great-circle (straight-line) distance** between the two points with the **Haversine formula**, using an Earth radius of 6,371 km:

   ```
   a = sin²(Δlat / 2) + cos(lat₁) · cos(lat₂) · sin²(Δlon / 2)
   distance = 2 · 6371 km · atan2(√a, √(1 − a))
   ```

   This is the distance "as the crow flies", so the road distance is usually somewhat longer.
4. **How it's used.**
   - **Find Blood** shows the distance (rounded to 0.1 km) and lists the nearest donors first; donors without a saved location come after them.
   - **Matching** adds points to a donor's match score when both the donor and the request have coordinates: 0–3 km scores highest, then 3–10 km, 10–25 km and over 25 km (the points are set by the admin in System Settings). Otherwise donors are matched by district and upazila.
5. **What others see.** Only the number of kilometres, never coordinates or an address.

---

## 🛠 Tech Stack

### Frontend
- **Kotlin 2.0.0** with Jetpack Compose BOM 2024.06.00
- **Material 3** design with custom blood-red palette
- **Navigation Compose** for type-safe routing
- **ViewModel + StateFlow** for reactive state management
- **Manual DI** via `AppContainer` (no Hilt/KSP to keep builds lean)

### Networking
- **Retrofit 2.11.0** + **OkHttp 4.12.0** for API calls
- **kotlinx.serialization** for JSON (camelCase + string enums)
- **SignalR client** for real-time notifications
- **JWT token** persistence in DataStore

### Architecture
- **MVVM pattern:** Screens → ViewModels → Repository → API
- **Repository pattern:** single source of truth for data
- **Interceptor chain:** auto-attach JWT, refresh on 401, error handling
- **Offline-first:** draft profiles saved locally, sync when online

### Security
- **HTTPS only** — cleartext disabled at OS level + `network_security_config.xml`
- **System CAs only** — blocks MITM via user-installed certificates
- **No secrets in APK** — Groq API key lives only on backend
- **R8 obfuscation** on release builds with keep rules for serialization
- **Backups disabled** — tokens never restore from cloud backup

---

## 📁 Project Structure

```
app/src/main/java/com/bloodnetwork/bangladesh/
├── BloodNetworkApp.kt              Application class, owns AppContainer
├── MainActivity.kt                 Compose host with edge-to-edge
├── data/
│   ├── AppContainer.kt             Manual DI container
│   ├── BloodNetworkRepository.kt   Singleton facade over API + token store
│   ├── model/                      @Serializable DTOs (camelCase + string enums)
│   ├── network/
│   │   ├── BloodNetworkApi.kt      Retrofit interface
│   │   ├── ApiClient.kt            OkHttp client with interceptors
│   │   ├── AuthInterceptor.kt      Attaches JWT to requests
│   │   ├── TokenRefreshInterceptor.kt  Handles 401 refresh
│   │   ├── ApiErrorInterceptor.kt  Global error handling
│   │   └── NotificationSocket.kt   SignalR client for real-time
│   └── prefs/
│       ├── TokenStore.kt           JWT persistence (DataStore)
│       ├── DonorProfileStore.kt    Draft profile storage
│       └── RegistrationStore.kt    Incomplete registration data
└── ui/
    ├── AppRoot.kt                  Navigation host with bottom nav
    ├── theme/                      Material 3 theme (blood-red palette)
    ├── components/                 Reusable Compose components
    │   ├── UiComponents.kt         Buttons, text fields, chips, pickers
    │   ├── Avatar.kt               User avatar with initials
    │   ├── Animations.kt           Bounce and fade animations
    │   └── Skeletons.kt            Loading placeholders
    ├── i18n/Strings.kt             Bilingual strings (English/Bangla)
    ├── viewmodel/                  StateFlow-based ViewModels
    │   ├── AuthViewModel.kt        Login/register/logout
    │   ├── DonorViewModel.kt       Donor profile CRUD + availability
    │   ├── FindBloodViewModel.kt   Search and filter donors
    │   ├── RequestBloodViewModel.kt  Submit blood requests
    │   ├── NotificationsViewModel.kt  Fetch and mark notifications
    │   ├── ChatbotViewModel.kt      AI chat conversations
    │   ├── AdminViewModel.kt       Admin dashboard actions
    │   └── ... (12 total)
    └── screens/                    15+ screens
        ├── auth/
        │   ├── LoginScreen.kt
        │   └── RegisterScreen.kt
        ├── LandingScreen.kt        Home + Find Blood + My Requests + Profile
        ├── DonorProfileScreen.kt
        ├── RequestBloodScreen.kt
        ├── DonorMatchesScreen.kt
        ├── EligibilityScreen.kt
        ├── NotificationsScreen.kt
        ├── ChatbotScreen.kt
        ├── AboutScreen.kt
        └── Admin*Screen.kt         (5 admin screens)
```

---

## 🚀 Getting Started

### Prerequisites
- **Android Studio** (Koala or newer recommended)
- Android SDK with API level 35 installed
- JDK 17+ (bundled with Android Studio)

### Build & Run

1. **Clone the repo:**
   ```bash
   git clone https://github.com/InfinityAbir/Blood-Network-Bangladesh-Android-App.git
   ```

2. **Open in Android Studio:**
   - File → Open → select the cloned folder
   - Let Gradle sync complete (downloads dependencies on first run)

3. **Run the app:**
   - Select an emulator or connected device (Min SDK 26)
   - Click Run ▶ or press `Shift+F10`

4. **Build release APK (optional):**
   ```bash
   ./gradlew assembleRelease
   ```
   Output: `app/build/outputs/apk/release/app-release.apk`

### API Configuration

The app connects to the .NET backend at `https://blood-network-api.onrender.com/api`.

To change the base URL, edit `app/src/main/res/values/strings.xml`:
```xml
<string name="base_api_url">https://your-backend-url.com/api</string>
```

---

## 🔐 Release Build & Signing

Release builds need a signing key before `assembleRelease`/`bundleRelease` will produce an installable artifact.

### One-time setup

1. **Generate a keystore** (from Android Studio's Terminal):
   ```bash
   keytool -genkeypair -v -keystore release.jks -alias bloodnetwork -keyalg RSA -keysize 2048 -validity 10000
   ```
   Pick strong passwords and **back them up securely** — losing them means you can never update the Play Store listing again.

2. **Configure signing:**
   - Copy `keystore.properties.example` → `keystore.properties` (gitignored)
   - Fill in `storeFile` path, passwords, and alias

3. **Build release artifacts:**
   ```bash
   ./gradlew bundleRelease    # Play Store .aab
   ./gradlew assembleRelease  # Sideloadable .apk
   ```

4. **Version bumps:**
   - Increment `versionCode` (integer, always increases)
   - Update `versionName` (human-readable string)
   - Both in `app/build.gradle.kts`

---

## 📱 Permissions

| Permission | Why |
|------------|-----|
| `INTERNET` | Talk to the backend API |
| `ACCESS_NETWORK_STATE` | Show the "No internet connection" banner |
| `POST_NOTIFICATIONS` (Android 13+) | Alerts for matches and replies; asked once, after a short explanation |
| `ACCESS_COARSE_LOCATION` (optional) | Approximate location for distances, only when you tap a location button. See [How distance is measured](#-how-distance-is-measured) |

No background location, contacts, camera or storage permissions are requested (profile photos use the system photo picker).

---

## 🗺 Roadmap

### Done
- ✅ Donor search with distance, blood-compatibility matching and match scores
- ✅ Blood requests with sharing, fulfillment and donation history
- ✅ "Requests near me" with "I can donate"
- ✅ Email verification, Google sign-in, password reset by email code
- ✅ Push notifications (FCM) and live updates (SignalR)
- ✅ Eligibility self-check, AI assistant, admin tools
- ✅ English / Bangla, light / dark theme, offline banner, in-app updates, crash reporting

### Next
- ⏳ Phone number verification by SMS (when budget allows)
- ⏳ Map view of nearby requests
- ⏳ Donation certificates and donor recognition
- ⏳ Blood bank / hospital accounts
- ⏳ Offline cache for recent searches

---

## 🤝 Contributing

Contributions are welcome! Here's how to get involved:

1. **Fork** the repository
2. **Create a feature branch:** `git checkout -b feature/your-feature`
3. **Commit your changes:** `git commit -m "Add your feature"`
4. **Push and open a Pull Request**

### Guidelines
- Keep code style consistent with existing patterns
- Add unit tests for new ViewModels and Repository methods
- Test on both English and Bangla locales
- Update documentation for new features
- Squash commits before merging

### Code Style
- Follow [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html)
- Use meaningful names (no abbreviations)
- Add KDoc comments for public APIs
- Keep Compose functions small and focused

---

## 👨‍💻 About the Developer

**Abir Hasan**  
Mobile App Developer • Bangladesh

I'm a passionate Android developer focused on building clean, user-friendly apps that solve real problems in Bangladesh. I believe in open-source, continuous learning, and creating software that makes a positive impact.

### Connect with me

- 🌐 **Portfolio:** [https://infinityabir.github.io/abir-hasan-portfolio/](https://infinityabir.github.io/abir-hasan-portfolio/)
- 💼 **LinkedIn:** [https://www.linkedin.com/in/infinityabirhasan/](https://www.linkedin.com/in/infinityabirhasan/)
- 🐙 **GitHub:** [https://github.com/InfinityAbir](https://github.com/InfinityAbir)
- 📧 **Email:** infinityabir@gmail.com

### Other Projects

- **[NoorUp Islamic Lifestyle App](https://github.com/InfinityAbir/NoorUp-Islamic-Lifestyle-App)** — Prayer times, Quran, Duas, and Islamic tools for Bangladesh

---

## 📄 License

This project is licensed under the MIT License — see the [LICENSE](LICENSE) file for details.

---

<div align="center">

**Made with ❤️ in Bangladesh**

If this project helped you, please ⭐ the repo!

</div>