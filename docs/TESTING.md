# TESTING GUIDE

## 1. Create the Authentication users
Firebase console → *Authentication → Users → Add user*:
| E-mail | Password | Role |
|---|---|---|
| `pro1@test.paratn` (any e-mail you like) | choose | Professional A |
| `sec1@test.paratn` | choose | Secretary (authorised by A) |
| `pro2@test.paratn` | choose | Professional B (to prove isolation) |
| `sec2@test.paratn` | choose | Secretary NOT authorised by anyone |
| `patient1@test.paratn` | choose | Simulated patient |

Copy each user's **UID** (Users table).

## 2. Create the Firestore documents (console → Firestore → Start collection)
Document **IDs must equal the UIDs**.

`professionals/<UID of pro1>` — all fields are required (empty string is fine):
```
firstName: "Yassine"       (string)     lastName: "Riahi"        (string)
email: "pro1@test.paratn"  (string)     phone: "+216 20 000 001" (string)
specialty: "Kinésithérapeute"           cabinetName: "Centre El Manar II"
address: "El Manar II, Tunis"           profileImageUrl: ""
accountRole: "PROFESSIONAL"             isVerified: true   (boolean!)
```
Repeat for `pro2` (any names, `isVerified: true`).

`secretariats/<UID of sec1>`:
```
firstName: "Amina"  lastName: "Ben Ali"  email: "sec1@test.paratn"   ← lowercase!
phone: "+216 20 000 002"  accountRole: "SECRETARIAT"
```
Same for `sec2` (email `sec2@test.paratn`).

## 3. Test: authentication & authorisation
| # | Action | Expected |
|---|---|---|
| 1 | Log in as `pro1` | Main screen, header "Yassine Riahi — Kinésithérapeute, Centre El Manar II" |
| 2 | Log in as `patient1` (no documents) | Error "Ce compte n'est pas autorisé…", back on login, user signed out |
| 3 | Log in as `sec2` | Error "Aucun professionnel ne vous a encore autorisé…" |
| 4 | Set `pro1.isVerified` to false, log in as pro1 | Error "pas encore été vérifié" |
| 5 | Wrong password | "E-mail ou mot de passe incorrect." |
| 6 | "Mot de passe oublié ?" | Dialog → e-mail received |
| 7 | Show/hide password eye icon | Works |

Authorise the secretary **from the app** as pro1: *Profil → Gérer mon secrétariat → Ajouter un secrétaire → `sec1@test.paratn` → Autoriser.*
Check in console: `professionals/<pro1>/team/<sec1>` and `secretariats/<sec1>/authorizations/<pro1>` now exist. Log in as `sec1`: header starts with "Secrétariat ·", "Modifier mon profil" and "Gérer mon secrétariat" are hidden.
Remove the secretary in the app → `sec1` can no longer log in (message "Aucun professionnel…") and loses access to data.

## 4. Create sample requests
**Option A — debug button (fastest).** In `firestore.dev.rules` (NOT production!) publish it temporarily, run a *debug* build, *Profil → Paramètres → Générer des données d'exemple*. Creates 5 requests (statuses NEW, CONTACTED, VIEWED, REFUSED, NEW) and 1 conversation with 3 messages; all marked `isSample: true`, ids `sample_*`. **Re-publish `firestore.rules` afterwards.**

**Option B — by hand.** Collection `appointment_requests`, auto-ID:
```
professionalId: <UID pro1>      patientId: <UID patient1>     patientName: "Mohamed Ali Ben Salem"
patientPhone: "+216 20 000 003" patientEmail: "p1@example.com" patientAddress: ""
requestedService: "Rééducation post-opératoire"
requestedDate: (timestamp, tomorrow)   preferredPeriod: "MORNING" | "AFTERNOON" | "EVENING"
appointmentType: "CABINET" | "HOME"    message: "Bonjour, ..."   status: "NEW"
createdAt: (timestamp, now)
```
Use a real patient UID if you want chat to work later (conversation id = `<proUID>_<patientUID>`).

