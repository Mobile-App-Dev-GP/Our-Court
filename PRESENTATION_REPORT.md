# Our Court - Complete Technical Breakdown & Presentation Report

## 1. APP OVERVIEW
Our Court is a mobile app designed to help tennis players discover local tennis courts, check in to courts to find hitting partners, and connect with the local tennis community. 

* **Technical Detail:** Developed under the package `com.example.ourcourt`, the application targets tennis players in the Washington, DC area. It solves the problem of fragmented tennis court discovery, lack of real-time visibility into active player presence, and secure account data management by combining pre-packaged GeoJSON court datasets (`app/src/main/assets/dc_tennis_courts.json`) with robust Firebase backend services (Authentication, Firestore security rules, account-based data ownership, and complete account deletion).

---

## 2. FEATURES
The app provides practical tools for discovering courts, checking in, tracking saved courts, posting community updates, managing user profiles, and enforcing account security.

* **Technical Detail:**
  * **Court Discovery & Autocomplete Search:** Search and filter tennis courts by surface type, lighting, distance, and availability, featuring autocomplete search suggestions for courts, neighborhoods, streets, and ZIP codes (`com.example.ourcourt.DiscoverFragment`, `com.example.ourcourt.FilterBottomSheetDialogFragment`).
  * **Live GPS Positioning:** Automatic device location detection via `FusedLocationProviderClient` to sort nearby courts by real-time distance (`com.example.ourcourt.DiscoverFragment`).
  * **Interactive Map & List View:** Browse courts on an integrated MapLibre map or searchable list (`com.example.ourcourt.DiscoverFragment`).
  * **Court Details & Reviews:** View court specifications, open hours, surface type, user ratings, reviews, and active check-ins with offline-resilient submission support (`com.example.ourcourt.CourtDetailsFragment`, `com.example.ourcourt.CourtReviewsFragment`, `com.example.ourcourt.LeaveReviewFragment`).
  * **Check-In & Matchmaking:** Check in to a court specifying time and play reason ("Looking for Partner", "Casual Rally", "Competitive Match") with participant UIDs (`com.example.ourcourt.CheckInFragment`, `com.example.ourcourt.CheckInDataStore`, `AcceptedMatchesManager`).
  * **Hit List (Saved Courts) & Account Data Ownership:** Bookmark favorite courts, manage court visit history, and maintain user-scoped data isolation (`com.example.ourcourt.HitListFragment`, `com.example.ourcourt.SavedCourtsManager`, `com.example.ourcourt.CourtHistoryManager`).
  * **Community & Partner Requests:** Browse community posts and partner requests, filter by location, and create new posts (`com.example.ourcourt.PartnersFragment`, `com.example.ourcourt.CreatePostActivity`).
  * **User Profiles, Password Policy & Account Deletion:** Secure sign-in/sign-up with strict password policy enforcement (special character checklist), account editing, email/password updates, and complete account deletion (`com.example.ourcourt.ProfileFragment`, `com.example.ourcourt.SignInActivity`, `com.example.ourcourt.SignUpActivity`, `com.example.ourcourt.SettingsFragment`, `com.example.ourcourt.EditEmailPasswordActivity`).

---

## 3. SCREENS AND NAVIGATION
Users navigate the app primarily using a bottom navigation bar with three main tabs (Home, Community, Profile) and tap into specialized detail screens, dialogs, and activity flows.

* **Technical Detail:**
  * **Main Destinations (`MainActivity`):**
    * `DiscoverFragment` (Home Tab): Browse/search/map courts with GPS location and autocomplete suggestions.
    * `PartnersFragment` (Community Tab): Community feed and partner requests.
    * `ProfileFragment` (Profile Tab): User profile, hit count, saved courts, history, and settings.
  * **Sub-Destinations & Activities:**
    * `CourtDetailsFragment` & `CheckInFragment` (reached from Discover).
    * `CourtReviewsFragment` & `LeaveReviewFragment` (reached from Court Details).
    * `HitListFragment`, `SavedCourtsFragment`, `CourtHistoryFragment`, `SettingsFragment` (reached from Profile).
    * `SignInActivity`, `SignUpActivity`, `SetTennisProfileActivity`, `CreatePostActivity`, `EditProfileActivity`, `EditEmailPasswordActivity`.

