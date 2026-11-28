# الأوراد الإخلاصية — master reference (single source of truth)

> Re-read this file before every edit. Update it after every step. If it disagrees with anything
> else in memory, this file wins for facts; the user's own messages win over this file.
> Provenance note: every decision below reached me through Main (my parent), which relays
> Fathy's own Telegram messages by message id. Where a row cites Telegram <id>, that is the
> original message Main relayed; nothing in this file is an approval I invented.

Last updated: 2026-11-28 01:44 EET

---

## 1. What this is

Rebuilding Fathy's Sketchware app **الأوراد الإخلاصية** (original: package `com.my.al`,
versionName 2.0, label "6.4راد الطريقه الاخلاصيه.....", 219 MB) as a clean app with the same
145 text pages, byte-exact Arabic texts, the same image menu, the same 4 recordings and 8
counters, plus a premium Settings screen with an admin mode and in-app self-update.

New package **`com.fathyoman.awrad`**, app name **الأوراد الإخلاصية**.
Report to Main; **never message Fathy**; never send him the APK unless Main asks.

## 2. Decisions

| # | Decision | Source |
|---|----------|--------|
| D1 | Admin mode ships in the **first** build: premium Settings page (sci-fi/luxurious, vector icons, no emoji), "وضع المشرف" behind a password, broad powers (edit any text, add/delete pages, add images and audio, reorder menu, change colours and font, restore original). Password security not a concern. Originals immutable + manifest-verified, edits in an on-device overlay. | Telegram 28025824 |
| D2 | Keep this master file, updated every step, recoverable after a restart, also in the repo. Default admin password 1234 is fine. | Telegram 28028540 |
| D3 | Build the first version now; all text edits by us on request and rebuilt. | 28013803, 28016645 |
| D4 | Audio embedded at **Opus 32 kbps** (he confirmed compressed audio is clear). | 28009615, 28016645 |
| D5 | ONE app, not two. | 28010320 |
| D6 | Build on **GitHub Actions**, private repo `fathyoman/awrad-app`, fixed signing key in repo secrets, never ask him to paste keys in chat. | 28016645 |
| D7 | Drop the Drive share-revoke issue; stop retrying revocation. | Main 01:27 |
| D8 | Do not message Fathy; do not send the APK without Main asking first. | Main 01:33 |
| D9 | Self-update mirrors Nova: **no update host, no version.json**. Private repo Actions artifacts, read with a token Fathy pastes inside admin mode only (never in chat). Newest non-expired artifact named `Awrad-apk`; compare stored run id; `versionCode = run_number + 1000`. | Main 01:42 (Nova builder) |
| D10 | Self-update must offer **both**: a full APK when code changed, and a content-only pack (texts/images/audio) when only content changed; he picks. Content packs still verified against the manifest. | Telegram 28044991 |
| D11 | Repo name `fathyoman/awrad-app` approved. | Main 01:42 |

## 3. Source of truth files

| What | Path | Size / hash |
|------|------|-------------|
| Original APK (immutable, chmod 444) | `/downloads/work/awrad/awrad_source_v6.4.apk` | 218,954,584 B, sha256 `fa7fdcff6a5974097d95b9471e1e2390a998bc13d8c442e0a3b0d2ca17fecce2` |

## Build log

- vc 1036 (2026-11-28): StarFab toolbar overhaul per Fathy edits 28949567/28950578/28951793/28953599/28954350: panel now scrolls (ScrollView capped at 60% screen height); every pill is a labeled chip (vector icon + Arabic name); group captions for reader tools vs admin tools (admin chips gold-tinted); share buttons, copy button and favorites hidden in admin/developer mode (favorites and share still in normal reader mode; copy removed entirely as tap-to-copy covers it); auto-scroll (down arrow) kept in reading group; added exit-admin-mode pill. Bundle commit 3c54b1f. APK sha256 c76c699d733a9a4094a7e4ad17e85d289022d24240cab0adef293dc091c87c82. verify_apk: 254 pages, 0 differ.

- vc 1040 (2026-11-28): Settings rebuilt in the approved Nova style (Fathy 29046752): clean top bar, small section captions, flat rounded cards with gold icon rows and real switches, no collapsing; user sections = reading, display, look, sound, notifications, tasbeeh, backup, about; admin block only while admin session is active (password-only card otherwise); counter reset moved to tasbeeh; backup now user-facing. Today board (لوحة اليوم) is now a side drawer on the home screen's right edge, opposite the awrad list drawer: right-edge swipe + gold chip button in the top bar; BoardView extracted from BoardActivity so the same content runs in both. APK sha256 a281eb939f3f1a43aeeef40099153b5ab54ca22852296b50069790000e69c71b. verify_apk: 254 pages, 0 differ.

