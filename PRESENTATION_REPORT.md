# Our Court - Complete Technical Breakdown & Presentation Report

## 1. APP OVERVIEW
Our Court is a mobile app designed to help tennis players discover local tennis courts, check in to courts to find hitting partners, and connect with the local tennis community. 

* **Technical Detail:** Developed under the package `com.example.ourcourt`, the application targets tennis players in the Washington, DC area. It solves the problem of fragmented tennis court discovery and lack of real-time visibility into active player presence by combining pre-packaged GeoJSON court datasets (`app/src/main/assets/dc_tennis_courts.json`) with Firebase backend services for authentication and community posts.

---

## 2. FEATURES
The app provides practical tools for discovering courts, checking in, tracking saved courts, posting community updates, and managing user profiles.

* **Technical Detail:**
  * **Court Discovery & Filtering:** Search and filter tennis courts by surface type, lighting, distance, and availability (`com.example.ourcourt.DiscoverFragment`, `com.example.ourcourt.FilterBottomSheetDialogFragment`).
  * **Interactive Map & List View:** Browse courts on an integrated MapLibre map or searchable list (`com.example.ourcourt.DiscoverFragment`).
  * **Court Details & Reviews:** View court specifications, open hours, surface type, user ratings, reviews, and active check-ins (`com.example.ourcourt.CourtDetailsFragment`, `com.example.ourcourt.CourtReviewsFragment`, `com.example.ourcourt.LeaveReviewFragment`).
  * **Check-In & Matchmaking:** Check in to a court specifying time and play reason ("Looking for Partner", "Casual Rally", "Competitive Match") (`com.example.ourcourt.CheckInFragment`, `com.example.ourcourt.CheckInDataStore`).
  * **Hit List (Saved Courts):** Bookmark favorite courts and toggle public/private visibility (`com.example.ourcourt.HitListFragment`, `com.example.ourcourt.HitListDataStore`).
  * **Community & Partner Requests:** Browse community posts and partner requests, filter by location, and create new posts (`com.example.ourcourt.PartnersFragment`, `com.example.ourcourt.CreatePostActivity`).
  * **User Profiles & Authentication:** User sign-in/sign-up with Firebase Authentication, tennis skill rating (NTRP/UTR), and profile management (`com.example.ourcourt.ProfileFragment`, `com.example.ourcourt.SignInActivity`, `com.example.ourcourt.SignUpActivity`).
  * **Court History & Accepted Matches:** Track past court visits and accepted match requests (`com.example.ourcourt.CourtHistoryFragment`, `com.example.ourcourt.AcceptedMatchesFragment`).

---

## 3. SCREENS AND NAVIGATION
Users navigate the app primarily using a bottom navigation bar with three main tabs (Home, Community, Profile) and tap into specialized detail screens, dialogs, and activity flows.

* **Technical Detail:**
  * **Main Destinations (`MainActivity`):**
    * `DiscoverFragment` (Home Tab): Browse/search/map courts.
    * `PartnersFragment` (Community Tab): Community feed and partner requests.
    * `ProfileFragment` (Profile Tab): User profile, hit count, saved courts, history.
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
    * `google-play-services-location`: Fused Location Provider client for fetching GPS coordinates (`com.google.android.gms:play-services-location`).
    * `firebase-bom` & `firebase-auth`: Firebase Bill of Materials and Firebase Authentication for secure user sign-in.
    * `firebase-firestore`: Cloud Firestore NoSQL database for syncing community posts and data.

---

## 5. ARCHITECTURE
The app follows a modular repository-and-manager pattern (akin to MVVM / Repository architecture) where UI Fragments interact with data stores and repositories to manage local and remote state.

* **Technical Detail:**
  * **Pattern:** Repository / Manager pattern (`com.example.ourcourt.data.repository.CourtRepository`, `LocalCourtRepositoryImpl`, `CommunityDataStore`, `HitListDataStore`, `ReviewDataStore`).
  * **Layering:**
    * **UI Layer:** Activities (`MainActivity`, `SignInActivity`) and Fragments (`DiscoverFragment`, `PartnersFragment`, `ProfileFragment`) rendering views and handling user input.
    * **Data / Domain Layer:** Repositories reading GeoJSON assets (`dc_tennis_courts.json`) and DataStores persisting local and Firebase state (`SharedPreferences` & Firestore).
  * **Dependency Injection:** Manual / Service locator pattern (passing context and initializing static data stores/managers).
  * **State Management:** Coroutines (`lifecycleScope`, `Dispatchers.IO`) for asynchronous asset loading and UI updates, combined with `SharedPreferences` and Firestore listeners.

