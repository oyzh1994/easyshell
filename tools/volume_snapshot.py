#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""快照法计算「有效代码体积」净变化：逐文件对比 base 版本与当前工作区版本。

有效代码 = 去掉注释（// /* */ <!-- #）后的实际代码字节。
用于交叉校验 diff 法统计的体积数字，尤其覆盖「整文件注释」这类 diff 上看不出的情况。
"""
import os
import subprocess

REPO = "/Users/oyzh/IdeaProjects/oyzh/easyshell"
BASE = "909818440"   # 48 小时窗口起点之前的最后一个提交


def git_run(args):
    return subprocess.run(args, cwd=REPO, capture_output=True).stdout


def live_bytes(text, lang):
    """返回 (有效代码字节数, 有效代码行数)。

    口径：只要一行含有非注释的非空白字符，则该行全部原始字节计入有效代码；
    整行都在注释里的行按 0 计（注释掉的代码视为已删除）。
    """
    n = len(text)
    i = 0
    in_block = False
    in_line = False
    in_str = None
    esc = False
    live = 0
    code_lines = 0
    line_has_code = False
    line_len = 0
    is_xml = lang in ("xml",)
    is_hash = lang == "hash"

    while i < n:
        c = text[i]
        if c == "\n":
            if line_has_code:
                code_lines += 1
                live += line_len
            line_has_code = False
            line_len = 0
            if in_line:
                in_line = False
            i += 1
            continue

        # 本字符属于当前行，累加原始字节长度
        line_len += len(c.encode("utf-8"))

        if in_line:
            i += 1
            continue
        if in_block:
            if is_xml:
                if text.startswith("-->", i):
                    in_block = False
                    i += 3
                    line_len += 2  # 补上已计入的 "--"
                    continue
            else:
                if text.startswith("*/", i):
                    in_block = False
                    i += 2
                    line_len += 1
                    continue
            i += 1
            continue
        if in_str:
            if esc:
                esc = False
            elif c == "\\":
                esc = True
            elif c == in_str:
                in_str = None
            if not c.isspace():
                line_has_code = True
            i += 1
            continue
        if is_xml:
            if text.startswith("<!--", i):
                in_block = True
                i += 4
                line_len += 0
                continue
            if not c.isspace():
                line_has_code = True
            i += 1
            continue
        if is_hash:
            if c == "#":
                in_line = True
                i += 1
                continue
            if not c.isspace():
                line_has_code = True
            i += 1
            continue
        # Java / C-like
        if text.startswith("//", i):
            in_line = True
            i += 2
            line_len += 1
            continue
        if text.startswith("/*", i):
            in_block = True
            i += 2
            line_len += 1
            continue
        if c == '"' or c == "'":
            in_str = c
            line_has_code = True
            i += 1
            continue
        if not c.isspace():
            line_has_code = True
        i += 1

    if line_has_code:
        code_lines += 1
        live += line_len
    return live, code_lines


def lang_of(path):
    if path.endswith(".java"):
        return "java"
    if path.endswith((".fxml", ".xml")):
        return "xml"
    if path.endswith((".properties", ".yaml", ".yml", ".sh", ".conf", ".txt")):
        return "hash"
    return "java"


def read_base(path):
    p = subprocess.run(["git", "show", f"{BASE}:{path}"], cwd=REPO,
                       capture_output=True)
    if p.returncode != 0:
        return None
    return p.stdout.decode("utf-8", errors="replace")


def read_work(path):
    full = os.path.join(REPO, path)
    if not os.path.isfile(full):
        return None
    with open(full, "rb") as f:
        return f.read().decode("utf-8", errors="replace")


def main():
    # 变更文件集合
    tracked = set(git_run(["git", "diff", "--name-only", BASE]).decode().split("\n"))
    untracked = set(git_run(["git", "ls-files", "--others", "--exclude-standard"]).decode().split("\n"))
    tracked = {t for t in tracked if t.strip()}
    untracked = {u for u in untracked if u.strip()}

    all_files = sorted(tracked | untracked)

    rows = []
    tot_old = tot_new = 0
    tot_old_c = tot_new_c = 0
    for path in all_files:
        old = read_base(path) if path in tracked else None
        new = read_work(path)
        lang = lang_of(path)
        if old is not None:
            ob, oc = live_bytes(old, lang)
        else:
            ob, oc = 0, 0
        if new is not None:
            nb, nc = live_bytes(new, lang)
        else:
            nb, nc = 0, 0
        tot_old += ob
        tot_new += nb
        tot_old_c += oc
        tot_new_c += nc
        rows.append((path, ob, nb, oc, nc, nb - ob, nc - oc))

    print("=" * 78)
    print("快照法：48 小时窗口内「有效代码体积」净变化（base=909818440 → 当前工作区）")
    print("=" * 78)
    print(f"变更文件总数        : {len(rows):,}")
    print(f"有效代码字节(改前)  : {tot_old:,} B  ({tot_old/1024/1024:.2f} MB)")
    print(f"有效代码字节(改后)  : {tot_new:,} B  ({tot_new/1024/1024:.2f} MB)")
    print(f"有效代码体积净变化  : {tot_new-tot_old:,} B  ({(tot_new-tot_old)/1024/1024:.2f} MB)")
    print(f"有效代码行数(改前)  : {tot_old_c:,}")
    print(f"有效代码行数(改后)  : {tot_new_c:,}")
    print(f"有效代码行数净变化  : {tot_new_c-tot_old_c:,}")
    print()

    # 物理体积
    def phys(path):
        return len(open(os.path.join(REPO, path), "rb").read()) if os.path.isfile(os.path.join(REPO, path)) else 0

    p_old = p_new = 0
    for path in all_files:
        old = read_base(path)
        new = read_work(path)
        p_old += len(old.encode("utf-8")) if old is not None else 0
        p_new += len(new.encode("utf-8")) if new is not None else 0
    print(f"物理文件字节(改前)  : {p_old:,} B")
    print(f"物理文件字节(改后)  : {p_new:,} B")
    print(f"物理体积净变化      : {p_new-p_old:,} B ({(p_new-p_old)/1024/1024:.2f} MB)")
    print()

    # 按类别
    cats = {}
    for path, ob, nb, oc, nc, db, dc in rows:
        p = path
        if p.endswith(".java"):
            c = "Java源码"
        elif p.endswith((".fxml", ".xml", ".css", ".properties", ".json", ".yaml", ".yml")):
            c = "资源/FXML"
        elif p.endswith((".md", ".txt")):
            c = "文档"
        else:
            c = "其他"
        v = cats.setdefault(c, [0, 0, 0, 0, 0])
        v[0] += 1
        v[1] += ob
        v[2] += nb
        v[3] += oc
        v[4] += nc
    print("按类别（有效代码）：")
    for c, v in sorted(cats.items(), key=lambda kv: -(kv[1][2] - kv[1][1])):
        print(f"  {c:10s} 文件{v[0]:>5} | 改前 {v[1]:>10,} B | 改后 {v[2]:>10,} B"
              f" | 净 {v[2]-v[1]:>+11,} B | 行净 {v[4]-v[3]:>+8,}")
    print()

    print("Top 15 有效代码体积下降最多的文件：")
    for path, ob, nb, oc, nc, db, dc in sorted(rows, key=lambda r: r[5])[:15]:
        print(f"  {path[:74]:74s} {db:>+10,} B  (行 {dc:>+6,})")


if __name__ == "__main__":
    main()
