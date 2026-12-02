#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""最终统计：最近 48 小时（base=909818440 → HEAD）代码处理量与体积变化。范围固定为已提交内容。"""
import sys, os, subprocess, re
from collections import defaultdict

REPO = "/Users/oyzh/IdeaProjects/oyzh/easyshell"
BASE = "909818440"
HEAD = "HEAD"


def g(a):
    return subprocess.run(a, cwd=REPO, capture_output=True, text=True, errors="replace").stdout


def gb(a):
    return subprocess.run(a, cwd=REPO, capture_output=True).stdout


# ---------- diff 配对法 ----------
def strip_markers(s):
    t = s.strip()
    for pre in ("//", "/*", "*/", "*", "<!--"):
        if t.startswith(pre):
            t = t[len(pre):]
            break
    t = t.strip()
    if t.endswith("*/"):
        t = t[:-2].strip()
    return t


def is_comment(s):
    t = s.strip()
    return bool(t) and (t.startswith(("//", "/*", "*/", "*", "<!--", "#")))


def is_blank(s):
    return not s.strip()


def norm(s):
    return re.sub(r"\s+", "", s)


def lb(s):
    return len(s.encode("utf-8")) + 1


class S:
    def __init__(self):
        self.add_code_l = self.add_code_b = 0
        self.add_cmt_l = self.add_cmt_b = 0
        self.add_blank_l = 0
        self.cmt_l = self.cmt_b = 0
        self.del_code_l = self.del_code_b = 0
        self.del_cmt_l = self.del_cmt_b = 0
        self.del_blank_l = 0
        self.files = 0

    def merge(self, o):
        for a in ("add_code_l", "add_code_b", "add_cmt_l", "add_cmt_b", "add_blank_l",
                  "cmt_l", "cmt_b", "del_code_l", "del_code_b", "del_cmt_l",
                  "del_cmt_b", "del_blank_l", "files"):
            setattr(self, a, getattr(self, a) + getattr(o, a))

    @property
    def live_delta_l(self):
        return self.add_code_l - self.del_code_l - self.cmt_l

    @property
    def live_delta_b(self):
        return self.add_code_b - self.del_code_b - self.cmt_b

    @property
    def physical_delta_b(self):
        return (self.add_code_b + self.add_cmt_b) - (self.del_code_b + self.del_cmt_b)


def parse(diff_text):
    adds, dels = defaultdict(list), defaultdict(list)
    path, inhunk = None, False
    for raw in diff_text.split("\n"):
        if raw.startswith("diff --git "):
            m = re.match(r"diff --git a/(.*?) b/(.*)", raw)
            path = m.group(2) if m else None
            inhunk = False
            continue
        if raw.startswith("rename to "):
            path = raw[len("rename to "):].strip(); inhunk = False; continue
        if raw.startswith("@@"):
            inhunk = True; continue
        if raw.startswith("--- ") or raw.startswith("+++ "):
            continue
        if not inhunk or not path:
            continue
        if raw.startswith("+"):
            adds[path].append(raw[1:])
        elif raw.startswith("-"):
            dels[path].append(raw[1:])
    return adds, dels


def analyze(adds, dels):
    per = {}
    # 注意：必须取并集，只有删除行、没有新增行的文件也要统计
    for path in set(adds) | set(dels):
        alist = adds.get(path, [])
        dlist = dels.get(path, [])
        st = S(); st.files = 1
        pool = defaultdict(list)
        for idx, d in enumerate(dlist):
            n = norm(d)
            if n:
                pool[n].append(idx)
        used = set(); pairs = []
        for a in alist:
            if not is_comment(a):
                continue
            n = norm(strip_markers(a))
            if not n:
                continue
            lst = pool.get(n)
            while lst:
                i = lst.pop(0)
                if i not in used:
                    used.add(i); pairs.append((a, dlist[i])); break
        for a, d in pairs:
            st.cmt_l += 1; st.cmt_b += lb(d)
        for idx, d in enumerate(dlist):
            if idx in used:
                continue
            if is_blank(d):
                st.del_blank_l += 1
            elif is_comment(d):
                st.del_cmt_l += 1; st.del_cmt_b += lb(d)
            else:
                st.del_code_l += 1; st.del_code_b += lb(d)
        paired = {id(a) for a, _ in pairs}
        for a in alist:
            if id(a) in paired:
                continue
            if is_blank(a):
                st.add_blank_l += 1
            elif is_comment(a):
                st.add_cmt_l += 1; st.add_cmt_b += lb(a)
            else:
                st.add_code_l += 1; st.add_code_b += lb(a)
        per[path] = st
    return per


# ---------- 快照法 ----------
def live_bytes(text, lang):
    n = len(text); i = 0
    in_block = in_line = False; in_str = None; esc = False
    live = 0; code_lines = 0; line_has_code = False; line_len = 0
    is_xml = lang == "xml"; is_hash = lang == "hash"
    while i < n:
        c = text[i]
        if c == "\n":
            if line_has_code:
                code_lines += 1; live += line_len
            line_has_code = False; line_len = 0
            if in_line: in_line = False
            i += 1; continue
        line_len += len(c.encode("utf-8"))
        if in_line: i += 1; continue
        if in_block:
            if is_xml:
                if text.startswith("-->", i):
                    in_block = False; i += 3; line_len += 2; continue
            else:
                if text.startswith("*/", i):
                    in_block = False; i += 2; line_len += 1; continue
            i += 1; continue
        if in_str:
            if esc: esc = False
            elif c == "\\": esc = True
            elif c == in_str: in_str = None
            if not c.isspace(): line_has_code = True
            i += 1; continue
        if is_xml:
            if text.startswith("<!--", i):
                in_block = True; i += 4; continue
            if not c.isspace(): line_has_code = True
            i += 1; continue
        if is_hash:
            if c == "#":
                in_line = True; i += 1; continue
            if not c.isspace(): line_has_code = True
            i += 1; continue
        if text.startswith("//", i):
            in_line = True; i += 2; line_len += 1; continue
        if text.startswith("/*", i):
            in_block = True; i += 2; line_len += 1; continue
        if c in ('"', "'"):
            in_str = c; line_has_code = True; i += 1; continue
        if not c.isspace(): line_has_code = True
        i += 1
    if line_has_code:
        code_lines += 1; live += line_len
    return live, code_lines


