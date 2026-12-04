# AGENTS.md

For whoever works on this repo next, human or agent. Facts checked against the files.

## What this is

Android app **الأوراد الإخلاصية** (Awrad Ikhlasiyya), package `com.fathyoman.awrad`. The UI is one WebView:
`app/src/main/assets/tools/index.html` plus siblings (`adhkar_data.js`, `istikhara_data.js`,
`spell_page.js`, `tahajjud_data.js`, `spell_corpus_a/b/c.js`, `jawahir.html`, `mufakkira.html`).
Java is in `app/src/main/java/com/fathyoman/awrad/`.

Branches:

- `pray-scale` — the code that is live now (published as 1.407-test).
- `release-407` — holds `.github/workflows/release-407.yml`; a push here starts a build.
- `channel-push` — holds `.github/workflows/channel-push.yml`; a push here publishes to the channel.
- `release-test` — the older 1.406-test build workflow. Not used for new work.
Never add or change remotes. Push with the deploy key:
`GIT_SSH_COMMAND='ssh -i ~/.ssh/awrad_deploy -o StrictHostKeyChecking=no' git push git@github.com:fathyoman/awrad-app.git BRANCH:BRANCH`

## How a build actually happens

CI does not build the working tree you see. It checks out a `ref`, extracts asset zips from repo
secrets into `app/src/main/assets`, runs `python3 unpack.py` (repo root), then `bash build.sh`.
`unpack.py` does two things in order: it writes every file stored in `src_bundle.json` back to disk,
then it **overwrites** `app/src/main/assets/tools/index.html` from `tools_html_1..3.txt` (xz+base64).

### The two repack traps

Both are silent: the build succeeds and ships the previous page.

1. **The bundle.** Any change under `app/src/main/java`, `app/src/main/res`, or to a file listed in
   `INCLUDE_FILES` in `tools/pack_repo.py` (that includes `tools/index.html`) must be repacked:
   `python3 tools/pack_repo.py` then `gzip -9c src_bundle.json | base64 -w0 > src_bundle.json.gz.b64`.
   Check: `python3 -c "import json;d=json.load(open('src_bundle.json'));k='app/src/main/assets/tools/index.html';print(d[k]==open(k,encoding='utf-8').read())"` must print `True`.
2. **The tools_html parts.** If you changed the page, regenerate the three parts from the tree, or
   step 4 above puts the old page back. Check: joining the parts and decompressing must equal the tree
   file byte for byte and must contain your new string.

`release-407.yml` has a guard step that unzips the built APK's `assets/tools/index.html` and fails if
`AW_PRAY_SCALE` is missing. It covers only that string; add a guard for your own change when it matters.

## Publishing to the update channel

The channel is the public repo `fathyoman/awrad-updates`, release tag `app-latest`, files `awrad.apk`
and `apk.json`. Phones read `apk.json` with no token, download the APK, and check its sha256 before
installing. `channel-push.yml`:

1. Downloads the APK from the app release named in `WANT_*` and stops unless its sha256 equals
   `WANT_SHA`. Never rebuild for a channel push; a rebuild changes the sha.
2. Copies what is currently on `app-latest` into release `apk-prev` — the rollback copy.
3. Uploads `awrad.apk` first, then `apk.json`, with `--clobber`.
4. Verifies both public URLs return 200 and the downloaded sha256 matches.

`apk.json` fields: `versionCode`, `versionName`, `sha256`, `size`, `channel`, `ts`. The previous live version always lands in `apk-prev`; that is the way back.

## Invariants

- Every build embeds the commit it was built from: checkout `ref`, `apk.json.commit` and `VERSION.txt`
  all come from `GITHUB_SHA`. Never hardcode a commit in a workflow.
- One change per update. Do not bundle unrelated fixes.
- Nothing goes to the channel that has not been verified by downloading it back from the public URL.
- `file:///android_asset/tools/index.html` is the bundled fallback; the assets are never removed.

## Verifying a published build by hand

```
curl -sL -o /tmp/live.apk https://github.com/fathyoman/awrad-updates/releases/download/app-latest/awrad.apk
sha256sum /tmp/live.apk     # must equal apk.json.sha256
python3 - <<'PY'
import zipfile, hashlib
b = zipfile.ZipFile('/tmp/live.apk').read('assets/tools/index.html')
print(len(b), hashlib.sha256(b).hexdigest())
print('has my change:', b'THE STRING I ADDED' in b)
PY
```

Compare that page hash with the same file in the branch you built from. If they differ, the build
shipped something else.
