# XML LAYOUT GUIDE

## Vocabulary
* **`match_parent`** = as big as the parent; **`wrap_content`** = as big as the content; **`0dp` + `layout_weight`** = share the remaining space proportionally.
* **`dp`** = size independent of screen density (1dp ≈ 1/160 inch); **`sp`** = same for text and follows the user's font-size setting.
* **margin** = space *outside* the view; **padding** = space *inside*.
* **`style="@style/..."`** applies a bundle of attributes defined in `values/styles.xml`. **`@color/x`**, **`@string/x`**, **`@drawable/x`**, **`@dimen/x`** reference resources.
* **`android:id="@+id/name"`** creates an id; Java reads it as `R.id.name`.
* Responsive: no fixed screen widths; `match_parent` + weights + `ScrollView`/`RecyclerView` + `maxLines/ellipsize`; bubbles use margins instead of fixed widths.
* All colours/spacing come from `DESIGN.md`: primary `#006699`, background `#F8F9FA`, cards white with 1dp `#E0E6ED` border and 8dp corners, urgent red `#D32F2F`, 8dp rhythm (4/8/12/16).

## Shared resources
| File | Role |
|---|---|
| `values/colors.xml` | Palette + status colours (fill/text/accent) |
| `values/themes.xml` | `Theme.ParaTn` (Material 3 Light, no action bar, light status bar, primary = medical blue) |
| `values/styles.xml` | Text styles (`Text.Headline/Title/Body/Muted/Label`), buttons (`Primary/Secondary/Tonal/Danger/Text`), `TextInput`, `Card`, `Chip` (checked = blue), `BottomNav`, circle image shape |
| `color/*.xml` | State selectors: chip background/text/stroke when checked, bottom-nav icon colour when selected |
| `drawable/ic_*.xml` | Outlined Material vector icons (tinted with `android:tint`) |
| `drawable/bg_*.xml` | Shapes: cards, inner boxes, banners, bubbles, avatar circle, dots |
| `menu/bottom_nav_menu.xml` | 3 tabs: `nav_requests`, `nav_messages`, `nav_profile` |

## Layouts (19)
### `view_top_bar.xml` (included with `<include layout="@layout/view_top_bar"/>`)
Horizontal `LinearLayout` 56dp: `btnBack` (48dp touch target, `ic_arrow_back`) + `tvTopBarTitle` (weight 1, ellipsize). Java: `UiUtils.setupTopBar(activity, R.string.x)`.

### `activity_login.xml` — `LoginActivity`
`ScrollView` (`fillViewport`) so the keyboard never hides fields → vertical `LinearLayout` centred: logo, "Para.tn", title "Espace Professionnel", hidden warning `tvConfigWarning`,
`tilEmail/etEmail`, `tilPassword/etPassword` (`app:endIconMode="password_toggle"` = show/hide eye), `tvForgotPassword` (clickable text, `minHeight 40dp`), `tvLoginError`, `btnLogin` (52dp), `progressLogin`, footer.
`TextInputLayout` draws the outlined box and floating label; the `TextInputEditText` inside holds the text. Errors: `til.setError("…")`.

### `dialog_email_input.xml` — forgot-password and add-secretary dialogs
`FrameLayout` padding 24/8dp containing `tilDialogEmail/etDialogEmail`.

### `activity_main.xml` — `MainActivity`
Vertical `LinearLayout`: `FragmentContainerView fragmentContainer` (height 0dp, weight 1 ⇒ takes all remaining space), 1dp divider, `BottomNavigationView bottomNav` (`app:menu`, style `Widget.Para.BottomNav` → blue active / grey inactive).

### `fragment_requests.xml` — Demandes
Root vertical. (1) **Top bar** 60dp: logo, "Para.tn" + "ESPACE PRO", `btnNotifications` with red `notificationDot` (FrameLayout overlay, `layout_gravity="top|end"`), `avatarContainer` (initials `tvAvatarInitials` + `ivAvatar` ShapeableImageView, circle via `shapeAppearanceOverlay`).
(2) `CoordinatorLayout` (height 0dp weight 1) containing an `AppBarLayout` and the content frame with `app:layout_behavior="@string/appbar_scrolling_view_behavior"`.
 * `headerBlock` has `layout_scrollFlags="scroll|enterAlways"` → collapses when you scroll the list: `tvContext` (shield icon via `drawableStart` + `drawableTint`), title/subtitle `tvSubtitle`, `tvSyncStatus` (EN DIRECT / HORS LIGNE), three stat cards (`tvStatNew`, `tvStatConfirmed`, `tvStatPending`, equal weights), search box (`etSearch`).
 * `HorizontalScrollView` > `ChipGroup chipGroupFilters` (`singleSelection`, `selectionRequired`, `singleLine`) with 7 `Chip`s `chipAll … chipClosed` (style `Widget.Para.Chip`: checked ⇒ blue background + white text). This row has no scroll flag so it stays pinned.
 * Content `FrameLayout`: `rvRequests` (`clipToPadding=false` so bottom padding scrolls), `progressRequests`, `layoutEmpty` (icon, `tvEmptyTitle`, `tvEmptyMessage`), `layoutError` (`tvErrorMessage`, `btnRetry`). Java toggles visibility so only one is shown.

