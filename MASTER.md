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
| Drive file of the original | id `1KphoZOB-HPwwce8TDNYmUhmL2kGEmRTF` | account fathyoman44@gmail.com |
| Text extraction + manifest | `out/pages/`, `out/pages_manifest.json` | 145 classes / 156 strings / 1,008,706 chars / 1,814,325 UTF-8 bytes |
| Menu tree / sitemap / layouts | `out/nav_tree.json`, `out/sitemap.json`, `out/layouts_all.json`, `out/menu_geometry.json` | 253 menu entries |
| App assets (generated) | `app/src/main/assets/` | 485 files, 46.7 MB |
| Built APK | `build/awrad.apk` | 46.9 MB unpacked, 44.95 MB file |
| Asset bundle for CI, part 1 | Drive id `1fm3jEMVeyJY4h_f4t4RHbHiPGCrCRjwq` | 20.3 MB, 99 files |
| part 2 | Drive id `1EdwEFSdVnCI3TBFcTBCyXIm_p1B6LiTM` | 20.9 MB, 80 files |
| part 3 | Drive id `1N4I5eFuNBVlTOrScW9ZB85okw-uqOvPG` | 3.5 MB, 306 files |

Text manifest root as shipped: **`6d35e93ee6282b86faac75061a4ba1b1e0b2e239418198e1e7b9dba0f4e0e001`**
(definition: sha256 over sorted lines `"<file>  <sha256>\n"`). An earlier ad-hoc value
`24ece2ee…` was produced by a script whose exact definition was never recorded; the underlying
files and per-file hashes are unchanged, and the current root is reproducible by
`tools/verify_apk.py`.

## 4. Repo layout (fathyoman/awrad-app, private)

```
build.sh                     aapt2 -> javac -> d8 -> zipalign -> apksigner (no Gradle)
app/src/main/AndroidManifest.xml
app/src/main/res/            strings, colours, theme, 14 vector icons, launcher icon
app/src/main/java/com/fathyoman/awrad/
  Data.java                  assets + overlay + content packs + manifest verify
  Ui.java                    shared view helpers (cards, pills, rows)
  MenuActivity.java          drawer / submenu (original images, order, per-button heights)
  MainActivity.java          launcher = root menu
  PageActivity.java          page: background, text blocks, images, audio bars, 8 counters
  SettingsActivity.java      premium settings + admin gate
  AdminActivity.java         admin root + page list + update flow
  PageAdminActivity.java     edit texts, pick background image / audio, restore page
  MenuAdminActivity.java     reorder, delete, add menu entries
  Update.java                GitHub Actions artifacts client (token, apk + content pack)
  ApkProvider.java           content:// for the installer
tools/make_content_pack.py   content-only pack builder (diff vs baseline)
tools/verify_apk.py          static checks, used by CI
.github/workflows/build.yml  apk job + content-pack job
MASTER.md                    this file
```

**Assets are not in the repo.** CI downloads the three Drive parts above (public read-only)
and unpacks them into `app/src/main/assets`. Nothing personal is in them: only the app's own
pages, images and audio.

## 5. Build

Local: `VERSION_CODE=1001 VERSION_NAME=1.1 ./build.sh` (JAVA_HOME=jdk-17, build-tools 33.0.2,
platform android-33). CI sets `VERSION_CODE = run_number + 1000` (D9) and signs with the
keystore from secrets `KEYSTORE_BASE64` / `KEYSTORE_PASS` (alias `awrad`).

Local test key: `~/awrad-keys/release.jks`, pass `awrad2026`, alias `awrad`,
SHA-256 `497d0cc2a833a105c46825f23352091dffe78a992f39b405f0c8fdfe2efa7a6c`.
**The same key must be used for every build** or Android refuses to install over the app.

Checks that must pass before a build counts (`tools/verify_apk.py`):
151 text files match the manifest, manifest root reproduces, every referenced asset exists,
every menu entry points at a real page, and (locally) 0 pages differ from the original extraction.