```mermaid
graph TD
    MainActivity -->|Bottom Nav| Discover[DiscoverFragment / Home]
    MainActivity -->|Bottom Nav| Partners[PartnersFragment / Community]
    MainActivity -->|Bottom Nav| Profile[ProfileFragment / Profile]

    Discover -->|Tap Court| CourtDetails[CourtDetailsFragment]
    CourtDetails -->|Tap Check-In| CheckIn[CheckInFragment]
    CourtDetails -->|Tap Reviews| CourtReviews[CourtReviewsFragment]
    CourtReviews -->|Write Review| LeaveReview[LeaveReviewFragment]

    Partners -->|Tap Create Post| CreatePost[CreatePostActivity]

    Profile -->|Tap Hit List| HitList[HitListFragment]
    Profile -->|Tap Saved Courts| SavedCourts[SavedCourtsFragment]
    Profile -->|Tap History| History[CourtHistoryFragment]
    Profile -->|Tap Settings| Settings[SettingsFragment]
    Profile -->|Tap Sign In| SignIn[SignInActivity]
    SignIn -->|Sign Up| SignUp[SignUpActivity]
    SignUp -->|Setup Profile| SetProfile[SetTennisProfileActivity]
```

---

## 4. TECH STACK
The app is built using Kotlin and standard Android UI libraries (XML layouts with AndroidX and Material Components) along with location services, maps, and cloud backend databases.

* **Technical Detail:**
  * **Language:** Kotlin (`app/build.gradle.kts`)
  * **UI Toolkit:** XML View-based layouts (`RecyclerView`, `Fragment`, `ConstraintLayout`) with Material Components (`com.google.android.material`).
  * **Min SDK:** 24 (Android 7.0 Nougat)
  * **Target & Compile SDK:** 37
  * **AGP (Android Gradle Plugin):** `9.3.3` (`gradle/libs.versions.toml`)
  * **Gradle Version:** Gradle KTS (`build.gradle.kts`)
  * **Key Libraries (`gradle/libs.versions.toml`):**
    * `androidx-core-ktx`: Kotlin extensions for Android core APIs.
    * `androidx-appcompat`: Support for modern Android UI themes on older devices.
    * `material`: Google Material Design components (buttons, cards, bottom navigation).
    * `androidx-constraintlayout`: Flexible constraint-based layout engine.
    * `androidx-activity-ktx`: Kotlin extensions for Activity (`enableEdgeToEdge`, result contracts).
    * `maplibre-sdk`: MapLibre GL Android SDK for rendering interactive vector maps (`org.maplibre.gl:android-sdk`).
    * `google-play-services-location`: Fused Location Provider client for fetching real-time GPS coordinates (`com.google.android.gms:play-services-location`).
    * `firebase-bom` & `firebase-auth`: Firebase Bill of Materials and Firebase Authentication for secure user sign-in and password management.
    * `firebase-firestore`: Cloud Firestore NoSQL database backed by robust security rules (`firestore.rules`) for syncing community posts, check-ins, and participant UIDs.

---

## 5. ARCHITECTURE
The app follows a modular repository-and-manager pattern (akin to MVVM / Repository architecture) where UI Fragments interact with data stores and repositories to manage local and remote state.

* **Technical Detail:**
  * **Pattern:** Repository / Manager pattern (`com.example.ourcourt.data.repository.CourtRepository`, `LocalCourtRepositoryImpl`, `CommunityDataStore`, `HitListDataStore`, `ReviewDataStore`, `SavedCourtsManager`, `CourtHistoryManager`, `AcceptedMatchesManager`).
  * **Layering:**
    * **UI Layer:** Activities (`MainActivity`, `SignInActivity`, `SignUpActivity`, `EditEmailPasswordActivity`) and Fragments (`DiscoverFragment`, `PartnersFragment`, `ProfileFragment`, `SettingsFragment`) rendering views and handling user input.
    * **Data / Domain Layer:** Repositories reading GeoJSON assets (`dc_tennis_courts.json`) and DataStores/Managers enforcing account data isolation (`SharedPreferences` & Firestore).
  * **Dependency Injection:** Manual / Service locator pattern (passing context and initializing static data stores/managers).
  * **State Management:** Coroutines (`lifecycleScope`, `Dispatchers.IO`) for asynchronous asset loading, live GPS positioning, and UI updates, combined with `SharedPreferences` and Firestore listeners.

```mermaid
graph TD
    UI[UI Layer: Activities & Fragments] -->|Requests / Actions| Manager[Managers & DataStores]
    UI -->|Query Courts| Repo[CourtRepository / LocalCourtRepositoryImpl]
    Repo -->|Read GeoJSON Asset| Assets[Local Assets: dc_tennis_courts.json]
    Manager -->|Account-Scoped Prefs| LocalStorage[SharedPreferences]
    Manager -->|Cloud Sync & Security Rules| Firestore[Firebase Firestore & Auth]
```

---

