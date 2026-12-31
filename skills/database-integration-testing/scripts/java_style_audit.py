# -*- coding: utf-8 -*-
"""Java 源码「注释 / 引用 / 格式」合规审计器。

对应规范：references/java-style-and-comments.md

用法：
    python3 java_style_audit.py [scan|fix] [选项]

子命令：
    scan                        扫描 src 下全部 .java，输出各类不合规清单（默认）
    fix                         对可安全机械修复的项就地修改（需 --apply 才写入）
    --scope <dir|file> ...      限定扫描范围，默认 src
    --out <json>                把扫描结果写入 JSON
    --check author|since|blank|fqref|reflect|override-doc|class-doc|method-doc|param
                                只跑指定检查项，默认全部
    --apply                     fix 子命令真正写盘；不带则 dry-run 只打印将改动的文件

设计要点：
- 一切结构判断都基于「屏蔽注释与字符串后的代码视图」，避免注释文本、文本块 SQL、
  被整段注释掉的旧代码干扰。
- @since 的期望值取该文件首次 git 提交日期（git log --diff-filter=A --follow）。
- 全文引用检测排除 package/import 行；同名类冲突属于合法例外，需人工复核。
"""
import os
import re
import sys
import json
import bisect
import subprocess

ROOT = os.getcwd()
SRC = 'src'

CHECKS = ['author', 'since', 'blank', 'fqref', 'reflect', 'override-doc',
          'class-doc', 'method-doc', 'param']


def git_first_dates():
    """返回 {相对路径(正斜杠): 首次提交日期 yyyy-MM-dd}。"""
    try:
        out = subprocess.check_output(
            ['git', 'log', '--diff-filter=A', '--date=short',
             '--format=@@%ad', '--name-only', '--', SRC],
            cwd=ROOT, stderr=subprocess.DEVNULL,
        ).decode('utf-8', 'replace')
    except Exception:
        return {}
    dates = {}
    cur = None
    for line in out.splitlines():
        line = line.strip()
        if not line:
            continue
        if line.startswith('@@'):
            cur = line[2:]
            continue
        path = line.replace('\\', '/')
        if path.endswith('.java') and cur and path not in dates:
            dates[path] = cur
    return dates


def mask(src, fill=' '):
    """把注释与字符串清空（保留换行与长度），返回代码视图。"""
    fill = fill[0]
    out = list(src)
    i, n, st = 0, len(src), 'code'
    while i < n:
        c = src[i]
        two, three = src[i:i + 2], src[i:i + 3]
        if st == 'code':
            if two == '//':
                st = 'line'; out[i] = out[i + 1] = fill; i += 2; continue
            if two == '/*':
                st = 'block'; out[i] = out[i + 1] = fill; i += 2; continue
            if three == '"""':
                st = 'text'; out[i] = out[i + 1] = out[i + 2] = fill; i += 3; continue
            if c in '"\'':
                q = c; out[i] = fill; i += 1
                while i < n:
                    if src[i] == '\\':
                        out[i] = fill; i += 1
                        if i < n: out[i] = fill; i += 1
                        continue
                    if i < n and src[i] == q:
                        out[i] = fill; i += 1; break
                    if src[i] == '\n':
                        break
                    out[i] = fill; i += 1
                continue
            i += 1
        elif st == 'line':
            if c == '\n': st = 'code'; i += 1
            else: out[i] = fill; i += 1
        elif st == 'block':
            if two == '*/':
                out[i] = out[i + 1] = fill; i += 2; st = 'code'
            else:
                if c != '\n': out[i] = fill
                i += 1
        else:  # text block
            if three == '"""':
                out[i] = out[i + 1] = out[i + 2] = fill; i += 3; st = 'code'
            else:
                if c != '\n': out[i] = fill
                i += 1
    return ''.join(out)


def advance_line_state(line, state):
    i = 0
    n = len(line)
    st = state
    while i < n:
        c = line[i]
        two = line[i:i + 2]
        three = line[i:i + 3]
        if st == 'code':
            if two == '//':
                st = 'line'
                break
            if two == '/*':
                st = 'block'
                i += 2
                continue
            if three == '"""':
                st = 'text'
                i += 3
                continue
            if c in '"\'':
                q = c
                i += 1
                while i < n:
                    if line[i] == '\\':
                        i += 2
                        continue
                    if line[i] == q:
                        i += 1
                        break
                    i += 1
                continue
            i += 1
        elif st == 'block':
            if two == '*/':
                st = 'code'
                i += 2
            else:
                i += 1
        else:
            if three == '"""':
                st = 'code'
                i += 3
            else:
                i += 1
    return 'code' if st == 'line' else st


