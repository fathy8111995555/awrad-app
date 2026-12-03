#!/usr/bin/env python3
"""Find a UI node by visible text (or content-desc) in a uiautomator dump and
print its center as 'x y'. Exit 1 when not found. Used by tools/emu_test.sh."""
import re
import sys

def main():
    needle = sys.argv[1]
    xml = open('/tmp/ui.xml', encoding='utf-8', errors='replace').read()
    for m in re.finditer(r'<node[^>]*>', xml):
        tag = m.group(0)
        text = re.search(r'text="([^"]*)"', tag)
        desc = re.search(r'content-desc="([^"]*)"', tag)
        label = (text.group(1) if text else '') + ' ' + (desc.group(1) if desc else '')
        if needle not in label:
            continue
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
        if not b:
            continue
        x1, y1, x2, y2 = (int(v) for v in b.groups())
        print((x1 + x2) // 2, (y1 + y2) // 2)
        return 0
    return 1

if __name__ == '__main__':
    sys.exit(main())
