#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""统计指定 diff 范围内的代码处理量：新增 / 注释掉 / 删除，以及字节体积变化。"""
import re
import subprocess
import sys
import os

REPO = "/Users/oyzh/IdeaProjects/oyzh/easyshell"


def run(args):
    return subprocess.run(args, cwd=REPO, capture_output=True, text=True,
                          errors="replace").stdout


COMMENT_PREFIXES = ("//", "/*", "*/", "*", "#", "<!--", "--")


def is_comment_line(s):
    t = s.strip()
    if not t:
        return False
    if t.startswith(("//", "/*", "*/", "*", "<!--")):
        return True
    if t.startswith("#"):
        return True
    if t.startswith("--") and not t.startswith("--->"):
        return True
    return False


def strip_comment_markers(s):
    """把注释行还原成可能的代码内容。"""
    t = s.strip()
    for pre in ("//", "/*", "*/", "*", "<!--"):
        if t.startswith(pre):
            t = t[len(pre):]
            break
    if t.startswith("#"):
        t = t[1:]
    t = t.strip()
    if t.endswith("*/"):
        t = t[:-2].strip()
    return t


def norm(s):
    """归一化：去掉所有空白，用于匹配被注释掉的代码。"""
    return re.sub(r"\s+", "", s)


def line_bytes(s):
    return len(s.encode("utf-8")) + 1  # +1 for newline


def classify(path):
    p = path.replace("\\", "/")
    if p.endswith(".java"):
        return "Java源码"
    if p.endswith((".fxml", ".css", ".properties", ".xml", ".json", ".yaml", ".yml")):
        return "资源/FXML"
    if p.endswith((".md", ".txt")):
        return "文档"
    if p.endswith((".png", ".jpg", ".gif", ".ico", ".jar", ".zip", ".ttf", ".svg")):
        return "二进制/资源"
    return "其他"


class Stat:
    def __init__(self):
        self.add_lines = 0            # 新增行（全部）
        self.add_bytes = 0
        self.add_code_lines = 0       # 新增有效代码行
        self.add_code_bytes = 0
        self.add_comment_lines = 0    # 新增注释行（纯注释块/说明）
        self.del_lines = 0            # 删除行
        self.del_bytes = 0
        self.commented_lines = 0      # 被注释掉的代码行（原代码变注释）
        self.commented_bytes = 0      # 被注释掉的代码字节（原代码体积，不含注释符号）
        self.files = 0

    def merge(self, o):
        self.add_lines += o.add_lines
        self.add_bytes += o.add_bytes
        self.add_code_lines += o.add_code_lines
        self.add_code_bytes += o.add_code_bytes
        self.add_comment_lines += o.add_comment_lines
        self.del_lines += o.del_lines
        self.del_bytes += o.del_bytes
        self.commented_lines += o.commented_lines
        self.commented_bytes += o.commented_bytes
        self.files += o.files

    @property
    def live_delta_lines(self):
        """有效代码净变化（被注释掉的算删除）。"""
        return self.add_code_lines - self.del_lines - self.commented_lines

    @property
    def live_delta_bytes(self):
        return self.add_code_bytes - self.del_bytes - self.commented_bytes

    @property
    def physical_delta_bytes(self):
        """文件物理字节净变化（含注释符号开销）。"""
        return self.add_bytes - self.del_bytes


def parse_diff(diff_text):
    """解析 unified diff，返回 {path: Stat} 及每个文件的 added/deleted 行集合。"""
    per_file = {}
    added_lines = {}   # path -> [lines]
    deleted_lines = {} # path -> [lines]
    cur = None
    path = None
    in_hunk = False

    for raw in diff_text.split("\n"):
        if raw.startswith("diff --git "):
            in_hunk = False
            path = None
            m = re.match(r"diff --git a/(.*?) b/(.*)", raw)
            if m:
                path = m.group(2)
                added_lines.setdefault(path, [])
                deleted_lines.setdefault(path, [])
            continue
        if raw.startswith("rename to "):
            path = raw[len("rename to "):].strip()
            added_lines.setdefault(path, [])
            deleted_lines.setdefault(path, [])
            continue
        if raw.startswith("--- ") or raw.startswith("+++ "):
            continue
        if raw.startswith("@@"):
            in_hunk = True
            continue
        if not in_hunk:
            continue
        if raw.startswith("+"):
            if path:
                added_lines[path].append(raw[1:])
        elif raw.startswith("-"):
            if path:
                deleted_lines[path].append(raw[1:])
        elif raw.startswith("diff --git"):
            continue

    # 逐文件配对：新增注释行若能还原成被删除的行 => 注释掉的代码
    for p, adds in added_lines.items():
        dels = deleted_lines.get(p, [])
        st = Stat()
        st.files = 1
        # 删除行集合（归一化）
        del_norm = {}
        for d in dels:
            st.del_lines += 1
            st.del_bytes += line_bytes(d)
            n = norm(d)
            if n:
                del_norm.setdefault(n, d)

        for a in adds:
            st.add_lines += 1
            st.add_bytes += line_bytes(a)
            if is_comment_line(a):
                st.add_comment_lines += 1
                stripped = strip_comment_markers(a)
                n = norm(stripped)
                if n and n in del_norm:
                    # 原代码被注释掉：用原始代码行体积计量
                    st.commented_lines += 1
                    st.commented_bytes += line_bytes(del_norm[n])
                else:
                    st.add_code_bytes += 0
                    # 纯注释不计入有效代码体积
            else:
                st.add_code_lines += 1
                st.add_code_bytes += line_bytes(a)
        per_file[p] = st
    return per_file


