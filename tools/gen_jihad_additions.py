#!/usr/bin/env python3
# Builds app/src/main/assets/text/jihad/additions.json from the researcher file
# (nafs_sab3_ar-*.md). Every body is sliced verbatim out of the md; the script
# writes nothing from itself. Decisions (which blocks to import) follow
# Fathy 42667038: only file paragraphs that agree with his text and are absent
# from it; dream signs under their own heading; researcher meta-notes skipped.
import json, re, sys, io

md = open(sys.argv[1], encoding='utf8').read()
# optional: Fathy's Busiri verses file (42685362) — completes the dangling
# «قال الشيخ البوصيري في بردتهت:» quote in the الكاملة م1 block, verbatim.
busiri = None
if len(sys.argv) > 2:
    bs = []
    for l in open(sys.argv[2], encoding='utf8').read().split('\n'):
        s = l.strip()
        if s.startswith('•'):
            bs.append(s[1:].strip())
    if len(bs) == 6:
        busiri = '\n'.join(bs)
lines = md.split('\n')

SRC1 = 'عبده حسن راشد المشهدي، «النفحات الأحمدية والجواهر الصمدانية» (م1)'
SRC2 = 'الشيخ مخلف العلي الحذيفي القادري، «الكنوز النورانية» (م2)'
SRC3 = 'الرسم العثماني — api.alquran.cloud (م3)'

# soul sections
heads = [i for i, l in enumerate(lines) if l.startswith('## النفس ')]
assert len(heads) == 7, heads

def block(a, b):
    """subsections inside lines[a:b]: dict title -> raw text after the marker"""
    subs = []
    i = a
    while i < b:
        l = lines[i].strip()
        m = re.match(r'^\*\*(.+?):\*\*\s*(.*)$', l)
        if m:
            title, rest = m.group(1), m.group(2)
            j = i + 1
            body = [rest] if rest else []
            while j < b and not lines[j].strip().startswith('**') \
                    and not lines[j].strip().startswith('##'):
                body.append(lines[j])
                j += 1
            subs.append((title, body))
            i = j
        else:
            i += 1
    return subs

def quotes(body):
    """join the '>' quote lines verbatim (marker stripped), blank between paras"""
    out, cur = [], []
    for l in body:
        s = l.rstrip()
        if s.startswith('>'):
            cur.append(s[1:].strip())
        else:
            if cur:
                out.append('\n'.join(cur)); cur = []
    if cur:
        out.append('\n'.join(cur))
    return '\n\n'.join(p for p in out if p)

def inline(body):
    return ' '.join(x.strip() for x in body if x.strip() and not x.strip().startswith('>'))

souls = []
for k in range(7):
    a = heads[k] + 1
    b = heads[k + 1] if k < 6 else len(lines)
    subs = dict()
    for title, body in block(a, b):
        subs[title] = body
    entry = {'adds': [], 'dreams': None}

    # الآية: import only where Fathy's text does not already carry the verse
    # (decision encoded per soul; bodies still verbatim from the file)
    for title, body in subs.items():
        if title.startswith('الآية'):
            verse = inline(body)
            if k in (0, 3):  # الأمارة: يوسف 53 كاملة؛ المطمئنة: الفجر 27-28
                verse = re.sub(r'\s*\[م3\]\s*$', '', verse).strip()
                entry['adds'].append({'title': 'الآية', 'src': SRC3, 'body': verse})
            # اللوامة والملهمة: موجودة في نص فتحي؛ الراضية/المرضية/الكاملة: غير محدد
        elif title.startswith('الصفات والشرح'):
            q = quotes(body)
            if q:
                if busiri and k == 6 and q.rstrip().endswith(':'):
                    q = q + '\n' + busiri
                entry['adds'].append({'title': 'من الصفات والشرح', 'src': SRC1, 'body': q})
        elif title.startswith('علامة الدخول'):
            q = quotes(body)
            if q:
                entry['adds'].append({'title': 'علامة الدخول في هذا المقام', 'src': SRC1, 'body': q})
        elif title.startswith('علامات المنام'):
            q = quotes(body)
            if q:
                entry['dreams'] = {'src': SRC2, 'body': q}
        # علامة الانتقال (غير محدد) وملاحظات الباحث: لا تُنقل
    souls.append(entry)

out = {'souls': souls}
dst = 'app/src/main/assets/text/jihad/additions.json'
with open(dst, 'w', encoding='utf8') as f:
    json.dump(out, f, ensure_ascii=False, indent=1)
for k, s in enumerate(souls):
    print(k, [a['title'] for a in s['adds']], 'dreams:', bool(s['dreams']))
