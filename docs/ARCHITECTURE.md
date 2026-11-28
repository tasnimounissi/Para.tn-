# ARCHITECTURE (simple, same spirit as your `tp2` project)

## 1. Same idea as tp2, a little more organised
In `tp2` your screens (`MainActivity`, `RendezVousActivity`) are directly in the package `com.example.tp2`.
Here it is the same: **every screen is directly in `com.paratn.professional`**; only the supporting code is grouped in 4 small folders.

```
com.paratn.professional
│
├─ ParaApplication.java ............ runs once at app start (Firebase check, notification channel)
│
├─ LoginActivity.java .............. SCREEN  login + forgot password
├─ MainActivity.java ............... SCREEN  hosts the bottom navigation + the 3 tabs below
├─ RequestsFragment.java ........... TAB 1   « Demandes » (list, chips, search)
├─ ConversationsFragment.java ...... TAB 2   « Messagerie » (list of conversations)
├─ ProfileFragment.java ............ TAB 3   « Profil »
├─ RequestDetailsActivity.java ..... SCREEN  details of one request + accept / refuse / propose
├─ ChatActivity.java ............... SCREEN  chat with one patient
├─ EditProfileActivity.java ........ SCREEN  edit my profile
├─ ManageSecretariatActivity.java .. SCREEN  authorise / remove secretaries
├─ SettingsActivity.java ........... SCREEN  settings
├─ NotificationsActivity.java ...... SCREEN  bell list
├─ ParaFirebaseMessagingService.java  receives push notifications (Android Service)
│
├─ adapters/   RequestAdapter · ConversationAdapter · MessageAdapter · TeamAdapter · NotificationAdapter
│                 (one RecyclerView adapter per list; each declares its own small click interface)
├─ models/     Professional · SecretaryMember · AppointmentRequest · InternalNote · Conversation · Message · AppNotification
│              + enums RequestStatus · PreferredPeriod · AppointmentType · AccountRole
├─ data/       everything that talks to Firebase (the ONLY place importing Firestore/Auth):
│              AuthRepository · ProfessionalRepository · SecretariatRepository · RequestRepository
│              AppointmentRepository · ConversationRepository · MessageRepository · NotificationRepository
│              FirestoreMapper (document <-> object) · RepositoryCallback · RealtimeListener · SampleDataSeeder (debug only)
└─ utils/      Constants · SessionManager · FrenchDates · Validators · FirebaseErrorMapper · UiUtils
               ImageLoader · NotificationHelper · RequestTexts
```
Rule of thumb: **screens** show things and react to taps; **data/** reads/writes Firebase and holds the business rules
(e.g. `RequestRepository.changeStatus` refuses an illegal transition); **models/** are plain data; **utils/** are small helpers.
There is no `usecases/`, no `interfaces/` folder, no ViewModel: one class per responsibility, nothing duplicated.

## 2. The three layers, in one picture
```
 res/layout/*.xml  ◄── inflated by ──  Screens (Activities / Fragments)  ──► Adapters (lists)
                                              │ call
                                              ▼
                                        data/ (Repositories)  ──► Firebase Auth / Firestore / FCM
                                              │ build
                                              ▼
                                        models/ (plain objects)
```

## 3. Navigation
```
LoginActivity ──(login OK)──► MainActivity (BottomNavigationView, written ONCE in activity_main.xml)
                                ├─ RequestsFragment ──► RequestDetailsActivity ──► ChatActivity
                                │        └─ bell ──► NotificationsActivity
                                ├─ ConversationsFragment ──► ChatActivity
                                └─ ProfileFragment ──► EditProfileActivity / ManageSecretariatActivity / SettingsActivity
                                                  └─ logout ──► LoginActivity
```
The 3 fragments are added once and then shown/hidden, so the filter and scroll position survive a visit to another tab.

## 4. Data flow example — opening « Demandes »
1. `RequestsFragment.onViewCreated` → `RequestRepository.listenForProfessional(proId, listener)`.
2. The repository registers a Firestore **snapshot listener** (`appointment_requests WHERE professionalId == proId`).
3. Firestore calls back now and on **every** later change → `FirestoreMapper.toRequest` → list sorted → `listener.onChanged(list)`.
4. The fragment keeps the list, counts per status, applies chip + search filter, `adapter.submitList(filtered)`.
5. `onDestroyView` removes the listener.

## 5. Session and process death
`SessionManager` (memory) knows `uid`, `role` and the **acting professional** (the cabinet whose data is shown). If Android kills the process,
`MainActivity` detects `isReady() == false` before restoring anything and goes back through `LoginActivity`, which sees Firebase is still signed in
and silently rebuilds the session. It is a convenience, **never** a security control: security = Firestore rules.

## 6. Error handling
Repositories turn exceptions into French sentences (`FirebaseErrorMapper`) and call `onError(String)`. Screens show them in a Snackbar / error panel with « Réessayer ».
Business refusals (already accepted, forbidden transition) are normal results, not crashes.