## 6. App design (v1)

- Drawer: original 180 entries, original title images, original per-button heights/margins
  (100/111/120/130 dp variants), header banner 300 dp, container background, RTL.
- Pages: original background image, `yyyy.ttf`, per-block size/colour/bold from the original
  layouts, selectable text; audio bars with play/pause + seek; 8 counters on الوظيفة (tap +1,
  long-press reset, reset-all); image pages (Quran mushaf, 63 page images) as a scroll.
- Settings: dark gradient + gold, vector icons, rows for admin mode, font + size, colours,
  restore all, about (pages count, manifest check result, whether edits exist).
- Admin: edit any text block, add/delete pages, add background image, add audio, reorder/add
  menu entries, change font and colours, change password, restore per page or all.
- Data: `assets/text/<page>/s<i>.txt` byte-exact + `assets/manifest.json`;
  overlay in `filesDir/overlay/`; content packs in `filesDir/content/` (override assets,
  cleared automatically when the installed versionCode changes).
- Self-update (D9/D10): admin pastes a GitHub token once (stored on device), app lists
  Actions artifacts, offers `Awrad-apk` when the run differs from the last installed run, and
  `Awrad-content-v<N>-b<base>` when N > applied content version and base matches the installed
  run; content packs are verified (per-file sha256 + pack root) before being applied.

## 7. Status

- [x] Source APK download + integrity
- [x] Inventory, audio extraction, text extraction + manifest
- [x] Menu tree, sitemap, page layouts, per-button geometry
- [x] Assets generated (WebP q80 images, Opus 32k audio, 485 files, 46.7 MB)
- [x] App sources, local APK build, signing (46.9 MB, verify OK, 0 pages differ)
- [x] Admin mode + settings + overlay + restore
- [x] Self-update: artifacts client, token flow, APK + content pack, pack verification
- [x] CI workflow written (apk + content pack jobs), asset bundle hosted, links verified anonymous
- [x] Push the repo to fathyoman/awrad-app (cloud browser, paced) and run the first CI build
- [x] Fix the MenuActivity startup crash (manifest declaration + CI manifest audit)
- [x] Launcher icon from Fathy's photo (all densities + adaptive icon)
- [x] Put the keystore in repo secrets (browser UI; needs Main/Fathy, never chat)
- [ ] Fathy pastes the Actions-read token in admin mode once
- [ ] Report: APK size, pages that differ, what is untested on a phone

## 8. Open items

- Nothing has run on a device or emulator yet: this box has no KVM and 1 GB RAM. First-launch
  behaviour is the one thing not proven; say so plainly in the handoff.
- Pushing the repo goes through the cloud browser signed in as fathyoman (config-h,
  `--save-cookies`), 35–45 s between actions, one build at a time.
- GitHub is not connected as a tool here, so the repo cannot be read or written through it.
- Artifact retention: GitHub keeps Actions artifacts 90 days; expired ones are filtered out.
- Content packs cannot express deletions in v1 (a removed page still exists on devices that
  already applied it) - note if it ever matters.

## 9. Repo state and first build (28 Nov 2026)

Repo `fathyoman/awrad-app`, private, branch `main`. Layout:

| path | what it is |
| --- | --- |
| `unpack.py` | expands the source bundle; reads `src_bundle.json`, `.json.gz` or `.json.gz.b64` |
| `src_bundle.json.gz.b64` | base64 of the gzipped source bundle (34 files: java, res, manifest, build.sh, verify_apk.py, make_content_pack.py) |
| `.github/workflows/main.yml` | CI: job `build apk` (assets -> unpack -> sign -> build -> verify -> artifact) and job `content pack` |
| `MASTER.md`, `README.md` | docs |

Secrets `KEYSTORE_BASE64` and `KEYSTORE_PASS` are set on the repo. versionCode = run_number + 1000.

Run 46087321223 (commit 6475a0b) is the first fully green run, both jobs:

- `Awrad-apk` 42.8 MB zip, sha256 `327853e3d3fdf68994eab963d3ebb4f3b966e8d9e12596d92d88a97f4ebcfa6d`
- `Awrad-assets-snapshot` 42.7 MB, sha256 `418ef7af6b16acfbfc63e385f957b14c4cd3afb5cef294ce4760af505f905da4`
- `Awrad-content-v3-b3` 9.1 KB, sha256 `a993650e95570f122561dea1d950db34d767dc6cd4e244863d31bf599b6aee14`

The 42.8 MB is the artifact zip; the APK inside is 44,899,102 bytes (local build 44,951,530).
Content gate: `verify_apk.py` runs inside CI and passed - 151 pages compared, 0 differences,
manifest root `6d35e93ee6282b86faac75061a4ba1b1e0b2e239418198e1e7b9dba0f4e0e001` matches the
shipped manifest, 0 missing assets, 253 menu items, 0 problems.

How the files got there: the GitHub upload-files page returned HTTP 400 for every commit, so
files were created through the code editor. The editor's name field only works for root-level
files; the workflow was created through Actions -> "set up a workflow yourself", which lands at
`.github/workflows/main.yml`.

Open: the APK has not been installed on a phone. Nothing has run on a device or emulator.

## 10. Builds 1004-1010 and the crash work (28 Nov 2026)

versionCode = run_number + 1000. Run numbers and the versions Fathy saw:

| run | versionCode | what it carried |
| --- | --- | --- |
| 3 | 1003 | first build, original flat pages |
| 8 | 1008 | banners, splash, black top bar, reader settings |
| 9 | 1009 | crash guards, 2 s splash, crash report on disk |
| 10 | 1010 | diagnostics screen, app log, crash screen link |
| 11 | 1011 | MASTER.md refresh (docs only) |
| 12 | 1012 | startup crash fixed (MenuActivity added to the manifest), launcher
icon from Fathy's photo, manifest audit in CI |
| 13 | 1013 | content-pack base skips the current run's own snapshot |