## Deferred from the ChatGPT 250-item list (28971468-28971471)

- Section 12 AI: deferred entirely (Fathy's standing decision).
- Sync, multi-user, multi-admin, other languages, update host (sections 13/15): online features, deferred.
- Voice search, import HTML, export PDF/TXT, quote image cards, PDF book reader: future.
- Quran extras (memorization tracking, asbab al-nuzul, similar-ayat): future; mushaf + tafsir + khatm plan already in.
- Home extras (rearranging board widgets beyond hide/order, daily wisdom source): board exists with reorder/hide; external wisdom source is offline-blocked.
- Flagships mapping: مجلس الورد اليومي = لوحة اليوم (done, now a drawer); خزانة الطريقة = المكتبة (done); الأرشيف الإخلاصي = partly done via backup history + per-page restore-original.


## Device-testing batch: drawer rebuild, cover cleanup, launch-on-home, board fixes (2026-11-28)

vc 1042, verify_apk: 254 pages, 0 differ. apk sha256
740fa42757f28e9e79f4065f9dec0289a7eb85962f6ec469e05c92a8b4e88e2f.

- Side menu rebuilt in Fathy's reference style: flat dark panel (4/5
  width), header with gold-ringed search circle (global search), title +
  subtitle, close X, التنقل caption, full-width tinted rounded rows with
  per-section icons over the live menu data (tap opens, long-press admin
  menu); fixed bottom: إضافة ورد جديد (green, admin-only), تحميل الأوراد
  المطلوبة (orange, runs the content-update check), الإعدادات + السجل
  half-width. Board drawer preserved on the right edge.
- MainActivity cover: all app-added overlays removed (gold rim, OrnView
  star, gold app name); the portrait shows pure original art.
- Launch: MainActivity.go() always opens MenuActivity with drawers
  closed; simple-home routing removed and the الواجهة البسيطة toggle
  dropped from settings.
- Board: Data.pageTitle() (menu-tree title walk) replaces pageLabel for
  all user-facing names; progress card reads "ما شاء الله، أتممت هدف
  اليوم - قرأت N صفحة" when done >= goal; header ornament 84dp at 0x18
  alpha top-left; tiny icons replaced with labeled gold chips (تخصيص
  always, الرئيسية only full-screen). Wisdom source line uses pageTitle.


## Reader batch: font control, uniform lists, slim title strip, $ markers (2026-11-28)

vc 1043, verify_apk: 254 pages, 0 differ. apk sha256
63fa0a15a6ea38d5e6ae910018dbc061021e7ad2a4426e114502826094c678ab.

- Font size control back on every reader page (Fathy 29103145): the
  reader strip is now a dark slim bar with gold-outlined A- / size / A+
  chips (tap the size for the classic dropdown), same 17-38 scale,
  persisted via Data.setFontSize. A "حجم الخط" chip also opens the same
  scale from the star toolbar in normal and admin modes.
- Stray "$" at the top of ورد الاستغفار (a555): it is in the ORIGINAL
  data - 7 text files carry $-only marker lines. Assets stay byte-exact
  (0 differ), so Data.text() now drops lines that hold only $ and
  spaces at render time, on originals and overlay edits alike.
- Clipped first line under the banner (29115692): checked - the banner
  is a separate view above the scroll area and cannot overlap text; the
  clip was the restored reading position mid-line. Top padding intact.
- Uniform list rows (29107076/29119031): Banners.row can now render a
  clean uniform plank (pattern background + centered Arabic title in the
  reader font, fixed height, same contrast) for lists whose original
  strips are mixed or faint. Applied to أدعية اليوم والليلة الموصطفوية
  (m56, 18 rows incl. دعاء المشي إلى المسجد وصلاة التسابيح) and آداب
  أولياء الرحمن (m133, 7 rows). أحكام فقهية (m83) keeps its original
  art - it is the uniform list he praised.
- Reader title strip slimmer (29116198): fixed 52dp height, center-crop
  keeps the calligraphy's middle band, consistent on every reader page.
- New asset titles.json: Arabic titles for all 251 menu entries,
  transcribed from the original calligraphy strips. Data.pageTitle()
  now resolves real Arabic names from it (fixes the raw-id board titles
  for good; menu-image paths and class ids never reach the screen).