def code_blank_flags(src):
    """按代码视图判断真实空行，避免把注释或文本块内的空行当成源码空行。"""
    flags = []
    state = 'code'
    for line in src.split('\n'):
        if line.strip() == '':
            flags.append(state == 'code')
        else:
            flags.append(False)
            state = advance_line_state(line, state)
    return flags


def collect_files(scope):
    files = []
    for p in scope:
        if os.path.isdir(p):
            for dp, _, fn in os.walk(p):
                for name in fn:
                    if name.endswith('.java'):
                        files.append(os.path.join(dp, name).replace('\\', '/'))
        elif p.endswith('.java') and os.path.isfile(p):
            files.append(p.replace('\\', '/'))
    return sorted(files)


def javadoc_before(lines, code_lines, idx):
    """从声明行 idx 向上取紧邻的 javadoc，返回 (start, end, text) 或 None。"""
    j = idx - 1
    while j >= 0 and not code_lines[j].strip():
        j -= 1
    while j >= 0 and code_lines[j].strip().startswith('@'):
        j -= 1
        while j >= 0 and not code_lines[j].strip():
            j -= 1
    if j < 0 or not lines[j].strip().endswith('*/'):
        return None
    end = j
    k = j
    while k >= 0 and '/**' not in lines[k]:
        k -= 1
    if k < 0:
        return None
    return (k, end, '\n'.join(lines[k:end + 1]))


CLASS_DECL = re.compile(
    r'^\s*(?:public\s+|abstract\s+|final\s+|sealed\s+|non-sealed\s+)*'
    r'(class|interface|enum|record|@interface)\s+(\w+)')
METHOD_DECL = re.compile(
    r'^\s{4,}(?:(?:public|private|protected|default|static|final|synchronized|native|abstract)\s+)*'
    r'[A-Za-z_$][\w$<>,\[\]\.\?\s]*\s+(\w+)\s*\(')
PARAM_TAG = re.compile(r'^\s*\*\s*@param\s+(\w+)\s*(.*)$')
RETURN_TAG = re.compile(r'^\s*\*\s*@return\s+(.*)$')


def split_params(inner):
    out, depth, cur = [], 0, ''
    for ch in inner:
        if ch in '<([':
            depth += 1
        elif ch in '>)]':
            depth -= 1
        if ch == ',' and depth == 0:
            if cur.strip(): out.append(cur.strip())
            cur = ''
        else:
            cur += ch
    if cur.strip():
        out.append(cur.strip())
    return out


def real_param_names(sig):
    """从（可能跨行的）方法签名里取真实参数名。"""
    if '(' not in sig or ')' not in sig:
        return []
    inner = sig[sig.index('(') + 1:sig.rindex(')')]
    names = []
    for p in split_params(inner):
        m = re.search(r'(\w+)\s*(?:\[\s*\])?\s*(?:=.*)?$', p)
        if m:
            names.append(m.group(1))
    return names


TYPE_DECL = re.compile(r'\b(class|interface|enum|record)\s+([A-Za-z_$][\w$]*)')


def line_offsets(src):
    offsets = [0]
    pos = src.find('\n')
    while pos >= 0:
        offsets.append(pos + 1)
        pos = src.find('\n', pos + 1)
    return offsets


def line_no(offsets, pos):
    return bisect.bisect_right(offsets, pos) - 1


def find_matching_brace(code, pos):
    depth = 0
    for i in range(pos, len(code)):
        if code[i] == '{':
            depth += 1
        elif code[i] == '}':
            depth -= 1
            if depth == 0:
                return i
    return -1