## 6. DATA AND BACKEND
The app stores static tennis court data locally in a GeoJSON asset file, while user authentication, check-ins, reviews, community posts, and match participant arrays are synchronized through Firebase.

* **Technical Detail:**
  * **Data Models:** `TennisCourtPlace`, `LatLng`, `PostItem`, `PartnerRequestItem`, `CheckInItem`, `CourtVisitItem` (`com.example.ourcourt.data.model.*`).
  * **Local Storage & Account Ownership:** `SharedPreferences` (namespaced per user `our_court_prefs_$userId`), asset file `dc_tennis_courts.json` (67.2KB) loaded via `LocalCourtRepositoryImpl`.
  * **Backend & Firestore Security Rules (`firestore.rules`):**
    * Enforces authentication and data ownership across collections.
    * Implements `participantUids` match array rules for secure match interactions.
    * Enforces strict validation rules (e.g., special character requirements, data ownership checks).
  * **Step-by-Step Data Flow (Live GPS & Autocomplete Court Discovery):**
    1. `DiscoverFragment` requests device location via `FusedLocationProviderClient` (`ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`).
    2. `LocalCourtRepositoryImpl` opens `dc_tennis_courts.json` from `assets/` on `Dispatchers.IO`.
    3. JSON is parsed into `TennisCourtPlace` objects; autocomplete suggestions are populated for courts, neighborhoods, streets, and ZIPs.
    4. Distances are computed against user GPS location using the Haversine formula (`TennisCourtPlace.computeDistanceMiles`).
    5. Results are returned via `Result.success(courts)` to `DiscoverFragment`, updating `CourtAdapter` and map markers.

---

## 7. KEY USER FLOWS
The three most important user flows are discovering nearby courts with autocomplete, checking in with participant tracking, and managing account security & data deletion.

* **Technical Detail:**
  * **Flow 1: Discovering & Searching Courts with GPS & Autocomplete**
    1. User opens app (`MainActivity` loads `DiscoverFragment.kt`).
    2. App fetches live GPS location; user can also type in the autocomplete search bar to filter by court name, neighborhood, street, or ZIP code.
    3. `DiscoverFragment` loads and sorts courts by distance from `LocalCourtRepositoryImpl`.
    4. User taps a court card; `CourtDetailsFragment.kt` is displayed.
  * **Flow 2: Checking In with Offline Resilience**
    1. From `CourtDetailsFragment`, user taps "Check In".
    2. App verifies authentication (`AuthSessionManager.kt`).
    3. User selects date, time, and play reason in `CheckInFragment.kt`.
    4. User taps "Confirm Check-In"; check-in is saved locally (`CheckInDataStore.kt`) and synchronized with offline-resilient submission logic.
  * **Flow 3: Secure Account Management & Complete Deletion**
    1. User navigates to Profile tab and opens `SettingsFragment.kt`.
    2. User can update email/password (validated against strict password complexity rules with special character checklist in `EditEmailPasswordActivity.kt`).
    3. User can trigger complete account deletion, which wipes user data, clears local scoped preferences, and deletes Firebase account credentials.

---

## 8. CODE HIGHLIGHTS
Three concise code snippets demonstrate clean implementation of password complexity validation, Haversine distance calculation, and secure Firestore match array handling.

* **Technical Detail:**
  * **Snippet 1: Password Policy Validation (`com.example.ourcourt.SignUpActivity.kt`)**
    ```kotlin
    fun validatePassword(password: String): Boolean {
        val hasLength = password.length >= 8
        val hasUppercase = password.any { it.isUpperCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSpecial = password.any { !it.isLetterOrDigit() }
        return hasLength && hasUppercase && hasDigit && hasSpecial
    }
    ```
    *Why it's interesting:* Enforces robust security standards (min length, uppercase, digit, special character) with real-time UI checklist feedback.
  * **Snippet 2: Haversine Distance Calculation (`com.example.ourcourt.data.model.TennisCourtPlace.kt`)**
    ```kotlin
    fun computeDistanceMiles(userLocation: LatLng, courtLocation: LatLng): Double {
        val earthRadiusMiles = 3958.8
        val dLat = Math.toRadians(courtLocation.latitude - userLocation.latitude)
        val dLon = Math.toRadians(courtLocation.longitude - userLocation.longitude)
        val a = Math.sin(dLat / 2.0) * Math.sin(dLat / 2.0) +
                Math.cos(Math.toRadians(userLocation.latitude)) * Math.cos(Math.toRadians(courtLocation.latitude)) *
                Math.sin(dLon / 2.0) * Math.sin(dLon / 2.0)
        return earthRadiusMiles * 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(1.0 - a))
    }
    ```
    *Why it's interesting:* Implements accurate spherical distance computation in pure Kotlin without external dependencies.
  * **Snippet 3: Firestore Security Rules Match Array (`firestore.rules`)**
    ```javascript
    match /matches/{matchId} {
      allow read, write: if request.auth != null && 
        (resource == null || resource.data.participantUids.hasAll([request.auth.uid]));
    }
    ```
    *Why it's interesting:* Enforces granular participant-based access control directly at the database layer.