Build 1008 (and 1011) crashed for Fathy right after the splash:
ActivityNotFoundException for MenuActivity, thrown from MainActivity.go.
Root cause: MainActivity used to inherit MenuActivity, so MenuActivity was
never started directly and was never declared in AndroidManifest.xml; the
splash rework in 1009 started it with an explicit Intent. Fixed in 1012 by
declaring it, and `tools/check_manifest.py` now fails the build if any class
started via an explicit Intent is missing from the manifest (runs in build.sh
and as its own CI step, with an aapt2 dump of the built APK's manifest).

Launcher icon (1012): Fathy's photo of the three, square-cropped with the
faces inside the adaptive safe zone, all mipmap densities (mdpi..xxxhdpi) as
WebP, plus mipmap-anydpi-v26 adaptive icon (foreground on a sky-blue
background sampled from the photo).

A second CI bug surfaced in run 12: the content job picked the run's own
assets snapshot as its diff base, so the pack would always come out empty.
Run 13 makes the previous-assets step skip artifacts from the current run.

Builds 1009 and 1010 made the app fail soft and report:

- `AwradApp` installs an uncaught-exception handler that writes the stack trace
  to `files/last-crash.txt` before the process dies.
- On the next launch the splash sends the user straight to `CrashActivity`,
  which shows that trace with copy and share.
- `MenuActivity`, `PageActivity` and the menu adapter wrap their work in
  try/catch and show a readable fallback screen instead of closing.
- `LogActivity` ("سجل الأخطاء والتشخيص", in the admin area and from the crash
  screen) shows app name, package, versionName, versionCode, Android version,
  device model, ABI, page count, applied content version, the last crash and
  the last 300 log lines, with نسخ / مشاركة / تفريغ.
- `Data.log()` keeps that ring buffer and mirrors it to `files/app-log.txt`.

Debug aids stay in the app for now. Fathy asked for them while the app is being
fixed; in the final version they can stay admin-only or be removed - his call.

---

# REBUILD FROM SCRATCH - ordered plan (Fathy, 2026-11-28 03:15+)

Fathy's decision (msg 28306469 and follow-ups): rebuild the app fresh, his
design brief screen by screen. Content stays programmatically extracted
(never retyped). Same package `com.fathyoman.awrad`, same signing key,
installs over. Keep: launcher icon (three-people photo), 2 s splash, admin
mode (password), settings, self-update, diagnostics, manifest audit in CI.

The plan, in build order:

1. [x] Data bug: pages2.json had no menu (empty green area on build 15).
   Data falls back per-key to pages.json; menu added to pages2.json.
2. [x] Home page (msgs 28308983, 28309643, 28311571): full-screen photo
   background = img/ghg.webp (the two-people photo from his screenshot).
   Solid black top bar, never clipped: menu icon + "القائمه" on the LEFT,
   settings + admin icons + "خروج" on the right (matches the original
   home screenshot image-cbe36e33.jpg; bar direction fixed to LTR).
   Two banner-image buttons over the photo at the bottom:
   "أدعية اليوم والليلة المصطفويه" (img/bbvff.webp, right, opens section
   m56) and "احكام فقهية" (img/ccgf.webp, left, opens section m83).
3. [x] Side drawer (28308983, 28312343, 28311571): opens from the menu
   icon AND by left-edge swipe, back-press closes. About 2/3 screen
   width. Photo header at top (img/ggf_4.webp), then the menu banners
   stacked in the exact original order (pages.json menu m1..m180), on
   the dark green pattern (img/efae76f6c3f2b985090afa1f50900af8.webp).
   Banner rows sized by image aspect (adjustViewBounds), no stretching.
4. [x] Reader page (28312630, 28313698): the tapped entry's banner image
   as the header (passed as an intent extra from drawer/section lists).
   Below it a strip: the original "تكبير الخط" banner + current size
   number (tap cycles), and an audio icon that opens/closes the bottom
   player (player hidden by default; icon hidden when the page has no
   audio). Text pages default to black text on the light grey-blue
   #B0BEC5 background when the page has no background image of its own.
   Back via system back / top bar in section lists.
5. [x] Photos pages (28314341, 28314614): dark green pattern background,
   entry banner at top (via the banner extra), photos stacked vertically
   full-width aspect-fit, scrollable. (Existing PageActivity images path
   kept; pattern is the window background.)
6. [x] Section list pages (28315075): SectionActivity - slim black back
   bar (RTL back arrow), pattern background, the section's own banner
   pinned as the header row, children as stacked calligraphy banners
   (same row renderer as drawer), recursion into sub-sections.
7. [x] Settings + admin: keep function, same clean look (dark navy, gold
   accent, vector icons, no emoji) - already on the shared Ui palette.
8. [x] Build: local build green, verify_apk (254 pages, 0 text
   differences), check_manifest OK, PIL mock screenshots of home,
   drawer, section list and reader with real assets (mocks/*.png).
   Bundle push and CI run next; report run URL + versionCode.

Resolved during the build:
- "ادعية اليوم والليلة المصطفويه" = banner img/bbvff.webp -> section
  m56 (page yakoder, 18 children); "احكام فقهية" = img/ccgf.webp ->
  section m83 (page ahkamfkhya, 48 children). Both visually verified.
- The two home buttons are banner images in the original too.
- No page in pages.json carries a banner field; the reader header is
  the menu entry's title image, passed as an intent extra.


## Phase 2 - library, tasbeeh, audio (2026-11-28)
- NEW Tasbeeh.java: counter store (defaults: سبحان الله، الحمد لله، الله أكبر، لا إله إلا الله، أستغفر الله، اللهم صل على محمد), up/down modes, tap/reset/rounds, day stats, sessions log, export, vibrate/sound/style prefs.
- NEW RingView.java: animated circular counter ring, 3 styles (classic arc, 33-bead misbaha, double ring with gold head bead).
- NEW TasbeehActivity.java: counter list + big-tap counting screen, vibrate/tone feedback (Vibrator + ToneGenerator), fullscreen misbaha mode (long-press exits), stats/sessions/export share, create/rename/retarget/delete counters.
- NEW Player.java: shared audio queue for the whole app (built from page audio arrays + admin-attached overlay audio), repeat off/all/one, counted rounds, sleep timer, favorites store, playback speed (API 23+).
- NEW AudioService.java: foreground service + low-priority notification with prev/play-pause/next/stop actions, tap opens the library.
- NEW AudioLibraryActivity.java: كل المقاطع / المفضلة / القوائم tabs, named playlists with multi-select picker, counted-repeat dialog, sleep timer, now-playing bar with seek.
- NEW CollectionsActivity.java: 10 auto-built themed collections (صباح/مساء/نوم/بعد الصلاة/جمعة/صلاة على النبي/استغفار/تهليل وأدعية/رقى) matched over the app's own pages only; personal tags with multi-select page picker; per-page source info + صفحات مشابهة.
- NEW drawable ic_star_off.xml (outline star for favorites toggle).
- BoardActivity: second quick-card row (التسبيح / المجموعات / الصوتيات).
- Manifest: TasbeehActivity, AudioLibraryActivity, CollectionsActivity, AudioService; RECORD_AUDIO + VIBRATE permissions.
- SKIPPED: voice search (needs device speech services, unreliable offline) - search screen text search remains; admin in-app audio recording deferred to a later phase (permission already declared).
- Local: VERSION_CODE=1027 build green, verify_apk OK (254 pages, 0 differ, 151 texts), apk 39.3 MB sha256 99977946a0716f875d73baa6b505927b99e849e4e8e2169bd4fc92b5fff5a1c0. Device-untested as always.


## Phase 3 - notifications, calendar, Quran (2026-11-28)
- NEW Quran module: Quran.java (data layer) + QuranActivity.java (surah/juz index, Uthmani reader with waqf marks as in the source text, ayah search with Arabic normalization, per-ayah tafsir dialog, similar ayat by vocabulary overlap, marks, personal notes, copy/share, reading position, khatma plan with daily wird, hifz ranges with review stamps + self-test word-hiding, related awrad pages).
- NEW assets/quran/: quran.txt.gz + tafsir.txt.gz + meta.json. Pipeline recorded below; nothing typed by hand.
  - Text: Tanzil quran-uthmani.txt (Uthmani, marks+sajdah), https://tanzil.net/pub/download/index.php?quranType=uthmani&outType=txt-2&marks=true&sajdah=true - license CC BY 3.0 (tanzil.net). Verified: 114 surahs, 6236 ayat, all lines "s|a|text". sha256(quran-uthmani.txt)=18c719bb3ba26d32ef457f40dad77cd28c4c5a34156833e26a8e5fcfdd246fb1.
  - Tafsir: التفسير الميسّر (King Fahd Glorious Quran Printing Complex; freely distributed). Machine copy: github.com/00AhmedMokhtar00/QuranTafseer-ar-json tafseer.json. Verified: exactly 6236 entries, 1:1 with the Tanzil (surah,ayah) set, no empties, no dupes. sha256(tafseer-muyassar.json)=64f0d9c681b9bb9a150169604565f0dd11a884ebdda0b4ec19f35ffa954b57c8.
  - Metadata (surah names/counts/place, juz starts): api.quran.com/api/v4/chapters?language=ar + /juzs verse_mapping. All 114 verse counts cross-checked equal to Tanzil counts (0 mismatches).
  - Shipped: sha256(quran.txt.gz)=569d6234712b57b05a12cf5a5bdbf2b95651c685476909f61201c165a07a7678, sha256(tafsir.txt.gz)=5d52b1d750835b036d69211202e5e1d04fa26767d8a7328071f3082bd5ccf26b. Tafsir splits into per-surah cache files on first open (no big in-memory load).
- NEW CalendarActivity.java: Hijri month grid with Gregorian sub-dates, occasions, white days, Monday/Thursday hints, per-day fasting log with types, daily worship log, countdown to coming occasions, Ramadan khatma tie-in.
- NEW Reminders.java: seeds the section-6 set (morning/evening/sleep/post-prayer adhkar, Friday, Monday/Thursday fasting, white days, Ashura, Arafah, six of Shawwal, Hijri month start, Ramadan nights) with weekday/Hijri fire-time filters (seeded disabled, user enables); pause-all switch; notification sound choice (default/silent/vibrate channels); snooze action "تأجيل ١٠ دقائق"; once-a-day open summary (ملخص اليوم) on Board/Menu with Hijri date, occasions, prayer times, wird/tasbeeh/quran progress. ReminderReceiver patched for filters/snooze/channels; NotificationActivity gets the new controls; filter labels show in list rows.
- SKIPPED with reasons: أسباب النزول ومعاني الكلمات (no verified open-licensed machine-readable source found; structure can be added when he supplies files), التلاوة الصوتية دون إنترنت (full-mushaf audio is hundreds of MB, cannot ship in the APK; the audio library already plays any clips he attaches), تكرار الآية الصوتي (depends on recitation audio).
- Local: VERSION_CODE=1029 build green, verify_apk OK (254 pages, 0 differ, 151 texts), quran assets present in APK, apk 37.6 MB sha256 3bfacad274bdbabf78a0ea68a61633343ce6366b97289717b83431e8d19e7798. Device-untested as always.


## Phase 4 - library sciences + spiritual notebook (2026-11-28)

Sections 7 (المكتبة العلمية والروحانية) and 10 (المفكرة الروحانية). vc 1031,
verify_apk: 254 pages, 0 differ. apk sha256
f97868b0c7121f04f1c56ac9d74562da15c0e80023f12c94b0ede95e7859f2e4.

### Library (section 7)
- `Library.java`: data layer. 12 shelves (كتب الطريقة الإخلاصية، التصوف
  والسلوك، الحكم والمواعظ، الشروح والتفسيرات، السيرة، الشمائل، تراجم
  المشايخ، المصطلحات الصوفية، المقامات والأحوال، آداب الطريق، آداب الذكر،
  آداب الصحبة). Book records carry title/author/shelf/source/edition/
  pages; index in SharedPreferences `awrad_library`, files copied into
  filesDir/library/.
- Ships EMPTY by design (boundary: no invented content). Importer takes
  PDF or TXT via SAF, detects type by extension/MIME, counts PDF pages via
  PdfRenderer, paginates TXT at 38 lines/page.
- `LibraryActivity.java`: shelves with counts, global search row, فهرس
  المؤلفات والمراجع grouped by author, per-book sheet with editable
  metadata (title/author/source/edition), delete.
- `BookReaderActivity.java`: internal PDF reader via
  android.graphics.pdf.PdfRenderer (offline, minSdk 21) + paginated TXT
  reader. Page nav, per-page bookmark, per-page note, reading-position
  resume, bookmarks list, in-book full-text search for TXT imports.
- Search: titles + authors + page notes across the library, and inside
  TXT books. Honest limitation: Android renders PDF pages as images, so
  in-PDF text search is not available; the reader says so.
- Board quick row 4: المكتبة / المفكرة / فهرس الكتب.

### Notebook (section 10)
- `Notebook.java`: 8 categories (خواطر، فوائد الأوراد، دروس مستفادة،
  ملاحظات يومية، متابعة السلوك، أهداف روحانية، محاسبة النفس، رؤى وأحلام
  marked private). CRUD, category filter, search, PIN lock storing only a
  SHA-256 hash (with the no-recovery warning stated in the dialog), export
  of the whole notebook as a UTF-8 text file via SAF.
- `NotebookActivity.java`: PIN gate, category chips, note editor with
  category picker, delete, export row, set/change/remove PIN row.

### Skipped / deferred in this phase
- None of the listed items; both sections fully built.


## Phase 5 - backup and protection (2026-11-28)

Section 13 (النسخ الاحتياطي والحماية). vc 1033, verify_apk: 254 pages,
0 differ. apk sha256
645bbd910e25b5c1a160253def8948a621df8902e0fe231d45fdefa6219051a9.
Sections 12 (AI) and 15 (sync) stay
deferred per Fathy's boundaries (offline only, no server features).

- `Backup.java`: full backup = overlay edits + all app prefs namespaces
  (favs/notes/reminders/tasbeeh/theme/quran/library/notebook) with typed
  values; local rotation keeps 7; silent daily auto-backup
  (BoardActivity hook); AES-256-GCM + PBKDF2 (60k) encrypted export/import
  with password; validation before restore; admin ops log (200 entries);
  danger-lock flag.
- `BackupActivity.java`: manual backup, export (encrypted or plain) via
  SAF, export-edits-only, import, restore from latest local copy, restore
  an individual edited page (new `Data.editedPageIds()`), integrity scan,
  log viewer, danger-lock toggle, local backups list.
- File integrity + corruption detection: build.sh now writes
  assets/integrity.json (sha256 of all 259 bundled text/quran/json
  assets); `Backup.checkIntegrity()` compares live bytes on device and
  lists corrupted paths. Original content protection = immutable assets +
  overlay + this check; update integrity = verify_apk gating content
  packs at CI plus the same runtime check after a pack lands.
- Admin hardening: Backup screen under Admin; restore-all asks for the
  admin password when the danger-lock is on; export/import overlay and
  restore-all actions are logged.
- Entry: new row in AdminActivity.


## Banner fix - generic "تكبير الخط" art (2026-11-28)

Fathy's rule (28479174): reader pages must show the page's own title strip
(the menu-title image) plus the small size control, never the generic
"تكبير الخط" banner art (img/vgfd.webp). vc 1034, verify_apk: 254 pages,
0 differ. apk sha256
38837d6a9a69e033f23d026dfe7eb1064e68cdf73410f3397f60659ebab9b11d.

Swept all 254 pages in pages2.json: exactly 10 carried the generic art.
Each now uses its own menu-title image:
jjjjjslat2 -> bhf_7, ssss -> bhf_11, wasl1/wasl2/wasl3 -> bhf_10,
wasl4 -> ihiu, wasl5 -> bhf_1, wasl6 -> bhf_2, wasl7 -> bhf_4,
wasl8 -> bhf_5. Other repeated banners (nnfs_12, zxzx_2, nnj_7, bbbb_9,
vvgh_8, bbbb_3) were inspected and are genuine original title strips, so
they stay. The dark pattern banner (efae76...) already falls back to the
menu title in PageActivity. Original art only; nothing new drawn.


## Banner fix round 2 - hard guard + sweep (2026-11-28)

Fathy kept seeing the "تكبير الخط" banner on wasl1/5/6/7/8 after 1034
(almost certainly 1033 still installed, or a content pack / overlay
carrying the old art: applied packs and overlay edits outrank shipped
assets, and overlay survives app updates). vc 1035, verify_apk: 254
pages, 0 differ. apk sha256
c7988a9f399f28646ac321a67102ec186568c75e21ad4c45ed6d9a54a6b7510f.

- PageActivity: img/vgfd.webp is now blocked at render time (like the
  dark pattern) - from page data, an applied content pack, an overlay
  edit, or the intent extra, the reader always falls back to the page's
  own menu-title strip; if even the extra is the generic art, no banner.
- Data sweep: pages2.json now carries zero references to img/vgfd.webp
  (all 10 from round 1 verified). wasla3/wasla4 had a wrong banner
  (img/nnfs_12.webp, another section's title strip) overriding their own
  menu titles; realigned to img/vvvvvvvv_5.webp / img/vvvvvvvv_1.webp.
  twasl keeps its original art (img/lkhd.webp, no menu title).
