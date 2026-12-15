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


def mask(src):
    """把注释与字符串清空（保留换行与长度），返回代码视图。"""
    out = list(src)
    i, n, st = 0, len(src), 'code'
    while i < n:
        c = src[i]
        two, three = src[i:i + 2], src[i:i + 3]
        if st == 'code':
            if two == '//':
                st = 'line'; out[i] = out[i + 1] = ' '; i += 2; continue
            if two == '/*':
                st = 'block'; out[i] = out[i + 1] = ' '; i += 2; continue
            if three == '"""':
                st = 'text'; out[i] = out[i + 1] = out[i + 2] = ' '; i += 3; continue
            if c in '"\'':
                q = c; out[i] = ' '; i += 1
                while i < n:
                    if src[i] == '\\':
                        out[i] = ' '; i += 1
                        if i < n: out[i] = ' '; i += 1
                        continue
                    if i < n and src[i] == q:
                        out[i] = ' '; i += 1; break
                    if src[i] == '\n':
                        break
                    out[i] = ' '; i += 1
                continue
            i += 1
        elif st == 'line':
            if c == '\n': st = 'code'; i += 1
            else: out[i] = ' '; i += 1
        elif st == 'block':
            if two == '*/':
                out[i] = out[i + 1] = ' '; i += 2; st = 'code'
            else:
                if c != '\n': out[i] = ' '
                i += 1
        else:  # text block
            if three == '"""':
                out[i] = out[i + 1] = out[i + 2] = ' '; i += 3; st = 'code'
            else:
                if c != '\n': out[i] = ' '
                i += 1
    return ''.join(out)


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
        run = 0
        for idx, l in enumerate(lines):
            if l.strip() == '':
                run += 1
                if run >= 2:
                    issues['blank'].append({'file': f, 'line': idx + 1})
                    break
            else:
                run = 0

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
        # 修复 1：连续空行 -> 单个空行（只在代码视图确认是空行，源码层处理）
        if 'blank' in checks:
            out, run = [], 0
            for l in lines:
                if l.strip() == '':
                    run += 1
                    if run >= 2:
                        continue
                else:
                    run = 0
                out.append(l)
            lines = out
            src = '\n'.join(lines)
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