```mermaid
graph TD
    UI[UI Layer: Activities & Fragments] -->|Requests / Actions| Manager[Managers & DataStores]
    UI -->|Query Courts| Repo[CourtRepository / LocalCourtRepositoryImpl]
    Repo -->|Read GeoJSON Asset| Assets[Local Assets: dc_tennis_courts.json]
    Manager -->|Local Cache / Prefs| LocalStorage[SharedPreferences]
    Manager -->|Cloud Sync| Firestore[Firebase Firestore & Auth]
```

---

## 6. DATA AND BACKEND
The app stores static tennis court data locally in a GeoJSON asset file, while user authentication, check-ins, reviews, and community posts are synchronized through Firebase.

* **Technical Detail:**
  * **Data Models:** `TennisCourtPlace`, `LatLng`, `PostItem`, `PartnerRequestItem`, `CheckInItem`, `CourtVisitItem` (`com.example.ourcourt.data.model.*`).
  * **Local Storage:** `SharedPreferences` (namespaced per user `our_court_prefs_$userId`), asset file `dc_tennis_courts.json` (67.2KB) loaded via `LocalCourtRepositoryImpl`.
  * **Backend & Collections:** Firebase Authentication (Email/Password) and Firebase Firestore (cloud collections for posts and partner requests).
  * **Step-by-Step Data Flow (Court Discovery):**
    1. `DiscoverFragment` requests nearby courts from `CourtRepository` (`LocalCourtRepositoryImpl.kt`).
    2. `LocalCourtRepositoryImpl` opens `dc_tennis_courts.json` from `assets/` on `Dispatchers.IO`.
    3. JSON is parsed into `TennisCourtPlace` objects containing coordinates, surface types, court counts, and lighting info.
    4. Distances are computed against user GPS location using the Haversine formula (`TennisCourtPlace.computeDistanceMiles`).
    5. Results are returned via `Result.success(courts)` to `DiscoverFragment`, which updates `CourtAdapter` to display the RecyclerView and map markers.

---

## 7. KEY USER FLOWS
The three most important user flows are discovering nearby courts, checking in to find a hitting partner, and creating a community partner request.

* **Technical Detail:**
  * **Flow 1: Discovering & Inspecting a Court**
    1. User opens app (`MainActivity` loads `DiscoverFragment.kt`).
    2. App requests location permission; if granted, fetches GPS location via `FusedLocationProviderClient`.
    3. `DiscoverFragment` loads courts from `LocalCourtRepositoryImpl` and displays them in a `RecyclerView` sorted by distance.
    4. User taps a court card; `CourtDetailsFragment.kt` is instantiated with court arguments and displayed.
  * **Flow 2: Checking In to a Court**
    1. From `CourtDetailsFragment`, user taps "Check In".
    2. App verifies user authentication (`AuthSessionManager.kt`); if signed out, prompts for sign-in (`AuthPromptUtils.kt`).
    3. User selects date, time, and play reason in `CheckInFragment.kt`.
    4. User taps "Confirm Check-In"; check-in is saved locally (`CheckInDataStore.kt`) and displayed in the court's active check-in list.
  * **Flow 3: Creating a Community / Partner Request**
    1. User navigates to Community tab (`PartnersFragment.kt`).
    2. User taps Floating Action Button (`fab_create_post`).
    3. `CreatePostActivity.kt` opens; user enters post content, selects court, and post type.
    4. User taps Submit; post is saved and displayed in the community feed.

---

## 8. CODE HIGHLIGHTS
Three concise code snippets demonstrate clean implementation of distance calculation, asset parsing, and activity result launching.

* **Technical Detail:**
  * **Snippet 1: Haversine Distance Calculation (`com.example.ourcourt.data.model.TennisCourtPlace.kt`)**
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
  * **Snippet 2: Coroutine Asset Parsing (`com.example.ourcourt.data.repository.CourtRepository.kt`)**
    ```kotlin
    override suspend fun getNearbyTennisCourts(
        userLocation: LatLng, radiusMeters: Double
    ): Result<List<TennisCourtPlace>> = withContext(Dispatchers.IO) {
        try {
            val jsonString = context.assets.open("dc_tennis_courts.json").bufferedReader().use { it.readText() }
            Result.success(parseCourts(jsonString, userLocation))
        } catch (e: Exception) { Result.failure(e) }
    }
    ```
    *Why it's interesting:* Uses Kotlin coroutines (`withContext(Dispatchers.IO)`) to offload heavy JSON asset parsing from the main thread.
  * **Snippet 3: Edge-to-Edge Window Insets (`com.example.ourcourt.MainActivity.kt`)**
    ```kotlin
    ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
        val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
        insets
    }
    ```
    *Why it's interesting:* Implements modern edge-to-edge system bar padding handling correctly using `ViewCompat`.

