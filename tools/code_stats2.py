#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""精确统计 48 小时窗口的代码处理量。

配对规则（同一文件内一对一）：
  - 删除行 X  与  新增注释行 "// X"  配对  =>  记为「注释掉」（原代码变注释）
  - 配对成功的删除行不再重复计入「删除」
  - 其余删除行 => 「删除」（再细分为 有效代码/注释/空行）
  - 新增行 => 「新增」（再细分为 有效代码/注释/空行）
"""
import re
import subprocess
import os
from collections import defaultdict

REPO = "/Users/oyzh/IdeaProjects/oyzh/easyshell"


def run(args):
    return subprocess.run(args, cwd=REPO, capture_output=True, text=True,
                          errors="replace").stdout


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
    if not t:
        return False
    if t.startswith(("//", "/*", "*/", "*", "<!--")):
        return True
    if t.startswith("#"):
        return True
    return False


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
        self.add_blank_l = self.add_blank_b = 0
        self.cmt_l = self.cmt_b = 0          # 被注释掉的原代码
        self.del_code_l = self.del_code_b = 0
        self.del_cmt_l = self.del_cmt_b = 0
        self.del_blank_l = self.del_blank_b = 0
        self.files = 0

    def merge(self, o):
        for a in ("add_code_l", "add_code_b", "add_cmt_l", "add_cmt_b",
                  "add_blank_l", "add_blank_b", "cmt_l", "cmt_b",
                  "del_code_l", "del_code_b", "del_cmt_l", "del_cmt_b",
                  "del_blank_l", "del_blank_b", "files"):
            setattr(self, a, getattr(self, a) + getattr(o, a))

    @property
    def add_total_l(self): return self.add_code_l + self.add_cmt_l + self.add_blank_l
    @property
    def add_total_b(self): return self.add_code_b + self.add_cmt_b + self.add_blank_b
    @property
    def del_total_l(self): return self.del_code_l + self.del_cmt_l + self.del_blank_l
    @property
    def del_total_b(self): return self.del_code_b + self.del_cmt_b + self.del_blank_b
    @property
    def handled_l(self): return self.add_total_l + self.cmt_l + self.del_code_l
    @property
    def live_delta_l(self): return self.add_code_l - self.del_code_l - self.cmt_l
    @property
    def live_delta_b(self): return self.add_code_b - self.del_code_b - self.cmt_b
    @property
    def physical_delta_b(self): return self.add_total_b - self.del_total_b


def parse(diff_text):
    adds, dels = defaultdict(list), defaultdict(list)
    path = None
    inhunk = False
    for raw in diff_text.split("\n"):
        if raw.startswith("diff --git "):
            m = re.match(r"diff --git a/(.*?) b/(.*)", raw)
            path = m.group(2) if m else None
            inhunk = False
            continue
        if raw.startswith("rename to "):
            path = raw[len("rename to "):].strip()
            inhunk = False
            continue
        if raw.startswith("@@"):
            inhunk = True
            continue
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
    for path, alist in adds.items():
        dlist = dels.get(path, [])
        st = S()
        st.files = 1
        # 建立删除行池：norm -> [index]
        pool = defaultdict(list)
        for idx, d in enumerate(dlist):
            n = norm(d)
            if n:
                pool[n].append(idx)
        used = set()
        # 先做注释配对
        cmt_pairs = []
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
                    used.add(i)
                    cmt_pairs.append((a, dlist[i]))
                    break
        matched_del = {id(x[1]) + id(x[0]) for x in []}  # placeholder
        # 标记已配对的删除行下标
        used_idx = set()
        for a, d in cmt_pairs:
            # 重新定位
            pass
        # 用 index 方式重做，确保准确
        pool = defaultdict(list)
        for idx, d in enumerate(dlist):
            n = norm(d)
            if n:
                pool[n].append(idx)
        used_idx = set()
        cmt_pairs = []
        for a in alist:
            if not is_comment(a):
                continue
            n = norm(strip_markers(a))
            if not n:
                continue
            lst = pool.get(n)
            while lst:
                i = lst.pop(0)
                if i not in used_idx:
                    used_idx.add(i)
                    cmt_pairs.append((a, dlist[i], i))
                    break
        for a, d, i in cmt_pairs:
            st.cmt_l += 1
            st.cmt_b += lb(d)
        # 未配对的删除行
        for idx, d in enumerate(dlist):
            if idx in used_idx:
                continue
            if is_blank(d):
                st.del_blank_l += 1
                st.del_blank_b += lb(d)
            elif is_comment(d):
                st.del_cmt_l += 1
                st.del_cmt_b += lb(d)
            else:
                st.del_code_l += 1
                st.del_code_b += lb(d)
        # 新增行
        cmt_add_ids = {id(a) for a, _, _ in cmt_pairs}
        for a in alist:
            if id(a) in cmt_add_ids:
                continue  # 已在注释配对中计入
            if is_blank(a):
                st.add_blank_l += 1
                st.add_blank_b += lb(a)
            elif is_comment(a):
                st.add_cmt_l += 1
                st.add_cmt_b += lb(a)
            else:
                st.add_code_l += 1
                st.add_code_b += lb(a)
        per[path] = st
    return per


def untracked(paths):
    per = {}
    for p in paths:
        full = os.path.join(REPO, p)
        files = []
        if os.path.isdir(full):
            for root, _, fs in os.walk(full):
                for f in fs:
                    files.append(os.path.join(root, f))
        else:
            files = [full]
        for full in files:
            rel = os.path.relpath(full, REPO)
            try:
                content = open(full, "r", encoding="utf-8", errors="replace").read()
            except Exception:
                continue
            st = S()
            st.files = 1
            for line in content.split("\n"):
                if is_blank(line):
                    st.add_blank_l += 1
                    st.add_blank_b += lb(line)
                elif is_comment(line):
                    st.add_cmt_l += 1
                    st.add_cmt_b += lb(line)
                else:
                    st.add_code_l += 1
                    st.add_code_b += lb(line)
            per[rel] = st
    return per


def cat(path):
    if path.endswith(".java"):
        return "Java源码"
    if path.endswith((".fxml", ".xml", ".css", ".properties", ".json", ".yaml", ".yml")):
        return "资源/FXML"
    if path.endswith((".md", ".txt")):
        return "文档"
    return "其他"


def show(label, st):
    f = lambda n: f"{n:,}"
    print(f"── {label}")
    print(f"   新增  有效代码 {f(st.add_code_l):>8} 行 / {f(st.add_code_b):>10} B")
    print(f"         注释行   {f(st.add_cmt_l):>8} 行 / {f(st.add_cmt_b):>10} B")
    print(f"         空行     {f(st.add_blank_l):>8} 行 / {f(st.add_blank_b):>10} B")
    print(f"   注释掉(原代码)   {f(st.cmt_l):>8} 行 / {f(st.cmt_b):>10} B")
    print(f"   删除  有效代码 {f(st.del_code_l):>8} 行 / {f(st.del_code_b):>10} B")
    print(f"         注释行   {f(st.del_cmt_l):>8} 行 / {f(st.del_cmt_b):>10} B")
    print(f"         空行     {f(st.del_blank_l):>8} 行 / {f(st.del_blank_b):>10} B")
    print(f"   有效代码净变化   {f(st.live_delta_l):>8} 行 / {f(st.live_delta_b):>10} B")
    print(f"   物理字节净变化   {f(st.physical_delta_b):>10} B")
    print(f"   文件数 {f(st.files)}")
    print()


def main():
    committed = analyze(*parse(run(["git", "diff", "--no-color", "-U0", "909818440..HEAD"])))
    wt = analyze(*parse(run(["git", "diff", "--no-color", "-U0", "HEAD"])))
    un = untracked([x for x in run(["git", "ls-files", "--others", "--exclude-standard"]).split("\n") if x.strip()])

    def agg(d):
        t = S()
        for v in d.values():
            t.merge(v)
        return t

    tc, tw, tu = agg(committed), agg(wt), agg(un)
    total = S(); total.merge(tc); total.merge(tw); total.merge(tu)

    print("=" * 74)
    print("【最近 48 小时代码处理量统计】2026-12-01 01:46 ~ 2026-12-03 01:46")
    print("=" * 74)
    print()
    show("A. 已提交 19 个提交 (909818440..HEAD)", tc)
    show("B. 工作区未提交改动 (HEAD -> 工作区)", tw)
    show("C. 工作区新增未跟踪文件", tu)
    show("合计 A+B+C", total)

    print("按类别（合计）：")
    cats = {}
    for src in (committed, wt, un):
        for p, v in src.items():
            c = cats.setdefault(cat(p), S())
            c.merge(v)
    for k in sorted(cats, key=lambda x: -cats[x].del_code_l):
        v = cats[k]
        print(f"  {k:10s} 文件{v.files:>5} | 新增代码 {v.add_code_l:>7,} | 注释掉 {v.cmt_l:>7,}"
              f" | 删除代码 {v.del_code_l:>7,} | 有效代码净 {v.live_delta_l:>+8,} 行"
              f" | 体积净 {v.live_delta_b:>+11,} B")
    print()

    allf = {}
    for src in (committed, wt, un):
        for p, v in src.items():
            allf[p] = v
    print("Top 12 有效代码体积下降最多：")
    for p, v in sorted(allf.items(), key=lambda kv: kv[1].live_delta_b)[:12]:
        print(f"  {p[:72]:72s} {v.live_delta_b:>+10,} B  ({v.live_delta_l:>+6,} 行)")
    print()
    print("Top 12 新增有效代码最多：")
    for p, v in sorted(allf.items(), key=lambda kv: -kv[1].add_code_l)[:12]:
        print(f"  {p[:72]:72s} {v.add_code_l:>+10,} 行")


if __name__ == "__main__":
    main()