def parse_type_members(code, body_start, body_end, skip_enum_constants=False):
    if skip_enum_constants:
        i = body_start + 1
        paren = 0
        found = -1
        while i < body_end:
            c = code[i]
            if c == '(':
                paren += 1
            elif c == ')':
                paren = max(0, paren - 1)
            elif paren == 0 and c == '{':
                close = find_matching_brace(code, i)
                if close < 0 or close >= body_end:
                    break
                i = close + 1
                continue
            elif paren == 0 and c == ';':
                found = i
                break
            i += 1
        if found < 0:
            return []
        body_start = found
    members = []
    i = body_start + 1
    start = None
    paren = 0
    bracket = 0
    while i < body_end:
        c = code[i]
        if start is None:
            if c.isspace():
                i += 1
                continue
            start = i
        if c == '(':
            paren += 1
        elif c == ')':
            paren = max(0, paren - 1)
        elif c == '[':
            bracket += 1
        elif c == ']':
            bracket = max(0, bracket - 1)
        if paren == 0 and bracket == 0:
            if c == ';':
                members.append((start, i))
                start = None
                i += 1
                continue
            if c == '{':
                close = find_matching_brace(code, i)
                if close < 0 or close >= body_end:
                    break
                j = close + 1
                while j < body_end and code[j].isspace():
                    j += 1
                if j < body_end and code[j] == ';':
                    members.append((start, j))
                    start = None
                    i = j + 1
                    continue
                members.append((start, close))
                start = None
                i = close + 1
                continue
        i += 1
    if start is not None:
        members.append((start, max(start, body_end - 1)))
    return members


def type_bodies(code):
    bodies = []
    for m in TYPE_DECL.finditer(code):
        kw = m.group(1)
        j = m.end()
        while j < len(code) and code[j].isspace():
            j += 1
        if kw == 'record':
            if j >= len(code) or code[j] not in '(<':
                continue
        elif j >= len(code) or code[j] not in '{<':
            rest = code[j:j + 20].lstrip()
            if not (rest.startswith('extends') or rest.startswith('implements')
                    or rest.startswith('permits')):
                continue
        brace = code.find('{', m.end())
        if brace < 0:
            continue
        semi = code.find(';', m.end())
        if 0 <= semi < brace:
            continue
        close = find_matching_brace(code, brace)
        if close >= 0:
            bodies.append((brace, close, kw))
    return bodies


def member_gaps(src, lines, code):
    offsets = line_offsets(code)
    gaps = []
    for brace, close, kw in type_bodies(code):
        members = parse_type_members(code, brace, close, kw == 'enum')
        prev_end = None
        for start, end in members:
            if prev_end is not None:
                prev_line = line_no(offsets, prev_end)
                next_line = line_no(offsets, start)
                j = prev_line + 1
                while j < len(lines) and lines[j].strip() == '':
                    j += 1
                if next_line <= prev_line:
                    gaps.append((prev_line + 1, 'same-line-members'))
                elif j < len(lines) and j == prev_line + 1:
                    gaps.append((j + 1, 'missing-member-gap'))
            prev_end = end
    return gaps


def blank_issues(f, src, lines, code):
    issues = []
    flags = code_blank_flags(src)
    run = 0
    for idx, line in enumerate(lines):
        if idx < len(flags) and flags[idx]:
            run += 1
            if run == 2:
                issues.append({'file': f, 'line': idx + 1, 'kind': 'consecutive-blank'})
        else:
            run = 0
    for line, kind in member_gaps(src, lines, code):
        issues.append({'file': f, 'line': line, 'kind': kind})
    return issues


def fix_blank(src, lines):
    flags = code_blank_flags(src)
    out = []
    run = 0
    for idx, line in enumerate(lines):
        if idx < len(flags) and flags[idx]:
            run += 1
            if run >= 2:
                continue
        else:
            run = 0
        out.append(line)
    lines = out
    src = '\n'.join(lines)
    code = mask(src)
    offsets = line_offsets(code)
    inserts = set()
    for brace, close, kw in type_bodies(code):
        members = parse_type_members(code, brace, close, kw == 'enum')
        prev_end = None
        for start, end in members:
            if prev_end is not None:
                prev_line = line_no(offsets, prev_end)
                next_line = line_no(offsets, start)
                j = prev_line + 1
                while j < len(lines) and lines[j].strip() == '':
                    j += 1
                if next_line > prev_line and j < len(lines) and j == prev_line + 1:
                    inserts.add(j)
            prev_end = end
    if inserts:
        cr = '\r' if sum(1 for line in lines if line.endswith('\r')) > len(lines) // 2 else ''
        out = []
        for idx, line in enumerate(lines):
            if idx in inserts:
                out.append(cr)
            out.append(line)
        lines = out
    return '\n'.join(lines)