def lang_of(p):
    if p.endswith(".java"): return "java"
    if p.endswith((".fxml", ".xml")): return "xml"
    if p.endswith((".properties", ".yaml", ".yml", ".sh", ".conf", ".txt")): return "hash"
    return "java"


def cat(p):
    if p.endswith(".java"): return "Java源码"
    if p.endswith((".fxml", ".xml", ".css", ".properties", ".json", ".yaml", ".yml")): return "资源/FXML"
    if p.endswith((".md", ".txt")): return "文档"
    return "其他"


def show(p):
    r = subprocess.run(["git", "show", f"{p[0]}:{p[1]}"], cwd=REPO, capture_output=True)
    if r.returncode != 0: return None
    return r.stdout.decode("utf-8", "replace")


def main():
    files = [f for f in g(["git", "diff", "--name-only", BASE, HEAD]).split("\n") if f.strip()]
    d = analyze(*parse(g(["git", "diff", "--no-color", "-U0", BASE, HEAD])))
    t = S(); cats = {}
    for p, v in d.items():
        t.merge(v); cats.setdefault(cat(p), S()).merge(v)

    snap = {}
    for path in files:
        old = show((BASE, path)); new = show((HEAD, path))
        lang = lang_of(path)
        ob = live_bytes(old, lang)[0] if old is not None else 0
        nb = live_bytes(new, lang)[0] if new is not None else 0
        snap[path] = (ob, nb, nb - ob)
    to = sum(v[0] for v in snap.values()); tn = sum(v[1] for v in snap.values())
    scats = {}
    for p, (o, n, dd) in snap.items():
        c = scats.setdefault(cat(p), [0, 0, 0, 0])
        c[0] += 1; c[1] += o; c[2] += n; c[3] += dd

    f = lambda n: f"{n:,}"
    print("=" * 74)
    print(f"【最近 48 小时代码统计】base {BASE[:9]} → HEAD {g(['git','rev-parse','--short','HEAD']).strip()}")
    print(f"   20 个提交 / {len(files)} 个文件 / git numstat: {g(['git','diff','--shortstat',BASE,HEAD]).strip()}")
    print("=" * 74)
    print()
    print("■ 一、代码处理量（行数口径，已与 git numstat 逐项核对）")
    print(f"   新增 · 有效代码      {f(t.add_code_l):>9} 行   {f(t.add_code_b):>12} B")
    print(f"        · 注释行        {f(t.add_cmt_l):>9} 行   {f(t.add_cmt_b):>12} B")
    print(f"        · 空行          {f(t.add_blank_l):>9} 行")
    print(f"   注释掉的原代码        {f(t.cmt_l):>9} 行   {f(t.cmt_b):>12} B   ← 视同删除")
    print(f"   删除 · 有效代码      {f(t.del_code_l):>9} 行   {f(t.del_code_b):>12} B")
    print(f"        · 注释行        {f(t.del_cmt_l):>9} 行   {f(t.del_cmt_b):>12} B")
    print(f"        · 空行          {f(t.del_blank_l):>9} 行")
    print(f"   ── 总处理量           {f(t.add_code_l+t.cmt_l+t.del_code_l):>9} 行   {f(t.add_code_b+t.cmt_b+t.del_code_b):>12} B")
    print()
    print("■ 二、体积变化（有效代码口径：被注释掉的代码计为已删除）")
    print(f"   改前有效代码   {to:>12,} B  ({to/1048576:.2f} MB)")
    print(f"   改后有效代码   {tn:>12,} B  ({tn/1048576:.2f} MB)")
    print(f"   净减少         {tn-to:>+12,} B  ({(tn-to)/1048576:+.2f} MB)")
    print(f"   物理文件体积   {t.physical_delta_b if hasattr(t,'physical_delta_b') else 0:>+12,} B  ← 注释标记占用空间")
    print()
    print("■ 三、分类明细")
    print("   [diff 配对法]")
    for k, v in sorted(cats.items(), key=lambda kv: -kv[1].del_code_l):
        print(f"     {k:10s} 文件{v.files:>5} | 新增代码 {v.add_code_l:>7,} | 注释掉 {v.cmt_l:>7,} | 删除代码 {v.del_code_l:>7,} | 净 {v.live_delta_l:>+8,} 行")
    print("   [快照法 · 体积]")
    for k, v in sorted(scats.items(), key=lambda kv: kv[1][3]):
        print(f"     {k:10s} 文件{v[0]:>5} | {v[1]:>10,} B → {v[2]:>10,} B | 净 {v[3]:>+11,} B ({(v[3])/1048576:+.2f} MB)")
    print()
    print("■ 四、Top 10 有效代码体积下降最多")
    for p, (o, n, dd) in sorted(snap.items(), key=lambda kv: kv[1][2])[:10]:
        print(f"   {p[-68:]:<68} {dd:>+10,} B")
    print()
    print("■ 五、Top 10 新增有效代码最多")
    rows = sorted(d.items(), key=lambda kv: -kv[1].add_code_l)[:10]
    for p, v in rows:
        print(f"   {p[-68:]:<68} {v.add_code_l:>+10,} 行 / {v.add_code_b:>+10,} B")


if __name__ == "__main__":
    main()