### `item_request.xml` — one request card (`RequestAdapter`)
`MaterialCardView` (style `Widget.Para.Card`, margins 16/6) > horizontal LinearLayout: `viewStatusStripe` (4dp wide, `match_parent` tall, colour from Java) + content (weight 1, padding 12).
Row 1: `tvInitials` 40dp circle, name `tvPatientName` + `tvTimeAgo` (clock icon), badge `tvStatus` (styled in Java).
Grey `bg_inner_box`: `tvService` (bold), `tvAppointmentType` (pin icon), `tvDateTime` (calendar icon), `tvMessage` (italic, `maxLines=2`, `ellipsize=end`). `tvProposalHint` (hidden unless proposal).
Actions: `btnCall`, `btnMessage` (44dp icon buttons), `Space` weight 1, `btnDetails` "Voir détails ›" (`app:icon`, `iconGravity=textEnd`).

### `fragment_conversations.xml` / `item_conversation.xml`
Top bar + `rvConversations` + progress/empty/error. Item: card with initials circle 48dp, name + last message (single line, ellipsize), time and a round unread counter `tvConvUnread` (hidden when 0).

### `fragment_profile.xml`
Top bar + `ScrollView` > vertical: identity card (`tvProfileInitials`/`ivProfileImage` 88dp, name, specialty, role badge), optional `tvActingFor` banner (secretary), info card (label/value pairs: cabinet, phone, e-mail, address, role), four buttons: `btnEditProfile`, `btnManageSecretariat`, `btnSettings`, `btnLogout` (danger style).

### `activity_request_details.xml`
Vertical: included top bar; `FrameLayout` (weight 1) with `ScrollView scrollDetails` (invisible until data arrives), `progressDetails`, `tvDetailsError`; then the **fixed bottom action bar** `layoutActionBar` (white, elevation 8dp): `btnAccept` (primary, 52dp), and a row with `btnPropose` (tonal) + `btnRefuse` (outlined red).
ScrollView content = cards: status (`tvStatusBadge`, `tvRequestId`, `tvReceivedAt`) · `tvProposalBanner` · patient (initials, name, `tvPatientPhone` + `btnCall`, `tvPatientEmail`, `btnMessagePatient`) · appointment (`tvService`, `tvDate`, `tvPeriod`, `tvType`, `layoutAddress`/`tvAddress` shown only for HOME) · message (`tvPatientMessage` + grey banner "Ne partagez pas de détails médicaux sensibles.") · internal notes (lock icon, `tvNoteMeta`, `tilNote/etNote` multi-line with counter 2000 and placeholder "Ajouter une note interne (facultatif)...", `btnSaveNote`) · `layoutOtherActions` (`btnMarkContacted`, `btnCloseRequest`).

### `activity_chat.xml`
Top bar 64dp (`btnBack`, `tvChatInitials`, `tvChatPatientName`, `viewConnectionDot` + `tvConnectionStatus`); info banner (the sensitive-data disclaimer); `FrameLayout` weight 1 with `rvMessages`, `progressChat`, `tvChatEmpty`, `tvChatError`; bottom input row (`etMessage` rounded, `maxLines=4`, hint "Écrivez votre réponse..."; `btnSend` circular blue, `ic_send`). `windowSoftInputMode=adjustResize` (manifest) pushes the input above the keyboard.
### `item_message_incoming.xml` / `item_message_outgoing.xml`
`FrameLayout` > bubble `LinearLayout` with `layout_gravity` start/end and a 56dp opposite margin (max width without hard-coding). Incoming: white `bg_chat_incoming`; outgoing: blue `bg_chat_outgoing`, white text, `ivReadState` ✓✓ icon when read. Both expose `tvMessageText`, `tvMessageTime`.
*Design note:* the brief says "blue-grey" for outgoing bubbles, the mock-up uses the primary blue; the mock-up was followed (change `bg_chat_outgoing.xml` colour to `@color/para_secondary` for blue-grey).

### `activity_edit_profile.xml`
Included top bar + `ScrollView` with 8 `TextInputLayout`s (ids `tilFirstName` … `tilEmail`; e-mail `enabled=false`), error text `tvEditError`, `btnSaveProfile`, `progressEdit`. Input types (`textPersonName`, `phone`, `textUri`, …) choose the right keyboard.

### `activity_manage_secretariat.xml` / `item_team_member.xml`
Top bar, info banner, `rvTeam` + `progressTeam` + `tvTeamEmpty`, bottom `btnAddSecretary`. Item: initials, name, e-mail, red delete `btnRemove`.

### `activity_settings.xml`
Top bar + card of 3 rows (`rowNotifications`, `rowResetPassword`, `tvVersion`; 56dp rows, icon via `drawableStart`), privacy text, and `cardDev` (**hidden**, shown only if `BuildConfig.DEBUG`) with `btnSeedSample`.

### `activity_notifications.xml` / `item_notification.xml`
Top bar + `rvNotifications` + `progressNotifications` + `tvNotificationsEmpty`. Item: bell icon, title, body, time, red unread dot `viewNotifUnread`.

## IDs ↔ Java quick map
`etEmail → LoginActivity.etEmail` · `rvRequests → RequestsFragment.rvRequests` · `chipNew → RequestsFragment.chipNew` · `btnAccept → RequestDetailsActivity.btnAccept` ·
`etMessage/btnSend → ChatActivity` · `bottomNav → MainActivity` · `rvMessages → ChatActivity`. Any mismatch makes `findViewById` return `null` → crash; the project's checker script verified that every `R.id.*` used in Java exists in a layout.