def parse_untracked(paths):
    """未跟踪文件：全部算新增。"""
    per_file = {}
    for p in paths:
        full = os.path.join(REPO, p)
        if os.path.isdir(full):
            files = []
            for root, _, fs in os.walk(full):
                for f in fs:
                    files.append(os.path.join(root, f))
        else:
            files = [full]
        for full in files:
            rel = os.path.relpath(full, REPO)
            try:
                with open(full, "r", encoding="utf-8", errors="replace") as f:
                    content = f.read()
            except Exception:
                continue
            st = Stat()
            st.files = 1
            for line in content.split("\n"):
                if line == "" and content.endswith("\n") and line is content.split("\n")[-1]:
                    continue
                st.add_lines += 1
                st.add_bytes += line_bytes(line)
                if is_comment_line(line):
                    st.add_comment_lines += 1
                else:
                    st.add_code_lines += 1
                    st.add_code_bytes += line_bytes(line)
            per_file[rel] = st
    return per_file


def fmt(n):
    return f"{n:,}"


def report(label, per_file):
    total = Stat()
    cats = {}
    for p, st in per_file.items():
        total.merge(st)
        c = classify(p)
        cats.setdefault(c, Stat()).merge(st)
    return total, cats


def print_stat(label, st):
    print(f"── {label}")
    print(f"   新增(总行/字节)      : {fmt(st.add_lines)} 行 / {fmt(st.add_bytes)} B")
    print(f"     其中有效代码       : {fmt(st.add_code_lines)} 行 / {fmt(st.add_code_bytes)} B")
    print(f"     其中注释行         : {fmt(st.add_comment_lines)} 行")
    print(f"   被注释掉的代码       : {fmt(st.commented_lines)} 行 / {fmt(st.commented_bytes)} B")
    print(f"   删除                 : {fmt(st.del_lines)} 行 / {fmt(st.del_bytes)} B")
    print(f"   有效代码净变化       : {fmt(st.live_delta_lines)} 行 / {fmt(st.live_delta_bytes)} B")
    print(f"   文件物理字节净变化   : {fmt(st.physical_delta_bytes)} B")
    print(f"   涉及文件数           : {fmt(st.files)}")
    print()


def main():
    which = sys.argv[1] if len(sys.argv) > 1 else "all"

    # 1) 已提交（48小时窗口内 19 个提交）
    committed = run(["git", "diff", "--no-color", "-U0", "909818440..HEAD"])
    per_committed = parse_diff(committed)

    # 2) 工作区未提交改动（已跟踪文件）
    wt = run(["git", "diff", "--no-color", "-U0", "HEAD"])
    per_wt = parse_diff(wt)

    # 3) 未跟踪文件
    untracked_raw = run(["git", "ls-files", "--others", "--exclude-standard"])
    untracked = [x for x in untracked_raw.split("\n") if x.strip()]
    per_untracked = parse_untracked(untracked)

    print("=" * 70)
    print("统计范围：最近 48 小时（2026-12-01 01:46 ~ 2026-12-03 01:46）")
    print("=" * 70)
    print()

    t_c, c_c = report("committed", per_committed)
    t_w, c_w = report("worktree", per_wt)
    t_u, c_u = report("untracked", per_untracked)

    print_stat("【A】48小时内已提交（19 个提交, 909818440..HEAD）", t_c)
    print_stat("【B】工作区未提交改动（已跟踪文件）", t_w)
    print_stat("【C】工作区新增未跟踪文件", t_u)

    total = Stat()
    total.merge(t_c)
    total.merge(t_w)
    total.merge(t_u)
    print_stat("【合计】A+B+C", total)

    print("=" * 70)
    print("按类别拆分（合计）：")
    allcats = {}
    for src in (c_c, c_w, c_u):
        for k, v in src.items():
            allcats.setdefault(k, Stat()).merge(v)
    for k in sorted(allcats, key=lambda x: -allcats[x].del_lines):
        st = allcats[k]
        print(f"  {k:12s} 文件{fmt(st.files):>4} | 新增代码 {fmt(st.add_code_lines):>6} 行"
              f" | 注释掉 {fmt(st.commented_lines):>6} 行 | 删除 {fmt(st.del_lines):>6} 行"
              f" | 有效代码净 {fmt(st.live_delta_lines):>7} 行"
              f" | 体积净 {fmt(st.live_delta_bytes):>9} B")
    print()

    # Top 改动文件
    print("Top 15 改动文件（按删除+注释掉代码行数）：")
    allf = {}
    for src in (per_committed, per_wt, per_untracked):
        for p, st in src.items():
            allf[p] = st
    for p, st in sorted(allf.items(), key=lambda kv: -(kv[1].del_lines + kv[1].commented_lines))[:15]:
        print(f"  {p[:76]:76s} 新{st.add_code_lines:5d} 注掉{st.commented_lines:5d} 删{st.del_lines:5d}")
    print()

    # 纯删除最多的文件
    print("Top 10 净减少体积文件（有效代码字节下降最多）：")
    for p, st in sorted(allf.items(), key=lambda kv: kv[1].live_delta_bytes)[:10]:
        print(f"  {p[:76]:76s} {fmt(st.live_delta_bytes):>10} B")


if __name__ == "__main__":
    main()
