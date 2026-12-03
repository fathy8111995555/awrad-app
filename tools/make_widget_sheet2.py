#!/usr/bin/env python3
# High-fidelity code-rendered widget sheet. Religious text is read from the app's own assets only.
import math, json, gzip, random
from PIL import Image, ImageDraw, ImageFont, ImageFilter, ImageChops

A = 'app/src/main/assets/'
AMIRI = A + 'fonts/yyyy.ttf'
NASKH = '/usr/share/fonts/truetype/noto/NotoNaskhArabic-Bold.ttf'
S = 2                      # supersample
CELL = 170

def AF(s): return ImageFont.truetype(AMIRI, int(s * S))
def NF(s): return ImageFont.truetype(NASKH, int(s * S))

# ----------------------------------------------------------------- real content
_adh = open(A + 'tools/adhkar_data.js', encoding='utf-8').read()
ADH = {x['id']: x for x in json.loads(_adh[_adh.index('['):_adh.rindex(']') + 1])}
QU = {}
for l in gzip.open(A + 'quran/quran.txt.gz', 'rt', encoding='utf-8').read().split('\n'):
    p = l.split('|', 2)
    if len(p) == 3:
        QU[(int(p[0]), int(p[1]))] = p[2]
_idx = open(A + 'awliya/idx.js', encoding='utf-8').read()
WALI = json.loads(_idx[_idx.index('{'):_idx.rindex('}') + 1].replace('var AWL=', '')) if False else None
WALI_NAME, WALI_SUB, WALI_IMG = 'سيدنا الإمام علي بن أبي طالب', 'الإمام الأول عند الإمامية', 'ali_najaf_1'
for tok in _idx.split('["ali"'):
    pass

THEMES = {
 'green': dict(name='الثيم الحالي', top=(30, 66, 55), bot=(11, 30, 27), edge=(196, 168, 92), edge2=(112, 94, 52),
               accent=(226, 196, 108), text=(238, 233, 214), dim=(152, 176, 164), bg=(9, 13, 12), glow=(70, 150, 110)),
 'noor': dict(name='نور منتصف الليل', top=(32, 42, 84), bot=(10, 15, 38), edge=(170, 180, 215), edge2=(98, 108, 150),
              accent=(232, 216, 160), text=(234, 237, 250), dim=(150, 160, 198), bg=(6, 8, 18), glow=(90, 110, 220)),
}

# ----------------------------------------------------------------- helpers
def px(v): return int(v * S)

def lerp(a, b, f): return tuple(int(a[i] + (b[i] - a[i]) * f) for i in range(3))

def grad_v(w, h, c0, c1):
    g = Image.new('RGB', (1, h))
    for y in range(h):
        g.putpixel((0, y), lerp(c0, c1, y / max(1, h - 1)))
    return g.resize((w, h))

def radial_glow(size, cx, cy, r, col, alpha):
    w, h = size
    lay = Image.new('RGBA', size, col + (0,))
    m = Image.new('L', size, 0)
    d = ImageDraw.Draw(m)
    steps = 40
    for i in range(steps, 0, -1):
        f = i / steps
        a = int(alpha * (1 - f) ** 1.6)
        rr = r * f
        d.ellipse([cx - rr, cy - rr, cx + rr, cy + rr], fill=a)
    lay.putalpha(m)
    return lay

def star_pts(cx, cy, r, n=8, inner=0.62, rot=0):
    pts = []
    for i in range(n * 2):
        a = math.pi / n * i + rot
        rr = r if i % 2 == 0 else r * inner
        pts.append((cx + rr * math.sin(a), cy - rr * math.cos(a)))
    return pts

