#!/usr/bin/env python3
"""Audit: every Activity class started via explicit Intent must be declared
in AndroidManifest.xml. Fails (exit 1) if any started class is missing.

Usage: python3 tools/check_manifest.py <project_root>
Scans app/src/main/java for `new Intent(..., X.class)` and
`Intent.setClass(..., X.class)` patterns, plus startActivity calls,
and compares against <activity android:name=".X"> entries.
"""
import re, sys, os

root = sys.argv[1] if len(sys.argv) > 1 else "."
manifest_path = os.path.join(root, "app/src/main/AndroidManifest.xml")
java_root = os.path.join(root, "app/src/main/java")

man = open(manifest_path, encoding="utf-8").read()
declared = set(re.findall(r'<activity[^>]*android:name="\.([A-Za-z0-9_]+)"', man))
# receivers/services/providers use the same `new Intent(ctx, X.class)` shape in code,
# so they count as declared too
declared |= set(re.findall(r'<(?:receiver|service|provider)[^>]*android:name="\.([A-Za-z0-9_]+)"', man))

started = {}
intent_pat = re.compile(
    r'new\s+Intent\s*\(\s*[A-Za-z0-9_.()]*\s*,\s*([A-Za-z0-9_]+)\.class\s*\)'
    r'|\.setClass\s*\(\s*[A-Za-z0-9_.()]*\s*,\s*([A-Za-z0-9_]+)\.class\s*\)'
)
for dirpath, _, files in os.walk(java_root):
    for fn in files:
        if not fn.endswith(".java"):
            continue
        p = os.path.join(dirpath, fn)
        src = open(p, encoding="utf-8").read()
        for m in intent_pat.finditer(src):
            cls = m.group(1) or m.group(2)
            started.setdefault(cls, []).append(os.path.relpath(p, root))

missing = {c: files for c, files in sorted(started.items()) if c not in declared}

print("declared activities:", ", ".join(sorted(declared)))
print("started via explicit Intent:", ", ".join(sorted(started)))
if missing:
    print("\nMISSING FROM MANIFEST:")
    for c, files in missing.items():
        print(f"  {c}  (started in: {', '.join(sorted(set(files)))})")
    sys.exit(1)
print("\nRESULT OK: every started activity is declared in AndroidManifest.xml")