## 5. Test: Demandes
| # | Action | Expected |
|---|---|---|
| 1 | Open app | Spinner then cards sorted newest first; counters (Nouvelles / Confirmées / En attente) correct |
| 2 | Tap each chip | List filtered; active chip is medical-blue; counts in chip labels |
| 3 | Filter with no match | "Aucune demande ne correspond à ce filtre." |
| 4 | Type in search | Filters by name / service / phone |
| 5 | In console change a request's `status` | Card colour/badge changes live, no refresh |
| 6 | Add a request in console | Appears live |
| 7 | Airplane mode | Badge "HORS LIGNE"; cached data still shown |
| 8 | Sign in as `pro2` | Sees none of pro1's requests |
| 9 | Pro with no requests | Empty state "Aucune demande" |

## 6. Test: details and statuses
1. **Voir détails** on a NEW request → status immediately becomes **Vue** (also visible in list).
2. Type a note → *Enregistrer la note* → "Note enregistrée"; console: `request_private/<id>` created. Reopen → note is there with author.
3. **Accepter le rendez-vous** → confirm → status Acceptée; console: `appointments/<requestId>` exists (same id as the request), request has `appointmentId`; action bar disappears.
4. Try to double-accept: open the same request on 2 devices/accounts (pro + sec1) and tap simultaneously, or accept then try again → second attempt: "déjà été acceptée", **still exactly one** appointment document.
5. **Refuser la demande** → confirm → Refusée. **Clôturer** → Clôturée (no more actions).
6. **Proposer une autre date** → pick date + time → confirm → status Contactée, banner "Proposition envoyée…", `proposalStatus: PENDING`, **no appointment created**.
7. Simulate the patient: in console set `proposalStatus: "ACCEPTED_BY_PATIENT"` → banner turns "Le patient a accepté…" and the button becomes *Confirmer la date proposée*; tapping it creates the appointment with `startDate` = proposed date.
8. **Appeler** → dialer opens with the number. **Envoyer un message** → chat opens.

## 7. Test: messaging
1. Open chat from a request (needs `patientId` non-empty) → conversation `<pro>_<patient>` created.
2. Send a message → bubble on the right (blue, white text), time shown; "Envoi…" then time. Console: `conversations/<id>/messages/<msgId>`.
3. Simulate patient: add a message doc in console `{conversationId, senderId:<patientUID>, senderRole:"PATIENT", content:"Bonjour", timestamp:(now), isRead:false}` and set `conversations/<id>.unreadForProfessional` = 1 → bubble appears live on the left; Messagerie tab shows badge **1** and list shows unread count; opening the chat sets `isRead:true` and counter 0 → badge disappears.
4. Empty chat shows "Aucun message pour le moment". Airplane mode: bar shows "Hors ligne".
5. Login as `pro2` and try to open someone else's conversation: impossible from the UI; the rules block it (§8).

## 8. Test the security rules (Firebase Emulator — strongly recommended)
```
npm i -g firebase-tools
firebase emulators:start --only firestore,auth     # uses firebase.json + firestore.rules
```
Write a few checks with the `@firebase/rules-unit-testing` library, or use the *Rules Playground* in the console (*Firestore → Rules → Rules playground*). Minimum scenarios:
| Scenario | Expected |
|---|---|
| pro2 reads `appointment_requests` of pro1 | denied |
| sec2 (no authorisation) reads pro1's request | denied |
| sec1 (authorised) reads/updates status of pro1's request | allowed |
| patient1 reads `request_private/<id>` | denied |
| patient1 reads own request | allowed |
| pro1 updates `isVerified` or `accountRole` on own doc | denied |
| pro1 sets request `status` to ACCEPTED without creating the appointment | denied |
| pro1 changes CLOSED → NEW | denied |
| pro1 creates `appointments/xyz` with `requestId` ≠ doc id | denied |
| user not in conversation reads its messages | denied |
| sec1 writes `secretariats/sec1/authorizations/pro1` for itself | denied |
| anyone writes `notifications` | denied |

## 9. Regression checklist before a release
Login/logout · filter chips · status change live · accept without duplicate · refuse · propose · note privacy · call intent · chat real-time · unread badge · profile edit persisted (relaunch app) · secretary restrictions · airplane mode · rotation (state kept) · kill the process then reopen (the app restarts through the login screen, which silently restores the session because Firebase is still signed in; SessionManager is memory-only).
