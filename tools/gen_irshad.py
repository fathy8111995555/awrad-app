#!/usr/bin/env python3
# Builds assets/text/irshad/irshad.json for the "إرشاد" page (Fathy 42694639).
# Every quote is cut programmatically from the app's own page files at frozen
# character offsets (verified visually when frozen); nothing religious is typed
# here. Stage/task labels are organizational chrome. Source page titles come
# from assets/titles.json.
import json, os

ROOT = os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'assets')
TEXT = os.path.join(ROOT, 'text')

# file -> list of (start, end) char offsets, frozen 2026-12-01 after visual check
OFFSETS = {
    "wageb/s0.txt":   [(0, 2444), (2444, 2757), (3750, 4645)],
    "wast6/s0.txt":   [(0, 2663)],
    "wast5/s0.txt":   [(115, 2300)],
    "awlea2/s0.txt":  [(0, 1726)],
    "wasla3/s0.txt":  [(56, 2316)],
    "wasla4/s0.txt":  [(113, 2075)],
    "tanm7/s0.txt":   [(55, 972)],
    "a444/s0.txt":    [(1, 122)],
    "anfas/s0.txt":   [(0, 1034)],
}

def load(path):
    with open(os.path.join(TEXT, path), encoding='utf8') as f:
        return f.read()

def quote(pid, idx):
    t = load(pid + '/s0.txt')
    a, z = OFFSETS[pid + '/s0.txt'][idx]
    return t[a:z].strip()

TITLES = json.load(open(os.path.join(ROOT, 'titles.json'), encoding='utf8'))['pages']
def ti(pid):
    return TITLES.get(pid, pid)

def q(pid, idx):
    return {"page": pid, "pageTitle": ti(pid), "text": quote(pid, idx)}

def task(label, kind, days, target=0):
    t = {"label": label, "kind": kind, "days": days}
    if kind == "count":
        t["target"] = target
    return t

def link_page(pid, title=None):
    return {"page": pid, "title": title or ti(pid)}

stages = [
    {
        "title": "المرحلة 1: البداية — ما لا بد منه لطالب الآخرة",
        "quotes": [q("wageb", 0), q("wageb", 1), q("wageb", 2)],
        "tasks": [
            task("قراءة نص المرحلة", "check", 1),
            task("الشهادتان طرفَي النهار والليل", "check", 7),
            task("الصلاة على النبي ٥٠ مرة في اليوم والليلة", "count", 7, 50),
        ],
        "links": [link_page("wageb")],
    },
    {
        "title": "المرحلة 2: آداب المريد مع نفسه",
        "quotes": [q("wast6", 0)],
        "tasks": [
            task("قراءة نص المرحلة", "check", 1),
            task("ورد الاستغفار اليومي", "check", 7),
            task("مجلس أوراد بليل", "check", 7),
        ],
        "links": [link_page("wast6")],
    },
    {
        "title": "المرحلة 3: آداب المريد مع شيخه",
        "quotes": [q("awlea2", 0), q("wasla3", 0), q("wasla4", 0), q("tanm7", 0)],
        "tasks": [
            task("قراءة الأدب الأول", "check", 1),
            task("قراءة الأدب الثاني", "check", 1),
            task("قراءة الأدب الثالث", "check", 1),
            task("قراءة تتمة شروط المشيخة", "check", 1),
            task("تدبر يومي في أدب الشيخ", "check", 3),
        ],
        "links": [link_page("awlea2"), link_page("wasla3"), link_page("wasla4"), link_page("tanm7")],
    },
    {
        "title": "المرحلة 4: آداب المريد مع إخوانه",
        "quotes": [q("wast5", 0)],
        "tasks": [
            task("قراءة نص المرحلة", "check", 1),
            task("الصلوات الخمس في وقتها", "check", 7),
            task("أدب اليوم مع الإخوان: عفو وستر وخدمة", "check", 7),
        ],
        "links": [link_page("wast5")],
    },
    {
        "title": "المرحلة 5: أوراد اليوم",
        "quotes": [q("a444", 0)],
        "tasks": [
            task("الجوهرة النورانية بعد الظهر", "check", 7),
            task("ورد اليوم من صفحة أوراد اليوم", "check", 7),
        ],
        "links": [link_page("a444"), link_page("a555"), link_page("a88", "أوراد اليوم"), link_page("alzakera")],
    },
    {
        "title": "المرحلة 6: جهاد النفس",
        "quotes": [q("anfas", 0)],
        "tasks": [
            task("تسجيل ذكر نفسك الحالية يوميًا في صفحة جهاد النفس", "check", 7),
        ],
        "links": [{"activity": "jihad", "title": "جهاد النفس"}, link_page("anfas")],
    },
]

out = {"stages": stages}
dst = os.path.join(TEXT, 'irshad')
os.makedirs(dst, exist_ok=True)
with open(os.path.join(dst, 'irshad.json'), 'w', encoding='utf8') as f:
    json.dump(out, f, ensure_ascii=False, indent=1)
print("stages:", len(stages))
for s in stages:
    print(" ", s["title"], "| quotes:", len(s["quotes"]), "| tasks:", len(s["tasks"]),
          "| qlen:", sum(len(x["text"]) for x in s["quotes"]))
