#!/usr/bin/env python3
"""Pack the repo's text files into one JSON file, or unpack it back.

The repo is created through the GitHub web editor, which is fine for a handful of files
but not for forty. Everything except the workflow, this script and the docs travels inside
src_bundle.json; CI runs `unpack.py` before building, and a local checkout can do the same.
Binary files travel as base64.

  python3 pack_repo.py            # rebuild src_bundle.json from the working tree
  python3 unpack.py               # write every file from src_bundle.json back out
"""
import base64
import json
import os, glob
import sys

BUNDLE = 'src_bundle.json'
INCLUDE_DIRS = ['app/src/main/java', 'app/src/main/res']
INCLUDE_FILES = [
    'build.sh',
    'app/src/main/assets/titles.json',
    'app/src/main/assets/books_catalog.json',
    'app/src/main/assets/library/warraq.html',
    'app/src/main/assets/tools/index.html',
    'app/src/main/assets/changelog.txt',
    'app/src/main/assets/quran/meta.json',
    'app/src/main/assets/relics/relics.json',
    'app/src/main/assets/text/anfas/s0.txt',
    'app/src/main/AndroidManifest.xml',
    'tools/check_manifest.py',
    'tools/make_content_pack.py',
    'tools/verify_apk.py',
]
BINARIES = [
    'app/src/main/assets/quran/quran.txt.gz',
    'app/src/main/res/raw/prayer_tone.ogg',
]
BINARIES += ['app/src/main/assets/relics/r%02d.webp' % _i for _i in range(1, 96)]
BINARIES += ['app/src/main/assets/library/img/%s.webp' % _n for _n in sorted(os.path.basename(_f)[:-5] for _f in glob.glob('app/src/main/assets/library/img/*.webp'))]
BINARIES += ['app/src/main/res/drawable-nodpi/gem_p%d.jpg' % _i for _i in range(1, 12)]
BINARIES += ['app/src/main/res/drawable-nodpi/scene_%d.webp' % _i for _i in range(6, 11)]
BINARIES += sorted(glob.glob('app/src/main/assets/tools/fonts/*.woff2'))
BINARIES += [
    'app/src/main/assets/quran/tafsir.txt.gz',
    'app/src/main/res/mipmap-mdpi/ic_launcher.webp',
    'app/src/main/res/mipmap-hdpi/ic_launcher.webp',
    'app/src/main/res/mipmap-xhdpi/ic_launcher.webp',
    'app/src/main/res/mipmap-xxhdpi/ic_launcher.webp',
    'app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp',
    'app/src/main/res/mipmap-mdpi/ic_launcher_foreground.webp',
    'app/src/main/res/drawable-nodpi/set_about.jpg',
    'app/src/main/res/drawable-nodpi/set_admin.jpg',
    'app/src/main/res/drawable-nodpi/set_audio.jpg',
    'app/src/main/res/drawable-nodpi/set_display.jpg',
    'app/src/main/res/drawable-nodpi/set_reading.jpg',
    'app/src/main/res/mipmap-hdpi/ic_launcher_foreground.webp',
    'app/src/main/res/mipmap-xhdpi/ic_launcher_foreground.webp',
    'app/src/main/res/mipmap-xxhdpi/ic_launcher_foreground.webp',
    'app/src/main/res/mipmap-xxxhdpi/ic_launcher_foreground.webp',
]
SKIP_EXT = {'.png', '.jpg', '.webp', '.ogg', '.ttf', '.otf', '.dex', '.apk', '.zip'}


def gather():
    files = {}
    for d in INCLUDE_DIRS:
        for dirpath, _, names in os.walk(d):
            for n in sorted(names):
                p = os.path.join(dirpath, n)
                if os.path.splitext(n)[1].lower() in SKIP_EXT:
                    continue
                rel = p.replace(os.sep, '/')
                with open(p, encoding='utf-8') as fh:
                    files[rel] = fh.read()
    for rel in INCLUDE_FILES:
        if not os.path.exists(rel):
            continue
        with open(rel, encoding='utf-8') as fh:
            files[rel] = fh.read()
    for rel in BINARIES:
        if not os.path.exists(rel):
            continue
        with open(rel, 'rb') as fh:
            files[rel] = {'b64': base64.b64encode(fh.read()).decode('ascii')}
    return files


def pack():
    files = gather()
    with open(BUNDLE, 'w', encoding='utf-8') as fh:
        json.dump(files, fh, ensure_ascii=False, indent=0, sort_keys=True)
    size = os.path.getsize(BUNDLE)
    print(f'{BUNDLE}: {len(files)} files, {size / 1024:.1f} KB')
    for rel in sorted(files):
        v = files[rel]
        print('  ', rel, 'binary' if isinstance(v, dict) else len(v))


def unpack():
    with open(BUNDLE, encoding='utf-8') as fh:
        files = json.load(fh)
    for rel, content in sorted(files.items()):
        folder = os.path.dirname(rel)
        if folder:
            os.makedirs(folder, exist_ok=True)
        if isinstance(content, dict) and 'b64' in content:
            with open(rel, 'wb') as fh:
                fh.write(base64.b64decode(content['b64']))
        else:
            with open(rel, 'w', encoding='utf-8', newline='\n') as fh:
                fh.write(content)
    print(f'unpacked {len(files)} files from {BUNDLE}')


if __name__ == '__main__':
    if sys.argv[0].endswith('unpack.py') or '--unpack' in sys.argv:
        unpack()
    else:
        pack()
