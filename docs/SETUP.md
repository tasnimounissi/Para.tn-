# SETUP — installation and Firebase configuration, step by step

## 1. Install the tools
1. Android Studio **Koala (2024.1)** or newer (it bundles JDK 17). Download: developer.android.com/studio.
2. In *SDK Manager* install **Android SDK Platform 34** and *Build-Tools*. (The app runs on Android 8.1 / API 27 and above.)
3. An emulator (*Device Manager → Create device*, e.g. Pixel 6, API 34 image **with Google Play** so that FCM works) or a phone with USB debugging.

## 2. Open the project
*File → Open →* select the `ParaTnPro` folder. Android Studio reads `gradle-wrapper.properties` and downloads Gradle 8.7.
> The file `gradle-wrapper.jar` is not included (binary). If Studio complains, choose *File → Settings → Build Tools → Gradle → Use Gradle from 'wrapper' properties*, or run `gradle wrapper` once.

Wait for *Gradle sync* to finish (first time: several minutes). The project syncs even **without** `google-services.json`.

## 3. Create the Firebase project
1. console.firebase.google.com → *Add project* (Google Analytics not needed).
2. *Project overview → Add app → Android*. **Package name must be exactly** `com.paratn.professional`. Skip the SHA-1 for now (not needed for e-mail login).
3. Download **`google-services.json`** and copy it to **`ParaTnPro/app/google-services.json`** (next to `app/build.gradle`).
   Never commit it with real keys to a public repository (it is in `.gitignore`).
4. Sync Gradle again (the build file applies the Google Services plugin automatically when the file exists).

## 4. Enable Authentication
*Build → Authentication → Get started → Sign-in method → Email/Password → Enable.*

## 5. Create Firestore and deploy the rules
1. *Build → Firestore Database → Create database → Production mode →* choose a region close to Tunisia (e.g. `eur3` / `europe-west`).
2. *Rules* tab → paste the full content of **`firestore.rules`** → *Publish*.
   (Or with the CLI: `npm i -g firebase-tools`, `firebase login`, `firebase use <project-id>`, `firebase deploy --only firestore:rules`.)
3. Queries used by the app need **no composite index** (one equality filter, sorting is done in memory).

## 6. (Optional) Cloud Messaging
Nothing to configure for the app to build. To actually *send* pushes you need a backend — see SECURITY_AND_BACKEND.md §6.
On Android 13+ the app asks the notification permission at first launch.

## 7. Run
Select the `app` configuration and an emulator/device → ▶. The first screen is the login. Then follow **TESTING.md** to create accounts and data.

## 8. Dependency choices (app/build.gradle)
| Dependency | Why |
|---|---|
| `compileSdk 34`, `targetSdk 34`, `minSdk 27` | minSdk 27 = requirement. compile/target 34 = what current libraries (Material 1.12, AndroidX) require and Google Play expects; the app still installs on 8.1. |
| AGP 8.5.2 + Gradle 8.7 + JDK 17 | A matching, current trio (AGP 8.5 requires Gradle ≥ 8.7 and JDK 17). |
| `androidx.appcompat 1.7.0`, `material 1.12.0` | Activities/dialogs and Material 3 widgets (chips, cards, bottom navigation, text fields). |
| `constraintlayout 2.1.4` | Available for layouts (current layouts mainly use Linear/Frame/Coordinator). |
| `recyclerview 1.3.2` | Lists (`ListAdapter` + `DiffUtil`). |
| `firebase-bom 33.1.2` | One version number keeps Auth / Firestore / Messaging compatible. |
| `firebase-auth`, `firebase-firestore`, `firebase-messaging` | Required by the brief. |
| *Not used on purpose* | Kotlin, Compose, Room/SQLite, Glide (tiny `ImageLoader` instead), ViewModel/LiveData (simple listeners are easier for a beginner). |

## 9. Optional: use the Inter font
Download Inter from fonts.google.com, put `inter_regular.ttf`, `inter_medium.ttf` in `res/font/`, create a `font-family` XML and change `android:fontFamily` in `themes.xml` and `styles.xml`.

## 10. Common problems
| Symptom | Fix |
|---|---|
| Login screen shows "Firebase n'est pas configuré" | `google-services.json` missing/misplaced → step 3, then *Build → Rebuild*. |
| "Ce compte n'est pas autorisé…" after a successful password | The Firestore documents for the account do not exist (TESTING.md §2). |
| "Accès refusé" everywhere | Rules not published, or `isVerified` is not the boolean `true`, or wrong UID in document id. |
| Requests list empty | `professionalId` of the request ≠ UID of the professional. |
| `SDK location not found` | Studio creates `local.properties` itself; or set it in *File → Project Structure*. |
