# FIRESTORE DATABASE DESIGN

Principles: no medical records (only a short free-text message the patient is told not to fill with sensitive data),
least privilege, authorisation checked by **Security Rules**, no composite index needed.
Timestamps are Firestore `Timestamp`. Enum-like fields are stored as upper-case strings.

```
professionals/{proUid}
   └─ team/{secretaryUid}
secretariats/{secretaryUid}
   └─ authorizations/{proUid}
appointment_requests/{requestId}
request_private/{requestId}          ← internal notes (same id as the request)
appointments/{requestId}             ← SAME id as the request (anti-duplicate)
conversations/{proUid_patientUid}
   └─ messages/{messageId}
notifications/{notificationId}
fcm_tokens/{uid}
```

## professionals/{proUid}
| Field | Type | Notes |
|---|---|---|
| firstName, lastName | string | required, ≤ 60 |
| email | string | copy of the Auth e-mail (not editable in app) |
| phone, specialty, cabinetName, address | string | editable by the professional |
| profileImageUrl | string | `https://…` or "" |
| accountRole | string | `PROFESSIONAL` |
| isVerified | bool | set by the administrator only; the app refuses unverified accounts |

Created by the admin. Read: any signed-in user (a public-directory-like card, **no private data inside**).
Write: only the owner, only the 7 editable fields (`hasOnly`), never `isVerified`/`accountRole`/`email`.
Sub-collection `team/{secretaryUid}`: `{secretaryId, firstName, lastName, email, phone, addedAt}` — readable by the professional only,
written by the professional (batch with the matching `authorizations` doc).

## secretariats/{secretaryUid}
`firstName, lastName, email (lowercase), phone, accountRole: "SECRETARIAT"`. Created by the admin.
Read: the secretary himself, or a professional account (to find a secretary by e-mail). Trade-off: any professional can list secretary
profiles. A Cloud Function "lookup by e-mail" would remove this (SECURITY_AND_BACKEND.md §5).
Sub-collection `authorizations/{proUid}`: `{professionalId, cabinetName, addedAt}`. **This document is the authorisation.**
Created/deleted only by that professional (a secretary can also delete = leave).

## appointment_requests/{requestId}
| Field | Type | Written by |
|---|---|---|
| patientId, professionalId | string (UIDs) | patient app at creation |
| patientName, patientPhone, patientEmail, patientAddress | string | patient app |
| requestedService | string | patient app |
| requestedDate | timestamp | patient app |
| preferredPeriod | `MORNING`/`AFTERNOON`/`EVENING` | patient app |
| appointmentType | `CABINET`/`HOME` | patient app |
| message | string ≤ 1000 | patient app |
| status | `NEW`,`VIEWED`,`CONTACTED`,`ACCEPTED`,`REFUSED`,`CLOSED` | creation = `NEW`; then cabinet team (valid transitions only) |
| createdAt | timestamp (= server time) | patient app |
| updatedAt, handledBy | timestamp, uid | cabinet team |
| proposedDate, proposedPeriod, proposalStatus | timestamp, string, `PENDING`/`ACCEPTED_BY_PATIENT`/`DECLINED_BY_PATIENT` | team sets `PENDING`; patient answers |
| appointmentId | string | team, in the accept transaction |

Read: the patient who owns it, or the cabinet team (professional / authorised secretary).
**Main query:** `where professionalId == <acting pro>` (no `orderBy` ⇒ no composite index; sorted by `createdAt` in memory).
Status filter = in-memory (counts for chips come free). For thousands of requests, switch to `where status == X` + `orderBy createdAt` and create the composite index suggested in Logcat.

## request_private/{requestId} — internal notes
`{professionalId, note (≤2000), updatedBy, updatedByName, updatedByRole, updatedAt}`.
**Why separate?** Firestore cannot hide a field. The patient may read his own request, so a note stored in it would leak.
Only the cabinet team can read/write. (`AppointmentRequest.internalNote` in Java is filled from here.)

## appointments/{requestId}
`{requestId, professionalId, patientId, patientName, patientPhone, service, startDate, period, appointmentType, status: SCHEDULED|CANCELLED|DONE, createdBy, createdAt}`.
The document id **is** the request id ⇒ at most one appointment per request. Created in the same transaction that sets the request to
`ACCEPTED`; rules require (`getAfter`) that the request ends `ACCEPTED`, and (`existsAfter`) that `ACCEPTED` is only reachable together with
the appointment. Query for an agenda: `where professionalId == X` (+ `orderBy startDate` with a composite index).

## conversations/{proUid_patientUid}
`{professionalId, patientId, patientName, requestId, participants:[pro, patient], lastMessage, lastMessageAt, unreadForProfessional, unreadForPatient, createdAt}`.
One conversation per pair; deterministic id ⇒ no duplicates. Read: the patient or the cabinet team. Update: only preview + counters.
Query: `where professionalId == X` (sorted in memory).
### conversations/{id}/messages/{messageId}
`{conversationId, senderId, senderRole: PATIENT|PROFESSIONAL|SECRETARIAT, content (1..2000), timestamp, isRead}`.
Sub-collection (instead of a top-level `messages/`) so that rules can protect the whole thread by looking at the parent.
Query: `orderBy timestamp ASC` (single field = automatic index). Create: sender must be a participant and `senderId == auth.uid`, role must match.
Update: only `isRead: true`, only by someone who is **not** the sender.

## notifications/{id}
`{professionalId, type, title, body, requestId, isRead, createdAt}` — created by backend only; the team reads and flips `isRead`.

## fcm_tokens/{uid}
`{token, professionalId, updatedAt}` — written by the device owner, readable by nobody on the client (a backend reads with Admin SDK). Deleted at logout.

## Relationships
`appointment_requests.professionalId → professionals/{id}` · `appointments/{id}` = `appointment_requests/{id}` ·
`request_private/{id}` = `appointment_requests/{id}` · `conversations.requestId → appointment_requests` ·
`secretariats/{s}/authorizations/{p}` ⇄ `professionals/{p}/team/{s}` (kept in sync by one batch).