def lattice(w, h, col, alpha, step):
    lay = Image.new('RGBA', (w, h), col + (0,))
    m = Image.new('L', (w, h), 0)
    d = ImageDraw.Draw(m)
    for gy in range(-step, h + step, step):
        for gx in range(-step, w + step, step):
            c = (gx + (step / 2 if (gy // step) % 2 else 0), gy)
            d.polygon(star_pts(c[0], c[1], step * 0.46, 8, 0.7), outline=alpha)
            d.ellipse([c[0] - 3, c[1] - 3, c[0] + 3, c[1] + 3], fill=alpha)
    lay.putalpha(m)
    return lay

def shadow(canvas, box, r, blur=14, off=6, a=150):
    sh = Image.new('RGBA', canvas.size, (0, 0, 0, 0))
    ImageDraw.Draw(sh).rounded_rectangle([box[0], box[1] + px(off), box[2], box[3] + px(off)], radius=r, fill=(0, 0, 0, a))
    sh = sh.filter(ImageFilter.GaussianBlur(px(blur)))
    canvas.alpha_composite(sh)

def card(canvas, x, y, w, h, T, dark=None):
    """Premium card: shadow, gradient, lattice, glow, double gold border, top sheen."""
    top, bot = (dark or T)['top'], (dark or T)['bot']
    box = (x, y, x + w, y + h)
    r = px(26)
    shadow(canvas, box, r)
    body = grad_v(w, h, top, bot).convert('RGBA')
    pat = lattice(w, h, lerp(T['edge'], top, 0.35), 34, px(46))
    body.alpha_composite(pat)
    body.alpha_composite(radial_glow((w, h), w * 0.85, -h * 0.05, w * 0.7, T['glow'] if not dark else (90, 100, 190), 70))
    # grain
    n = Image.effect_noise((w, h), 18).convert('L').point(lambda v: abs(v - 128) // 12)
    gr = Image.new('RGBA', (w, h), (255, 255, 255, 0)); gr.putalpha(n)
    body.alpha_composite(gr)
    m = Image.new('L', (w, h), 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, w - 1, h - 1], radius=r, fill=255)
    canvas.paste(body, (x, y), m)
    d = ImageDraw.Draw(canvas)
    d.rounded_rectangle([x, y, x + w - 1, y + h - 1], radius=r, outline=T['edge'], width=px(1.6))
    d.rounded_rectangle([x + px(7), y + px(7), x + w - px(8), y + h - px(8)], radius=r - px(6), outline=T['edge2'], width=px(1))
    # corner ornaments
    for cx, cy in ((x + px(7), y + px(7)), (x + w - px(7), y + px(7)), (x + px(7), y + h - px(7)), (x + w - px(7), y + h - px(7))):
        d.polygon(star_pts(cx, cy, px(7), 8, 0.5), fill=T['accent'])
    # top sheen
    sh = Image.new('RGBA', (w, px(34)), (255, 255, 255, 0))
    g = Image.new('L', (1, px(34)))
    for i in range(px(34)):
        g.putpixel((0, i), int(22 * (1 - i / px(34))))
    sh.putalpha(g.resize((w, px(34))))
    layer = Image.new('RGBA', canvas.size, (0, 0, 0, 0))
    layer.paste(sh, (x, y + px(8)))
    mm = Image.new('L', canvas.size, 0)
    ImageDraw.Draw(mm).rounded_rectangle([x + px(8), y + px(8), x + w - px(8), y + h - px(8)], radius=r - px(8), fill=255)
    layer.putalpha(ImageChops.multiply(layer.getchannel('A'), mm))
    canvas.alpha_composite(layer)
    return ImageDraw.Draw(canvas)

def T_(d, xy, s, font, fill, anchor='ra', shadow_=True):
    if shadow_:
        d.text((xy[0] + px(1), xy[1] + px(1.6)), s, font=font, fill=(0, 0, 0, 140), anchor=anchor, direction='rtl')
    d.text(xy, s, font=font, fill=fill, anchor=anchor, direction='rtl')

def wrap(d, s, font, maxw):
    out = []
    for para in s.split('\n'):
        cur = ''
        for wd in para.split(' '):
            t = (cur + ' ' + wd).strip()
            if d.textlength(t, font=font, direction='rtl') <= maxw:
                cur = t
            else:
                if cur:
                    out.append(cur)
                cur = wd
        if cur:
            out.append(cur)
    return out

def divider(d, x0, x1, y, T):
    mid = (x0 + x1) / 2
    d.line([x0, y, mid - px(12), y], fill=T['edge2'], width=px(1))
    d.line([mid + px(12), y, x1, y], fill=T['edge2'], width=px(1))
    d.polygon(star_pts(mid, y, px(6), 8, 0.55), fill=T['accent'])

def chip(d, x_right, y, s, font, T, filled=False):
    wd = d.textlength(s, font=font, direction='rtl') + px(22)
    h = px(26)
    d.rounded_rectangle([x_right - wd, y, x_right, y + h], radius=h // 2,
                        fill=(T['accent'] if filled else None), outline=T['edge'], width=px(1.3))
    d.text((x_right - wd / 2, y + h / 2 + px(1)), s, font=font, fill=(T['bot'] if filled else T['accent']), anchor='mm', direction='rtl')
    return x_right - wd - px(8)

def bead(canvas, cx, cy, r, T, on):
    d = ImageDraw.Draw(canvas)
    if on:
        base = T['accent']
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=lerp(base, (0, 0, 0), 0.35))
        d.ellipse([cx - r + px(1), cy - r + px(1), cx + r - px(1.6), cy + r - px(1.6)], fill=base)
        d.ellipse([cx - r * 0.55, cy - r * 0.62, cx - r * 0.05, cy - r * 0.15], fill=lerp(base, (255, 255, 255), 0.65))
    else:
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=lerp(T['bot'], (0, 0, 0), 0.3), outline=T['edge2'], width=px(1.2))
        d.ellipse([cx - r * 0.5, cy - r * 0.6, cx - r * 0.1, cy - r * 0.2], fill=lerp(T['bot'], T['edge2'], 0.4))

# ----------------------------------------------------------------- widgets
def w_wird(c, x, y, w, h, T):
    d = card(c, x, y, w, h, T)
    it = ADH['sbh-14']
    R = x + w - px(24)
    # sun icon medallion
    cx, cy = R - px(16), y + px(34)
    c.alpha_composite(radial_glow(c.size, cx, cy, px(40), T['accent'], 110))
    d = ImageDraw.Draw(c)
    d.ellipse([cx - px(13), cy - px(13), cx + px(13), cy + px(13)], fill=T['accent'])
    for i in range(12):
        a = math.pi / 6 * i
        d.line([cx + px(17) * math.cos(a), cy + px(17) * math.sin(a), cx + px(22) * math.cos(a), cy + px(22) * math.sin(a)], fill=T['accent'], width=px(2))
    T_(d, (R - px(46), y + px(16)), 'وِرد هذه الساعة', AF(24), T['accent'])
    T_(d, (R - px(46), y + px(48)), 'أذكار الصباح', NF(13), T['dim'])
    f = AF(24)
    lines = wrap(d, it['text'], f, w - px(60))[:2]
    divider(d, x + px(26), x + w - px(26), y + px(66), T)
    for i, ln in enumerate(lines):
        T_(d, (x + w / 2, y + px(82) + i * px(40)), ln, f, T['text'], 'ma')
    nx = x + px(26)
    chip(d, x + w - px(26), y + h - px(40), 'اضغط للفتح', NF(12), T, True) if False else None
    chip(d, x + px(26) + d.textlength('٣ مرات', font=NF(12), direction='rtl') + px(22), y + h - px(40), '٣ مرات', NF(12), T, True)
    T_(d, (x + w - px(26), y + h - px(34)), 'نقرة للفتح كاملاً', NF(12), T['dim'])

def w_beads(c, x, y, w, h, T):
    d = card(c, x, y, w, h, T)
    cx, cy, R = x + w / 2, y + h / 2 + px(6), min(w, h) * 0.34
    c.alpha_composite(radial_glow(c.size, cx, cy, R * 1.6, T['accent'], 60))
    d = ImageDraw.Draw(c)
    n, done = 33, 21
    for i in range(n):
        a = -math.pi / 2 + 2 * math.pi * (i + 0.5) / n
        bead(c, cx + R * math.cos(a), cy + R * math.sin(a), px(7.2), T, i < done)
    # imam bead + tassel
    bead(c, cx, cy - R - px(14), px(9.5), T, True)
    d = ImageDraw.Draw(c)
    d.line([cx, cy - R - px(4), cx, cy - R + px(2)], fill=T['edge'], width=px(2))
    T_(d, (cx, cy - px(8)), '٢١', AF(46), T['text'], 'mm')
    T_(d, (cx, cy + px(30)), 'من ٣٣', NF(13), T['dim'], 'ma')
    T_(d, (cx, y + h - px(30)), 'سبحان الله', AF(17), T['accent'], 'ma')

def w_between(c, x, y, w, h, T):
    d = card(c, x, y, w, h, T)
    cx, base_y, R = x + w / 2, y + h - px(62), min(w * 0.38, h * 0.62)
    # sun path arc
    arc = Image.new('RGBA', c.size, (0, 0, 0, 0)); ad = ImageDraw.Draw(arc)
    ad.arc([cx - R, base_y - R, cx + R, base_y + R], 180, 360, fill=T['edge2'] + (255,), width=px(2))
    c.alpha_composite(arc)
    d = ImageDraw.Draw(c)
    prog = 0.38
    ang = math.pi * (1 - prog)
    seg = Image.new('RGBA', c.size, (0, 0, 0, 0)); sd = ImageDraw.Draw(seg)
    sd.arc([cx - R, base_y - R, cx + R, base_y + R], 180, 180 + 180 * prog, fill=T['accent'] + (255,), width=px(4))
    c.alpha_composite(seg)
    sx, sy = cx - R * math.cos(math.pi * prog), base_y - R * math.sin(math.pi * prog)
    c.alpha_composite(radial_glow(c.size, sx, sy, px(46), T['accent'], 150))
    d = ImageDraw.Draw(c)
    d.ellipse([sx - px(10), sy - px(10), sx + px(10), sy + px(10)], fill=T['accent'])
    d.line([x + px(26), base_y, x + w - px(26), base_y], fill=T['edge2'], width=px(1.2))
    for ex, nm, tm in ((x + w - px(34), 'العصر', '٣:٢٠'), (x + px(34), 'المغرب', '٥:٠٥')):
        d.ellipse([ex - px(6), base_y - px(6), ex + px(6), base_y + px(6)], fill=T['bot'], outline=T['accent'], width=px(2))
        T_(d, (ex, base_y + px(10)), nm, NF(14), T['text'], 'ma')
        T_(d, (ex, base_y + px(28)), tm, NF(12), T['dim'], 'ma')
    T_(d, (x + w - px(24), y + px(16)), 'بين صلاتين', AF(23), T['accent'])
    T_(d, (cx, base_y - R * 0.45), 'بعد ٢ س ٤٥ د', AF(24), T['text'], 'ma')

def w_wali(c, x, y, w, h, T):
    d = card(c, x, y, w, h, T)
    ph = h - px(40)
    pw = int(ph * 0.82)
    px0, py0 = x + w - px(24) - pw, y + px(20)
    # mihrab-shaped photo frame
    im = Image.open(A + 'awliya/img/%s.webp' % WALI_IMG).convert('RGB')
    iw, ih = im.size
    tgt = pw / ph
    if iw / ih > tgt:
        nw = int(ih * tgt); im = im.crop(((iw - nw) // 2, 0, (iw - nw) // 2 + nw, ih))
    else:
        nh = int(iw / tgt); im = im.crop((0, (ih - nh) // 2, iw, (ih - nh) // 2 + nh))
    im = im.resize((pw, ph))
    im = Image.blend(im, Image.new('RGB', im.size, T['bot']), 0.18)
    m = Image.new('L', (pw, ph), 0)
    md = ImageDraw.Draw(m)
    md.rounded_rectangle([0, int(pw * 0.5), pw, ph], radius=px(10), fill=255)
    md.pieslice([0, 0, pw, pw], 180, 360, fill=255)
    md.rectangle([0, int(pw * 0.5), pw, int(pw * 0.55)], fill=255)
    c.paste(im, (px0, py0), m)
    fr = Image.new('RGBA', c.size, (0, 0, 0, 0)); fd = ImageDraw.Draw(fr)
    fd.arc([px0, py0, px0 + pw, py0 + pw], 180, 360, fill=T['accent'] + (255,), width=px(3))
    fd.line([px0, py0 + pw // 2, px0, py0 + ph - px(9)], fill=T['accent'] + (255,), width=px(3))
    fd.line([px0 + pw, py0 + pw // 2, px0 + pw, py0 + ph - px(9)], fill=T['accent'] + (255,), width=px(3))
    fd.rounded_rectangle([px0, py0 + ph - px(22), px0 + pw, py0 + ph], radius=px(10), outline=T['accent'] + (255,), width=px(3))
    c.alpha_composite(fr)
    d = ImageDraw.Draw(c)
    tx = px0 - px(22)
    T_(d, (tx, y + px(18)), 'ولي اليوم', NF(14), T['accent'])
    f = AF(30)
    for i, ln in enumerate(wrap(d, WALI_NAME, f, px0 - x - px(46))[:2]):
        T_(d, (tx, y + px(42) + i * px(36)), ln, f, T['text'])
    divider(d, x + px(24), tx, y + h - px(58), T)
    T_(d, (tx, y + h - px(46)), WALI_SUB, NF(13), T['dim'])

def w_page(c, x, y, w, h, T):
    d = card(c, x, y, w, h, T)
    tw, th = int(w * 0.34), h - px(34)
    tx0, ty0 = x + w - px(22) - tw, y + px(17)
    shadow(c, (tx0, ty0, tx0 + tw, ty0 + th), px(8), blur=6, off=3, a=140)
    d = ImageDraw.Draw(c)
    paper = (240, 232, 208)
    d.rounded_rectangle([tx0, ty0, tx0 + tw, ty0 + th], radius=px(8), fill=paper)
    d.rounded_rectangle([tx0 + px(4), ty0 + px(4), tx0 + tw - px(4), ty0 + th - px(4)], radius=px(5), outline=(32, 110, 84), width=px(2))
    d.rounded_rectangle([tx0 + px(8), ty0 + px(8), tx0 + tw - px(8), ty0 + th - px(8)], radius=px(3), outline=(196, 160, 80), width=px(1))
    f = AF(10.5)
    ly = ty0 + px(16)
    for ay in range(1, 7):
        t = QU[(18, ay)]
        for ln in wrap(d, t, f, tw - px(26))[:2]:
            d.text((tx0 + tw - px(13), ly), ln, font=f, fill=(34, 30, 22), anchor='ra', direction='rtl')
            ly += px(15)
            if ly > ty0 + th - px(18):
                break
        if ly > ty0 + th - px(18):
            break
    R = tx0 - px(20)
    T_(d, (R, y + px(20)), 'أكمل القراءة', NF(14), T['accent'])
    T_(d, (R, y + px(42)), 'سورة الكهف', AF(30), T['text'])
    T_(d, (R, y + px(88)), 'الصفحة ٢٩٣ من ٦٠٤', NF(13), T['dim'])
    bx0, bx1, by = x + px(24), R, y + h - px(36)
    d.rounded_rectangle([bx0, by, bx1, by + px(8)], radius=px(4), fill=lerp(T['bot'], (0, 0, 0), 0.3), outline=T['edge2'], width=px(1))
    d.rounded_rectangle([bx1 - (bx1 - bx0) * 0.48, by, bx1, by + px(8)], radius=px(4), fill=T['accent'])

def w_ikhlas(c, x, y, w, h, T):
    d = card(c, x, y, w, h, T)
    cx, cy, R = x + w / 2, y + h / 2 + px(4), min(w, h) * 0.31
    c.alpha_composite(radial_glow(c.size, cx, cy, R * 1.7, T['accent'], 70))
    # liquid fill
    lvl = 0.62
    cm = Image.new('L', c.size, 0)
    ImageDraw.Draw(cm).ellipse([cx - R, cy - R, cx + R, cy + R], fill=255)
    fillm = Image.new('L', c.size, 0)
    fd = ImageDraw.Draw(fillm)
    top_y = cy + R - 2 * R * lvl
    pts = [(cx - R, cy + R + 2)] + [(xx, top_y + math.sin((xx - cx) / R * 3.1) * px(4)) for xx in range(int(cx - R), int(cx + R) + 1, 2)] + [(cx + R, cy + R + 2)]
    fd.polygon(pts, fill=255)
    c.paste(grad_v(c.size[0], c.size[1], lerp(T['accent'], (255, 255, 255), 0.25), lerp(T['accent'], (0, 0, 0), 0.25)), (0, 0), ImageChops.multiply(cm, fillm))
    d = ImageDraw.Draw(c)
    d.ellipse([cx - R, cy - R, cx + R, cy + R], outline=T['accent'], width=px(2.5))
    d.ellipse([cx - R - px(6), cy - R - px(6), cx + R + px(6), cy + R + px(6)], outline=T['edge2'], width=px(1))
    d.polygon(star_pts(cx, cy, R * 0.5, 8, 0.55), fill=lerp(T['bot'], (0, 0, 0), 0.2), outline=T['accent'])
    T_(d, (cx, y + px(14)), 'الوظيفة الإخلاصية', AF(17), T['accent'], 'ma')
    T_(d, (cx, y + h - px(32)), 'اليوم ٦٢٪', NF(14), T['text'], 'ma')

def w_hijri(c, x, y, w, h, T):
    d = card(c, x, y, w, h, T)
    cx, cy, r = x + w - px(66), y + px(58), px(40)
    c.alpha_composite(radial_glow(c.size, cx, cy, px(70), T['accent'], 90))
    d = ImageDraw.Draw(c)
    d.polygon(star_pts(cx, cy, r, 8, 0.8), fill=lerp(T['bot'], T['top'], 0.5), outline=T['accent'])
    d.polygon(star_pts(cx, cy, r - px(7), 8, 0.8), outline=T['edge2'])
    T_(d, (cx, cy + px(2)), '١٥', AF(38), T['text'], 'mm')
    R = cx - r - px(18)
    T_(d, (R, y + px(20)), 'شعبان', AF(32), T['accent'])
    T_(d, (R, y + px(64)), '١٤٤٨ هجرية،  الأربعاء', NF(13), T['dim'])
    divider(d, x + px(24), R, y + px(98), T)
    T_(d, (R, y + px(108)), 'ليلة النصف من شعبان', NF(16), T['text'])
    cxr = x + w - px(24)
    f = NF(12)
    for s in ('الأيام البيض', 'الاثنين والخميس'):
        cxr = chip(d, cxr, y + h - px(40), s, f, T)

def w_night(c, x, y, w, h, T):
    N = dict(T, top=(14, 20, 48), bot=(3, 5, 16), edge=(130, 140, 190), edge2=(70, 78, 120), accent=(226, 212, 160), dim=(138, 148, 188), glow=(80, 90, 200))
    d = card(c, x, y, w, h, N, dark=N)
    d = ImageDraw.Draw(c)
    rnd = random.Random(3)
    for _ in range(26):
        sx, sy = x + rnd.randint(px(20), w - px(20)), y + rnd.randint(px(14), int(h * 0.6))
        r = px(rnd.choice([1, 1.3, 1.8]))
        d.ellipse([sx - r, sy - r, sx + r, sy + r], fill=lerp(N['accent'], N['bot'], rnd.random() * 0.6))
    mx, my = x + w - px(62), y + px(58)
    c.alpha_composite(radial_glow(c.size, mx, my, px(70), N['accent'], 120))
    d = ImageDraw.Draw(c)
    d.ellipse([mx - px(24), my - px(24), mx + px(24), my + px(24)], fill=N['accent'])
    d.ellipse([mx - px(10), my - px(30), mx + px(34), my + px(18)], fill=lerp(N['top'], N['bot'], 0.4))
    # skyline silhouette
    sil = N['bot']
    by = y + h - px(8)
    d.rectangle([x + px(8), by - px(22), x + w - px(8), by], fill=sil)
    for dx, rr in ((int(w * 0.18), px(20)), (int(w * 0.34), px(13))):
        d.pieslice([x + dx - rr, by - px(22) - rr, x + dx + rr, by - px(22) + rr], 180, 360, fill=sil)
    for dx in (int(w * 0.07), int(w * 0.46)):
        d.rectangle([x + dx, by - px(54), x + dx + px(7), by - px(20)], fill=sil)
        d.polygon([(x + dx - px(1), by - px(54)), (x + dx + px(8), by - px(54)), (x + dx + px(3.5), by - px(68))], fill=sil)
    R = mx - px(48)
    T_(d, (R, y + px(20)), 'الثلث الأخير', AF(28), N['accent'])
    T_(d, (R, y + px(62)), 'من ٣:٤٠ حتى الفجر ٥:١٢', NF(13), N['dim'])
    T_(d, (R, y + px(84)), 'وقت التهجد والدعاء', NF(14), N['text'])

def w_muh(c, x, y, w, h, T):
    d = card(c, x, y, w, h, T)
    T_(d, (x + w / 2, y + px(14)), 'محاسبة اليوم', AF(18), T['accent'], 'ma')
    names, on = ('الوِرد', 'الصلاة', 'السكون'), (True, True, False)
    gap = (w - px(40)) / 3
    for i, (nm, o) in enumerate(zip(names, on)):
        cx = x + w - px(20) - gap * (i + 0.5)
        cy = y + h * 0.54
        r = px(22)
        if o:
            c.alpha_composite(radial_glow(c.size, cx, cy, px(34), T['accent'], 110))
        d = ImageDraw.Draw(c)
        d.polygon(star_pts(cx, cy, r, 8, 0.82), fill=(T['accent'] if o else lerp(T['bot'], (0, 0, 0), 0.25)), outline=T['edge'])
        if o:
            d.line([cx - px(8), cy, cx - px(2), cy + px(7), cx + px(9), cy - px(7)], fill=T['bot'], width=px(3.5))
        T_(d, (cx, cy + r + px(8)), nm, NF(12), T['text'], 'ma')

def w_salawat(c, x, y, w, h, T):
    d = card(c, x, y, w, h, T)
    T_(d, (x + w / 2, y + px(14)), 'عدّاد الصلوات', AF(18), T['accent'], 'ma')
    T_(d, (x + w / 2, y + h * 0.40), '١٬٢٤٠', AF(44), T['text'], 'mm')
    T_(d, (x + w / 2, y + h * 0.62), 'اللهم صل على محمد', AF(14), T['dim'], 'mm')
    ly = y + h - px(34)
    x0, x1 = x + px(24), x + w - px(24)
    d.rounded_rectangle([x0, ly, x1, ly + px(6)], radius=px(3), fill=lerp(T['bot'], (0, 0, 0), 0.3), outline=T['edge2'], width=px(1))
    ex = x1 - (x1 - x0) * 0.62
    d.rounded_rectangle([ex, ly, x1, ly + px(6)], radius=px(3), fill=T['accent'])
    c.alpha_composite(radial_glow(c.size, ex, ly + px(3), px(24), T['accent'], 170))
    d = ImageDraw.Draw(c)
    d.ellipse([ex - px(5), ly - px(2), ex + px(5), ly + px(8)], fill=lerp(T['accent'], (255, 255, 255), 0.5))

def icon_copy(d, cx, cy, s, col):
    d.rounded_rectangle([cx - s * 0.5, cy - s * 0.3, cx + s * 0.2, cy + s * 0.5], radius=px(3), outline=col, width=px(2))
    d.rounded_rectangle([cx - s * 0.2, cy - s * 0.55, cx + s * 0.5, cy + s * 0.25], radius=px(3), outline=col, width=px(2))

def icon_share(d, cx, cy, s, col):
    pts = [(cx + s * 0.4, cy - s * 0.4), (cx - s * 0.4, cy), (cx + s * 0.4, cy + s * 0.4)]
    d.line([pts[0], pts[1], pts[2]], fill=col, width=px(2))
    for p in pts:
        d.ellipse([p[0] - px(5), p[1] - px(5), p[0] + px(5), p[1] + px(5)], fill=col)

def icon_next(d, cx, cy, s, col):
    d.line([cx + s * 0.4, cy, cx - s * 0.4, cy], fill=col, width=px(2.4))
    d.line([cx - s * 0.4, cy, cx - s * 0.05, cy - s * 0.35], fill=col, width=px(2.4))
    d.line([cx - s * 0.4, cy, cx - s * 0.05, cy + s * 0.35], fill=col, width=px(2.4))

def w_dua(c, x, y, w, h, T):
    d = card(c, x, y, w, h, T)
    it = ADH['msa-13']
    # arch header
    ax = x + w / 2
    d.arc([ax - px(46), y + px(10), ax + px(46), y + px(102)], 180, 360, fill=T['accent'], width=px(2.4))
    c.alpha_composite(radial_glow(c.size, ax, y + px(44), px(60), T['accent'], 90))
    d = ImageDraw.Draw(c)
    d.polygon(star_pts(ax, y + px(52), px(20), 8, 0.55), fill=T['accent'])
    T_(d, (x + w - px(26), y + px(24)), 'رفيق الدعاء', AF(26), T['accent'])
    T_(d, (x + px(26), y + px(30)), 'أذكار المساء', NF(14), T['dim'], 'la')
    divider(d, x + px(26), x + w - px(26), y + px(112), T)
    f = AF(27)
    lines = wrap(d, it['text'], f, w - px(64))
    top = y + px(130)
    for i, ln in enumerate(lines[:5]):
        T_(d, (x + w / 2, top + i * px(46)), ln, f, T['text'], 'ma')
    T_(d, (x + w / 2, y + h - px(112)), 'مرة واحدة،  ' + it['source'], NF(13), T['dim'], 'ma')
    gap = (w - px(48)) / 3
    for i, (nm, ic) in enumerate((('نسخ', icon_copy), ('مشاركة', icon_share), ('التالي', icon_next))):
        bx1 = x + w - px(24) - gap * i
        bx0 = bx1 - gap + px(10)
        d.rounded_rectangle([bx0, y + h - px(70), bx1, y + h - px(24)], radius=px(16), fill=lerp(T['bot'], T['top'], 0.4), outline=T['edge'], width=px(1.4))
        ic(d, (bx0 + bx1) / 2 + px(22), y + h - px(47), px(15), T['accent'])
        d.text(((bx0 + bx1) / 2 - px(14), y + h - px(47)), nm, font=NF(14), fill=T['text'], anchor='mm', direction='rtl')

WIDGETS = [
 (1, 'وِرد هذه الساعة', 4, 2, w_wird, 'وظيفة هذا الوقت من نصوص التطبيق، نقرة وتفتح كاملة'),
 (2, 'مسبحة اليوم', 2, 2, w_beads, 'حلقة ٣٣ حبة تمتلئ ذهباً مع كل نقرة'),
 (3, 'بين صلاتين', 4, 2, w_between, 'قوس الشمس من صلاة إلى صلاة ونقطة الآن'),
 (4, 'ولي اليوم', 4, 2, w_wali, 'اسم وصورة من قائمة الأولياء، يتغير كل يوم'),
 (5, 'أكمل القراءة', 4, 2, w_page, 'صفحة المصحف التي توقفت عندها بنص المصحف'),
 (6, 'الوظيفة الإخلاصية', 2, 2, w_ikhlas, 'دائرة تمتلئ بنسبة إنجاز اليوم'),
 (7, 'الصفحة الهجرية', 4, 2, w_hijri, 'اليوم والشهر والمناسبة وسنن اليوم'),
 (8, 'ثلث الليل الأخير', 4, 2, w_night, 'داكن بعد العشاء، وقت التهجد من المواقيت'),
 (9, 'محاسبة اليوم', 2, 2, w_muh, 'ثلاث نقرات خاصة تبقى على الهاتف'),
 (10, 'عدّاد الصلوات', 2, 2, w_salawat, 'عدّ بنقرة وخط ذهبي يتوهج ويكبر'),
 (11, 'رفيق الدعاء', 4, 4, w_dua, 'ذكر من أذكار التطبيق حسب الوقت وله احتياطي ثابت'),
]

def sheet(key, out):
    T = THEMES[key]
    colw = 4 * CELL + 60
    W = px(2 * colw + 60)
    cols = [px(30 + colw + 0), px(30)]  # right column first (RTL)
    ys = [px(150), px(150)]
    placed = []
    for n, name, cw, ch, fn, idea in WIDGETS:
        c = 0 if ys[0] <= ys[1] else 1
        w, h = px(cw * CELL - 16), px(ch * CELL - 16)
        placed.append((c, ys[c], n, name, cw, ch, fn, idea, w, h))
        ys[c] += h + px(86)
    H = max(ys) + px(60)
    img = Image.new('RGBA', (W, H), T['bg'] + (255,))
    img.alpha_composite(radial_glow((W, H), W / 2, 0, W * 0.6, T['glow'], 40))
    d = ImageDraw.Draw(img)
    T_(d, (W / 2, px(26)), 'ودجتات الإخلاصية', AF(40), T['accent'], 'ma')
    T_(d, (W / 2, px(76)), 'عينة مرسومة كوداً، ثيم %s، والأوقات والأرقام تجريبية والنصوص من التطبيق نفسه' % T['name'], NF(14), T['dim'], 'ma')
    for c, y, n, name, cw, ch, fn, idea, w, h in placed:
        rx = cols[c] + px(colw - 30)
        x = rx - w
        d = ImageDraw.Draw(img)
        T_(d, (rx, y - px(34)), '%d  %s' % (n, name), AF(22), T['text'])
        T_(d, (x, y - px(28)), '%d في %d' % (cw, ch), NF(13), T['dim'], 'la')
        fn(img, x, y, w, h, T)
        d = ImageDraw.Draw(img)
        T_(d, (rx, y + h + px(14)), idea, NF(13), T['dim'])
    img = img.resize((W // S, H // S), Image.LANCZOS).convert('RGB')
    img.save(out)
    print('saved', out, img.size)

if __name__ == '__main__':
    sheet('green', '/downloads/widgets_v2_green.png')
    sheet('noor', '/downloads/widgets_v2_noor.png')