---

## 9. CHALLENGES AND SOLUTIONS
The codebase reflects solutions for handling offline-first local court datasets, asynchronous asset loading, user authentication state persistence, and map initialization fallbacks.

* **Technical Detail:**
  * **Offline Court Data:** Using a pre-packaged GeoJSON asset file (`dc_tennis_courts.json`) cached in memory (`cachedCourts`) in `LocalCourtRepositoryImpl` ensures instant court loading even without network connectivity.
  * **MapLibre Exception Handling:** Wrapped map initialization in `try-catch` blocks in `MainActivity` and `DiscoverFragment` to prevent crashes if native OpenGL map rendering fails on specific emulators or devices.
  * **User-Scoped SharedPreferences:** Preferences are namespaced per user ID (`our_court_prefs_$userId`) in `ProfileFragment` and managers to prevent data mixing between multiple accounts on shared devices.

---

## 10. PERMISSIONS, SECURITY, AND TESTING
The app requests location and internet permissions for mapping and backend sync, uses Firebase for secure authentication, and includes standard instrumented and unit test stubs.

* **Technical Detail:**
  * **Permissions Requested (`app/src/main/AndroidManifest.xml`)**:
    * `INTERNET`: Required for Firebase Authentication, Firestore sync, and loading online resources.
    * `ACCESS_FINE_LOCATION` & `ACCESS_COARSE_LOCATION`: Required for locating the user on the map and sorting nearby courts by distance.
  * **Security & API Keys:**
    * Google Places / Maps API keys are securely read from `local.properties` (`PLACES_API_KEY`) via Gradle manifest placeholders and `BuildConfig` fields (`buildConfigField("String", "PLACES_API_KEY", ...)`) so they are not hardcoded in source control.
  * **Testing:**
    * Instrumented UI test: `app/src/androidTest/java/com/example/ourcourt/ExampleInstrumentedTest.kt`.

---

## 11. PROJECT STATS
The project comprises approximately 12 screens/activities/fragments, 38 Kotlin source files, 86 XML layout/resource files, and nearly 15,000 lines of code developed over 63 git commits by 5 contributors.

* **Technical Detail (from git history and project analysis):**
  * **Screens / Destinations:** ~12 fragments/activities.
  * **Kotlin Source Files:** 38 files.
  * **XML Resource Files:** 86 files.
  * **Total Lines of Code:** ~14,838 lines (`wc -l`).
  * **Libraries:** ~13 major dependency declarations (`libs.versions.toml`).
  * **Git Commit Count:** 63 commits (`git log --oneline`).
  * **Contributors (5):** Caleb Harris, CalebHarris29, KamranMcIntosh-Ross, KamrantheBison, ProphetOgedengbe.
  * **Project Timeline:** November 5, 2026 to December 1, 2026.

---

## 12. LIMITATIONS AND FUTURE WORK
While the core discovery and check-in features are fully functional, some features rely on local mock stores or require expanded backend integration.

* **Technical Detail:**
  * **Local Mock Stores:** Some data stores (`HitListDataStore`, `CommunityDataStore`, `ReviewDataStore`) currently rely on local persistence / mock implementations rather than full real-time cloud synchronization for all edge cases.
  * **Social Features:** Direct messaging between matched players or push notifications for court check-ins are stubbed or conceptual.
  * **Future Work:** Integrate real-time WebSocket or Firebase chat for players who check in together, add push notifications via Firebase Cloud Messaging, and expand court datasets beyond the Washington, DC region.

---

## 13. SUGGESTED PRESENTATION POINTS
The top five most impressive and presentation-worthy aspects of the project highlight its practical utility, robust architecture, and polished UI.

* **Technical Detail (Ranked 1 to 5):**
  1. **Dual Map & List Discovery with Haversine Sorting:** Instant sorting and distance calculation of tennis courts relative to user GPS location using custom mathematical formulas.
  2. **Rich Community & Check-In System:** Real-time check-in flow allowing players to signal play intent and find hitting partners.
  3. **Robust Asset-Powered Performance:** Zero-latency court loading via local GeoJSON asset parsing (`dc_tennis_courts.json`) offloaded to coroutines.
  4. **Professional Material 3 UI & Edge-to-Edge Design:** Polished Android UI with modern edge-to-edge support, bottom navigation tabs, and dark/light adaptable styling.
  5. **Secure Firebase Authentication & Scoped Preferences:** Production-ready user authentication and user-namespaced local storage.