## Image editing, updater card, dialogs, flat settings (2026-11-28)
- Admin image menu (29362743): in admin mode, tapping a page photo opens
  replace / delete / restore-original. Edits persist in the overlay
  (pages.<id>.imageEdits, index -> file or deleted) like text edits; undo
  works. Inline images get the same menu (replace keeps position). Readers
  still tap to zoom. The gray square on a2222 was img/default_image.webp,
  a 96x96 gray placeholder (its only use): hidden for readers, a labeled
  replaceable stub for admin.
- Settings "التحديث" card (29509795): version, status line, check button,
  GitHub token row (on device only), states for no token / up to date /
  new version (download+install or content only) / rejected token / no
  repo access / no internet. Admin-center copy kept.
- App-wide dark+gold dialog theme (29515001): AppTheme alertDialogTheme ->
  AwradDialog (res/values/styles.xml, drawable/dialog_bg.xml).
- Flat main Settings (29604415): no nested admin list. Admin mode shows one
  entry, "مركز المشرف", opening AdminHubActivity with all admin tools and
  the exit-admin row. Backup stays a launcher row to its own screen.
- Side-menu reference screenshots (29377855, 29412001): the original app's
  menu. Lists left as is (m83 original art, m56/m133 clean planks). Portrait
  header for our drawer waits for his reference; not built.
- Side drawers (29703313..29754686, final): LEFT (burger "القائمه" / left-edge
  swipe, 72% width) = the original main menu: portrait header (img/ggf_4.webp,
  theme drawerHeader) over the original calligraphy plank list, same art as the
  section lists. RIGHT (right-edge swipe, or the gold "لوحة اليوم" chip which
  opens its board tab) = two tabs: "التنقل" (colored compact rows, Arabic
  titles via Data.entryTitle, admin إضافة ورد جديد / إضافة قسم جديد, settings,
  log) and "لوحة اليوم" (today board + compact colored quick rows).
- assets/titles.json and changelog.txt now travel in the repo bundle (CI took
  assets from the Drive bundle, which lacked titles.json, so 1049 showed
  transliterated ids). Home image menu unchanged.
- Settings/admin hub/dialogs in the Nova look; update card with content-only
  option (code fingerprint in assets/_code.sha; packs apply only over the same
  installed build; Java/res/manifest changes need the full APK).
- Content pack checksum fix (29771935): the app verified delta packs
  (pack.json + only changed files) against a full-manifest layout, so every
  unchanged text counted as a mismatch ("151 file(s)"). Data.applyDeltaPack
  now verifies only the listed files + root and reports failures by class
  (texts / images / audio / data / missing).
- Left plank drawer: portrait is now the list's header row (scrolls with the
  planks), 64% of the old height (29810023).
- Updates: launch prompt asks once per version ("لاحقًا" remembered; installed
  build not re-offered: run-number compare, versionCode = run + 1000);
  hourly background check (UpdateJob, JobScheduler, persisted) posts a system
  notification once per version, tap opens the update dialog; Settings toggle
  "إشعار التحديثات" (default on, asks POST_NOTIFICATIONS on Android 13+).
  Xiaomi/MIUI and battery savers may delay background jobs.
- Downloader (29806468): artifact zip downloads to a .part file, resumes with
  HTTP Range, 6 retries with backoff, 30 s read timeout, redirects followed by
  hand (token only to api.github.com, never to the blob host), progress text,
  friendly Arabic errors, zip unpacked from disk (no 75 MB in memory).
- Auto-update (29817302): UpdateJob also applies content packs silently
  (notice "تم تحديث المحتوى") and downloads new APKs in the background, then
  notifies "نسخة جديدة جاهزة، اضغط للتثبيت"; the tap opens the system
  installer (Android always needs the user's confirmation). Settings toggle
  "تحديث تلقائي" (default on). Downloads retry with backoff (80 tries in the
  app, 12 per hourly job) and resume from the .part file.
- Admin edits and updates (29822243): edits live in files/overlay (overlay.json
  + images), separate from the shipped assets and from files/content (content
  packs). An APK upgrade keeps app data (same package, same CI signing key);
  content packs and the same-build check only clear files/content, never the
  overlay. Overlay wins over shipped text, so an edit hides a later shipped
  change on that same block (the compare-with-original screen shows it).
  Data.safetyBackup() saves a local backup before a pack applies or an APK
  installs. Only uninstalling the app, "restore all", or clearing app data
  removes edits.
