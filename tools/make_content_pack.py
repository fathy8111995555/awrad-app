#!/usr/bin/env python3
"""Build a content-only update pack: the asset files that changed since a baseline,
plus a full app manifest and a pack.json that the app verifies before installing.

Pack layout:
  pack.json      {version, base, root, files:[{path, sha256}]}
  manifest.json  full app manifest (texts, byte-exact sha256) - keeps the app's
                 original-text check complete after a content update
  pages.json     only when it changed
  text/... img/... audio/...   only the changed files

Usage:
  make_content_pack.py --assets app/src/main/assets --baseline /tmp/prev-assets \
      --version 12 --base 11 --out build/content.zip
"""
import argparse
import hashlib
import json
import os
import sys
import zipfile


def sha256(data):
    return hashlib.sha256(data).hexdigest()


def collect(root):
    out = {}
    for dirpath, _, files in os.walk(root):
        for f in files:
            p = os.path.join(dirpath, f)
            rel = os.path.relpath(p, root).replace(os.sep, '/')
            out[rel] = p
    return out


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--assets', default='app/src/main/assets')
    ap.add_argument('--baseline', default='')
    ap.add_argument('--version', type=int, default=0)
    ap.add_argument('--base', type=int, default=0)
    ap.add_argument('--out', default='build/content.zip')
    ap.add_argument('--allow-full', action='store_true',
                    help='build a full pack when there is no baseline')
    args = ap.parse_args()

    cur = collect(args.assets)
    base = collect(args.baseline) if args.baseline and os.path.isdir(args.baseline) else {}

    if not base and not args.allow_full:
        print('no baseline: nothing to diff against, no pack built')
        return 2

    changed = []
    for rel, path in sorted(cur.items()):
        if rel == 'pack.json':
            continue
        if rel not in base:
            changed.append(rel)
            continue
        with open(path, 'rb') as a, open(base[rel], 'rb') as b:
            if a.read() != b.read():
                changed.append(rel)

    real = [c for c in changed if c != '_code.sha']
    if not real and not args.allow_full:
        print('no asset changes since baseline: no pack built')
        return 3
    changed = [c for c in changed if c != '_code.sha']

    # the app's own manifest must travel with every pack so its text check stays whole
    forced = ['manifest.json']
    for f in forced:
        if f in cur and f not in changed:
            changed.append(f)
    changed = sorted(set(changed))

    entries = []
    for rel in changed:
        with open(cur[rel], 'rb') as fh:
            entries.append({'path': rel, 'sha256': sha256(fh.read()), 'bytes': os.path.getsize(cur[rel])})

    root = sha256(('\n'.join(f'{e["path"]}  {e["sha256"]}' for e in entries) + '\n').encode())
    pack = {'version': args.version, 'base': args.base, 'root': root, 'files': entries}

    os.makedirs(os.path.dirname(args.out) or '.', exist_ok=True)
    with zipfile.ZipFile(args.out, 'w', zipfile.ZIP_DEFLATED) as z:
        z.writestr('pack.json', json.dumps(pack, ensure_ascii=False, indent=1))
        for rel in changed:
            z.write(cur[rel], rel)

    size = os.path.getsize(args.out)
    print(f'pack {args.out}: {len(changed)} files, {size/1e6:.2f} MB, version {args.version}, base {args.base}')
    print(f'root {root}')
    if size > 40e6:
        print('warning: pack is nearly the size of the APK')
    return 0


if __name__ == '__main__':
    sys.exit(main())
