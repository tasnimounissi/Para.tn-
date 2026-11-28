# ACCOUNTS, ROLES, SECURITY RULES, BACKEND

## 1. How authentication and authorisation work
1. **Authentication** (Firebase Auth): proves *who* you are (e-mail + password). No hard-coded credentials exist in the code.
2. **Authorisation** (Firestore): `AuthRepository.resolveAccount()` looks the UID up:
   * `professionals/{uid}` exists → role PROFESSIONAL, must have `isVerified == true`.
   * else `secretariats/{uid}` exists **and** has ≥ 1 document in `secretariats/{uid}/authorizations` pointing to a *verified* professional → role SECRETARIAT, acting for that professional.
   * otherwise: signed out and refused. A random Firebase user (e.g. a patient) therefore cannot enter.
3. **Secretary ≠ access to everybody.** Access = existence of `secretariats/{secretary}/authorizations/{professional}`. Only that professional can create/delete it.
4. The UI hides what a role may not do (secretary: no "Modifier mon profil", no "Gérer mon secrétariat"), **but the real protection is in the rules** (client checks can be bypassed).

## 2. Rule design (see `firestore.rules`, heavily commented)
* Default deny. Helper functions: `isOwner(pro)`, `isSecretaryOf(pro)`, `canAccessPro(pro)` (owner or authorised secretary, pro verified).
* Writes use a **whitelist of fields** (`affectedKeys().hasOnly([...])`) and **valid state transitions** (`validTransition`).
* `ACCEPTED` can only be written together with the appointment (`existsAfter`) and the appointment only if the request ends `ACCEPTED` (`getAfter`).
* Internal notes live in `request_private` (patients can't read them).
* Messages: read/write only by conversation participants or the cabinet team; the `senderRole` must match the real identity.
* `notifications` and creation of professionals/secretaries/authorisations-by-others: **denied to clients**.
* Rules cost: each `get/exists` counts (limit 10 per request, 20 per batch/transaction). The rules were designed to stay below this, but verify in the emulator.

## 3. Deploy and test
Console: *Firestore → Rules → paste → Publish*. CLI: `firebase deploy --only firestore:rules`. Test with the emulator and Rules Playground (TESTING.md §8).
`firestore.dev.rules` adds a DEV-ONLY block for the sample-data button — never deploy it to production.

## 4. What is *not* protected by rules (be aware)
* A professional can read the profile card of any other professional (public directory by design) — it contains no private data.
* A professional can list/search secretary profiles (name/e-mail/phone) to add them — see §5.
* The internal `isVerified` flag is a field, not a custom claim. Anyone able to edit Firestore as admin can flip it; clients cannot.
* Patient phone/e-mail are in the request on purpose (the cabinet must call back). Don't store anything medical.

## 5. Is a trusted backend (Cloud Functions) necessary?
| Need | Without backend | Recommendation |
|---|---|---|
| Create/verify professional accounts | manual in console | Admin tool or Function `onCall` restricted to admins; use **custom claims** (`role`, `verified`) instead of reading documents in rules (cheaper, safer) |
| Create secretary account | manual | Function that creates the Auth user + `secretariats` doc + sends invitation |
| Find a secretary by e-mail | rules allow professionals to list `secretariats` | Function `authorizeSecretary(email)` that does the lookup server-side and removes the `list` permission |
| Create `notifications`, send **push** | impossible from the client (rules deny) | **Necessary**: Function triggers (below) |
| Prevent a malicious *patient* from spamming a cabinet | rules limit the shape only | Rate limiting / App Check / Function |
| Accept request + appointment | **no backend needed**: client transaction + rules | Already atomic |

## 6. Sample Cloud Function for notifications and push (NOT included in the project, not deployed)
`functions/index.js` (Node 20, firebase-functions v5):
```js
const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const admin = require("firebase-admin");
admin.initializeApp();

exports.onNewRequest = onDocumentCreated("appointment_requests/{id}", async (event) => {
  const r = event.data.data();
  await admin.firestore().collection("notifications").add({
    professionalId: r.professionalId, type: "NEW_REQUEST", title: "Nouvelle demande",
    body: `${r.patientName} — ${r.requestedService}`, requestId: event.params.id,
    isRead: false, createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });
  // tokens of the professional and of authorised secretaries
  const tokens = await admin.firestore().collection("fcm_tokens")
      .where("professionalId", "==", r.professionalId).get();
  const list = tokens.docs.map(d => d.data().token);
  if (list.length) await admin.messaging().sendEachForMulticast({
    tokens: list, notification: { title: "Nouvelle demande", body: r.patientName }});
});
```
Deploy: `firebase init functions` → `firebase deploy --only functions` (requires the Blaze plan). Do the same for new messages.
**Never put a service-account key in the Android project**; Functions use the project's default credentials.

## 7. Production hardening checklist
Enable **Firebase App Check** (Play Integrity) · restrict the API key to the Android package + SHA-256 · enable e-mail enumeration protection ·
set password policy / MFA for professionals · add Crashlytics · move roles to custom claims · define data-retention for messages (GDPR / Tunisian INPDP law 2004-63).
