#!/usr/bin/env python3
# Generates the picker preview PNG for each of the 11 gem widgets, reusing the
# approved sheet-v2 drawing code so the preview matches the real widget design.
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image
import make_widget_sheet2 as M

OUT = 'app/src/main/res/drawable-nodpi'
T = M.THEMES['green']

def render(fn, cw, ch, out):
    w, h = M.px(cw * M.CELL - 16), M.px(ch * M.CELL - 16)
    img = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    fn(img, 0, 0, w, h, T)
    img = img.resize((w // M.S, h // M.S), Image.LANCZOS).convert('RGB')
    img.save(out, quality=86, optimize=True)
    print('saved', out, img.size, os.path.getsize(out) // 1024, 'KB')

if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    for n, name, cw, ch, fn, idea in M.WIDGETS:
        render(fn, cw, ch, '%s/gem_p%d.jpg' % (OUT, n))