def audit_file(f, checks, git_dates):
    src = open(f, encoding='utf-8', errors='replace', newline='').read()
    lines = src.split('\n')
    code = mask(src)
    clines = code.split('\n')
    issues = {k: [] for k in checks}

    # 类声明与其 javadoc
    class_idx = None
    class_name = None
    class_jd = None
    for i, l in enumerate(clines):
        m = CLASS_DECL.match(l)
        if m:
            class_idx, class_name = i, m.group(2)
            class_jd = javadoc_before(lines, clines, i)
            break

    if 'class-doc' in checks and class_idx is not None and class_jd is None:
        issues['class-doc'].append({'file': f, 'line': class_idx + 1, 'name': class_name})

    if class_jd:
        doclines = class_jd[2].split('\n')
        if 'author' in checks:
            authors = [re.search(r'@author\s+(.*)', x).group(1).strip()
                       for x in doclines if re.search(r'@author\s+\S', x)]
            if not authors or any(a != 'oyzh' for a in authors):
                issues['author'].append({'file': f, 'authors': authors})
        if 'since' in checks:
            since = None
            for x in doclines:
                m = re.search(r'@since\s+(\S+)', x)
                if m:
                    since = m.group(1); break
            rel = f.replace('\\', '/')
            expect = git_dates.get(rel)
            if since is None:
                issues['since'].append({'file': f, 'kind': 'missing', 'expect': expect})
            elif not re.fullmatch(r'\d{4}-\d{2}-\d{2}', since):
                issues['since'].append({'file': f, 'kind': 'format', 'actual': since, 'expect': expect})
            elif expect and since != expect:
                issues['since'].append({'file': f, 'kind': 'mismatch', 'actual': since, 'expect': expect})

    # 方法 / 重写方法 / 参数对齐
    if {'override-doc', 'method-doc', 'param'} & set(checks):
        for i, l in enumerate(clines):
            m = METHOD_DECL.match(l)
            if not m:
                continue
            name = m.group(1)
            if name == class_name:  # 构造器
                continue
            # 收集完整签名（跨行）
            sig = l
            k = i
            depth = l.count('(') - l.count(')')
            while k + 1 < len(clines) and depth > 0:
                k += 1
                sig += ' ' + clines[k].strip()
                depth += clines[k].count('(') - clines[k].count(')')
            jd = javadoc_before(lines, clines, i)
            is_override = False
            j = i - 1
            while j >= 0:
                s = clines[j].strip()
                if not s:
                    j -= 1; continue
                if s.startswith('@'):
                    if s == '@Override': is_override = True
                    j -= 1; continue
                break
            if 'override-doc' in checks and is_override and jd:
                issues['override-doc'].append({'file': f, 'line': i + 1, 'name': name})
            if not is_override:
                if 'method-doc' in checks and jd is None:
                    issues['method-doc'].append({'file': f, 'line': i + 1, 'name': name})
                if 'param' in checks and jd:
                    jdtext = jd[2]
                    doc_params = [PARAM_TAG.match(x).group(1)
                                  for x in jdtext.split('\n') if PARAM_TAG.match(x)]
                    real = real_param_names(sig)
                    if real and set(doc_params) != set(real):
                        issues['param'].append({'file': f, 'line': i + 1, 'name': name,
                                                'doc': doc_params, 'real': real})

    if 'blank' in checks:
        issues['blank'].extend(blank_issues(f, src, lines, code))

    if 'fqref' in checks:
        for idx, l in enumerate(clines):
            s = l.strip()
            if s.startswith('import ') or s.startswith('package '):
                continue
            if re.search(r'\bcn\.oyzh\.[A-Za-z0-9_.]+', l):
                issues['fqref'].append({'file': f, 'line': idx + 1,
                                        'text': lines[idx].strip()})
                break

    if 'reflect' in checks:
        # 真反射调用：排除 import/package 行；Class.forName 放宽（自定义类加载器/动态驱动加载必需），
        # 排除 XxxFactory.newInstance() 与业务对象同名 invoke()（如 ToolMethod.invoke()）。
        pat = re.compile(r'getDeclared(?:Method|Field|Constructor|Methods|Fields|Classes)|'
                         r'get(?:Declared)?Methods\(|\b(?:holder|clazz|type)\.getField\(|'
                         r'\.setAccessible\(|'
                         r'\.getClass\(\)\.get(?:Declared)?(?:Method|Field|Constructor)|'
                         r'\.getClass\(\)\.newInstance\(\)')
        hits = []
        for idx, l in enumerate(clines):
            s = l.strip()
            if s.startswith('import ') or s.startswith('package '):
                continue
            if pat.search(l):
                hits.append((idx + 1, lines[idx].strip()))
        # 只认显式 TODO 标记（规范要求「对反射部分予以 TODO 明确说明」）。
        # 经 ShellDriverReflectionUtil/ReflectUtil 封装调用的反射点，其必要性在封装类
        # 统一说明；扫描时仍列出供人工复核，是否豁免由规范文档判定。
        if hits and 'TODO' not in src:
            issues['reflect'].append({'file': f, 'line': hits[0][0], 'count': len(hits),
                                      'text': hits[0][1]})

    return issues