---

## 9. CHALLENGES AND SOLUTIONS
The codebase reflects solutions for handling offline-first local court datasets, strict password security policies, account data isolation, and live GPS positioning.

* **Technical Detail:**
  * **Offline Resilience:** Offline-resilient check-in and review submission handling (`1e58cf9`) ensures users can interact with courts without strict live Firebase connection dropouts.
  * **Account Data Scoping:** User preferences and saved items are strictly namespaced per user ID (`our_court_prefs_$userId`) across managers (`SavedCourtsManager`, `CourtHistoryManager`, `AcceptedMatchesManager`) to prevent data contamination across shared devices.
  * **Password Complexity & Special Character Checklists:** Built-in real-time validation in `SignUpActivity` and `EditEmailPasswordActivity` ensures users meet high security standards before submitting credentials.

---

## 10. PERMISSIONS, SECURITY, AND TESTING
The app requests location and internet permissions, implements strict Firestore security rules (`firestore.rules`), enforces password policies, and manages secure API key configuration.

* **Technical Detail:**
  * **Permissions Requested (`app/src/main/AndroidManifest.xml`)**:
    * `INTERNET`: Required for Firebase Authentication, Firestore sync, and API communication.
    * `ACCESS_FINE_LOCATION` & `ACCESS_COARSE_LOCATION`: Required for live GPS positioning and sorting nearby courts by distance.
  * **Security & Firestore Rules (`firestore.rules`):**
    * Cloud Firestore security rules restrict read/write access to authenticated owners and match participants (`participantUids`).
  * **API Keys:**
    * Google Places / Maps API keys are securely read from `local.properties` (`PLACES_API_KEY`) via Gradle manifest placeholders and `BuildConfig` fields.
  * **Testing:**
    * Instrumented UI test: `app/src/androidTest/java/com/example/ourcourt/ExampleInstrumentedTest.kt`.

---

## 11. PROJECT STATS
The project comprises approximately 12 screens/activities/fragments, 38 Kotlin source files, 86 XML layout/resource files, and nearly 15,000 lines of code developed over 63+ git commits by 5 contributors.

* **Technical Detail (from git history and project analysis):**
  * **Screens / Destinations:** ~12 fragments/activities.
  * **Kotlin Source Files:** 38 files.
  * **XML Resource Files:** 86 files.
  * **Total Lines of Code:** ~14,838+ lines.
  * **Libraries:** ~13 major dependency declarations (`libs.versions.toml`).
  * **Git Commit Count:** 63+ commits.
  * **Contributors (5):** Caleb Harris, CalebHarris29, KamranMcIntosh-Ross, KamrantheBison, ProphetOgedengbe.
  * **Timeline:** November 5, 2026 to December 1, 2026.

---

## 12. LIMITATIONS AND FUTURE WORK
While core discovery, check-in, account security, and offline resilience are fully implemented, future enhancements can expand real-time cloud messaging and geographic coverage.

* **Technical Detail:**
  * **Geographic Expansion:** Expand the pre-packaged GeoJSON court dataset beyond Washington, DC to nationwide or global cities.
  * **Real-Time Chat:** Implement direct messaging between matched players using Firebase Realtime Database or WebSockets.
  * **Push Notifications:** Add Firebase Cloud Messaging (FCM) notifications for court check-ins and match invitations.

---

## 13. SUGGESTED PRESENTATION POINTS
The top five most impressive and presentation-worthy aspects of the project highlight its security, live GPS intelligence, architecture, and offline resilience.

* **Technical Detail (Ranked 1 to 5):**
  1. **Robust Firestore Security Rules & `participantUids` Access Control:** Production-grade security rules restricting database access to authenticated owners and participants.
  2. **Live GPS Positioning & Autocomplete Search:** Real-time distance calculation and instant autocomplete filtering across courts, neighborhoods, streets, and ZIPs.
  3. **Strict Password Policy & Complete Account Deletion:** Built-in special character checklist validation and secure account lifecycle management.
  4. **Offline-Resilient Check-Ins & Reviews:** Seamless user interaction and data persistence even without constant live network connectivity.
  5. **Polished Material 3 UI & Account-Scoped SharedPreferences:** User-isolated data management on shared devices with responsive edge-to-edge layouts.
