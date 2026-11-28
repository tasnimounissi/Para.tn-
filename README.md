# Para.tn — Espace Professionnel (Android, Java, XML, Firebase)

Professional mobile app of the Tunisian paramedical platform **Para.tn**: physiotherapists, speech therapists,
podiatrists, nurses… and their **authorised secretariat** manage patient appointment requests, talk to patients
and manage their profile.

| Item | Value |
|---|---|
| Language | **Java only** (no Kotlin, no Compose, no `.kt` file) |
| UI | **XML layouts only** (Material Components 3) |
| Backend | Firebase Authentication + Cloud Firestore + Cloud Messaging |
| minSdk / targetSdk / compileSdk | **27** (Android 8.1) / 34 / 34 |
| Android Gradle Plugin / Gradle / JDK | 8.5.2 / 8.7 / 17 |
| Package | `com.paratn.professional` |
| Design source | `stitch_para.tn_professional_mobile_app/` (DESIGN.md + 3 screen mock-ups) |

## What is in this project

```
ParaTnPro/                          
├─ app/
│  ├─ GOOGLE_SERVICES_JSON_PLACEHOLDER.txt   ← google-services.json here
│  └─ src/main/
│     ├─ AndroidManifest.xml
│     ├─ java/com/paratn/professional/
│     │   ├─ LoginActivity, MainActivity, RequestDetailsActivity, ChatActivity, EditProfileActivity,
│     │   │  ManageSecretariatActivity, SettingsActivity, NotificationsActivity   (screens, in the root like tp2)
│     │   ├─ RequestsFragment, ConversationsFragment, ProfileFragment            (the 3 tabs)
│     │   ├─ ParaApplication, ParaFirebaseMessagingService
│     │   ├─ adapters/  (5)   models/ (11)   data/ (12, Firebase)   utils/ (9)
│     └─ res/ layout (19) · drawable · values · color · menu · mipmap-anydpi-v26
├─ firestore.rules · firestore.dev.rules · firebase.json
├─ build.gradle · settings.gradle · gradle.properties · gradle/wrapper/gradle-wrapper.properties
└─ docs/  SETUP · TESTING · ARCHITECTURE · DATABASE · SECURITY_AND_BACKEND · CODE_GUIDE · XML_GUIDE
```

## Honest status — please read

**Implemented in the code**

* Login with Firebase Auth, "mot de passe oublié", role resolution (professional / secretariat), verified-account check.
* **Demandes**: real-time list from Firestore, 7 filter chips with counts, local search, counters, loading / empty / error states.
* **Détails de la demande**: patient + appointment + message cards, call button, internal notes (private collection),
  accept (atomic transaction, no duplicate), refuse, propose another date, mark contacted, close.
* **Messagerie**: conversation list with unread badge, real-time chat, timestamps, read marks, connection state.
* **Profil**: display, edit (persisted in Firestore), manage secretariat (authorise / remove by e-mail), settings, sign-out.
* Notification bell (internal `notifications` collection) and FCM service + token registration.
* Bottom navigation defined once (`MainActivity`) with unread badge.

**Requires YOUR Firebase setup (nothing works without it)**

* `app/google-services.json` (not provided — personal to your Firebase project). Without it the app starts and shows
  a clear "Firebase non configuré" message instead of crashing.
* Enable Email/Password sign-in, create the Firestore database, deploy `firestore.rules`.
* Create test accounts + their Firestore documents (professionals are **not** self-registered: see docs/TESTING.md).

**Requires an additional backend that is NOT included**

* Sending push notifications and creating `notifications` documents (needs Cloud Functions or the patient app) — see
  docs/SECURITY_AND_BACKEND.md for the design and a code sample.
* Creating/verifying professional and secretariat accounts at scale (admin tool / Cloud Function).
* The **patient app** that creates requests and answers proposals. For tests you create requests in the console or with
  the debug "Générer des données d'exemple" button.

**Not verified** (be aware — I could not do this in my environment)

* **The project has not been compiled with Gradle** (no Android SDK available here). I verified: all XML files are
  well-formed, every `@string/@color/@drawable/@id/@layout/@style` and every `R.*` reference in Java resolves to a
  defined resource, all 50 Java files parse without syntax error, every class named in the manifest exists, no `.kt`
  file. A first Gradle sync may still surface small type-level issues; they should be quick to fix.
* **Firestore rules were not run in the emulator.** Test them (docs/TESTING.md §7) before real use.
* Not tested on a device.

**Intentionally simplified vs. the mock-ups** (the data model in the brief has no field for them)

attachments/PDF in requests and chat, map card, "Prioritaire", availability card, quick-reply chips, patient age/CNAM,
online presence of the *patient* (the chat bar shows *your* connection state instead), profile photo upload (URL field
only; add Firebase Storage later), Inter font (system Roboto is used — allowed by the brief; see docs/SETUP.md §9).
There is **no agenda screen**: accepting a request creates a document in `appointments/`, which is the agenda's data
source, but the agenda UI is out of the three requested screens.

## Quick start (details in docs/SETUP.md)

1. Install Android Studio (Koala or newer) with JDK 17; open the `ParaTnPro` folder.
2. Firebase console → create project → add Android app `com.paratn.professional` → download `google-services.json`
   → put it in `app/`.
3. Enable **Authentication → Email/Password**, create **Firestore** (production mode), paste `firestore.rules`.
4. Sync Gradle, run. Create test data following docs/TESTING.md.