def scan(scope, checks, out):
    git_dates = git_first_dates()
    files = collect_files(scope)
    total = {k: [] for k in checks}
    for f in files:
        one = audit_file(f, checks, git_dates)
        for k in checks:
            total[k].extend(one[k])
    for k in checks:
        print('%-12s %d 处，涉及 %d 文件' % (k, len(total[k]), len({x['file'] for x in total[k]})))
    if out:
        with open(out, 'w', encoding='utf-8') as fp:
            json.dump({'total_files': len(files), 'issues': total}, fp, ensure_ascii=False, indent=1)
        print('saved:', out)
    return total


def fix(scope, checks, apply):
    """机械安全修复：author / since / blank / fqref 的确定部分。"""
    git_dates = git_first_dates()
    files = collect_files(scope)
    changed = []
    for f in files:
        src = open(f, encoding='utf-8', errors='replace', newline='').read()
        orig = src
        lines = src.split('\n')
        # 修复 1：连续空行压成单个，类成员之间补齐单个空行
        if 'blank' in checks:
            src = fix_blank(src, lines)
            lines = src.split('\n')
        # 修复 2：类 javadoc 的 @author -> oyzh / @since -> 首次提交日期
        code = mask(src); clines = code.split('\n')
        for i, l in enumerate(clines):
            m = CLASS_DECL.match(l)
            if not m:
                continue
            jd = javadoc_before(lines, clines, i)
            if not jd:
                break
            s, e = jd[0], jd[1]
            rel = f.replace('\\', '/')
            expect = git_dates.get(rel)
            for k in range(s, e + 1):
                if 'author' in checks and re.search(r'@author\s+', lines[k]):
                    lines[k] = re.sub(r'@author\s+[^\r\n]*', '@author oyzh', lines[k])
                if 'since' in checks and re.search(r'@since\s+', lines[k]):
                    if expect:
                        lines[k] = re.sub(r'@since\s+\S+', '@since ' + expect, lines[k])
            src = '\n'.join(lines)
            break
        if src != orig:
            changed.append(f)
            if apply:
                with open(f, 'w', encoding='utf-8', newline='') as fp:
                    fp.write(src)
    print(('APPLIED' if apply else 'DRY-RUN') + ' changed files:', len(changed))
    for f in changed[:50]:
        print('  ', f)
    if len(changed) > 50:
        print('   ... and', len(changed) - 50, 'more')


def main():
    args = sys.argv[1:]
    cmd = args[0] if args and args[0] in ('scan', 'fix') else 'scan'
    rest = args[1:] if args and args[0] in ('scan', 'fix') else args
    scope = [SRC]
    out = None
    apply = '--apply' in rest
    checks = list(CHECKS)
    i = 0
    while i < len(rest):
        a = rest[i]
        if a == '--scope':
            i += 1
            while i < len(rest) and not rest[i].startswith('--'):
                scope.append(rest[i]); i += 1
            scope = scope[1:] if scope[0] == SRC else scope
            continue
        if a == '--out':
            i += 1; out = rest[i]
        if a == '--check':
            i += 1; checks = [c.strip() for c in rest[i].split(',') if c.strip() in CHECKS]
        i += 1
    if cmd == 'fix':
        fix(scope, checks, apply)
    else:
        scan(scope, checks, out)


if __name__ == '__main__':
    main()
