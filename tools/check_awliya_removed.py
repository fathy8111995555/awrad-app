#!/usr/bin/env python3
"""Fail if anything Fathy ordered deleted from the Awliya data (awliya_removed.json) is present in the unpacked awliya folder.
Usage: python3 tools/check_awliya_removed.py [awliya_dir]   (default app/src/main/assets/awliya)"""
import json, os, re, sys
root = sys.argv[1] if len(sys.argv) > 1 else 'app/src/main/assets/awliya'
rm = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'awliya_removed.json'), encoding='utf-8'))
bad = []
for f in rm['files']:
    if os.path.exists(os.path.join(root, f)):
        bad.append('file ' + f)
idx = open(os.path.join(root, 'idx.js'), encoding='utf-8').read()
for s in rm['sections']:
    if '"id":"%s"' % s in idx:
        bad.append('section ' + s)
ids = set(rm['card_ids'])
found = [i for i in ids if '"%s"' % i in idx]
if found:
    bad.append('%d removed card ids in idx.js' % len(found))
gdir = os.path.join(root, 'g')
for fn in os.listdir(gdir):
    txt = open(os.path.join(gdir, fn), encoding='utf-8').read()
    n = sum(1 for i in ids if '"%s":{' % i in txt)
    if n:
        bad.append('%d removed cards in g/%s' % (n, fn))
imgdir = os.path.join(root, 'img')
if os.path.isdir(imgdir):
    for im in rm['images']:
        if os.path.exists(os.path.join(imgdir, im)):
            bad.append('image ' + im)
if bad:
    print('REMOVED AWLIYA DATA CAME BACK:', '; '.join(bad[:10]))
    sys.exit(1)
print('awliya removed-data check ok (%d ids, %d images absent)' % (len(ids), len(rm['images'])))
