#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""把 DBClient 已上提的模版方法从各子客户端中删除。

删除规则：
 A. 单作用域委托：函数体只有一句 this.xxx(...) 调用，且 DBClient 已有同名同参数个数的默认实现。
 B. 双作用域参数组装：函数体 new Shell*Param 后转调同名 param 方法，且该族已由 DBClient 模版接管。
 C. 单作用域参数组装：同上，但只接收一个作用域参数（如 selectTriggers(scope)、selectSchemaTypes(scope)）。
"""
import re
import sys
import glob
import os

sys.path.insert(0, '/tmp')
from parse2 import parse

PARAM_FAMILIES = {
    'selectTables', 'selectTablesSimple', 'selectTable', 'selectTableSimple',
    'selectViews', 'selectViewsSimple', 'selectView', 'selectViewSimple',
    'selectFunctions', 'selectFunctionsSimple', 'selectFunction', 'selectFunctionSimple',
    'selectProcedures', 'selectProceduresSimple', 'selectProcedure', 'selectProcedureSimple',
    'selectSchemaIndexes', 'selectTriggers', 'selectSchemaTypes',
    'selectSequencesSimple', 'selectColumns',
}

# DBClient 单作用域方法（名字 -> 参数个数）
DB_SINGLE = {
    'selectTables': 1, 'selectTablesSimple': 1, 'selectTable': 2, 'selectTableSimple': 2,
    'selectViews': 1, 'selectViewsSimple': 1, 'selectView': 2, 'selectViewSimple': 2,
    'selectFunctions': 1, 'selectFunctionsSimple': 1, 'selectFunction': 2, 'selectFunctionSimple': 2,
    'selectProcedures': 1, 'selectProceduresSimple': 1, 'selectProcedure': 2, 'selectProcedureSimple': 2,
    'selectSchemaIndexes': 1, 'selectTriggers': 1, 'selectSchemaTypes': 1,
    'selectSequencesSimple': 1, 'selectColumns': 2,
    'renameTable': 3, 'clearTable': 2, 'truncateTable': 2, 'dropTable': 2,
    'showCreateTable': 2, 'showCreateView': 2, 'showCreateTrigger': 2, 'showCreateFunction': 2,
    'showCreateProcedure': 2, 'showCreateSequence': 2, 'cloneSequence': 3,
    'existView': 2, 'existIndex': 2, 'existTrigger': 2, 'existType': 2, 'existPrimaryKey': 2,
    'selectIndexDefinition': 2, 'selectTriggerDefinition': 2, 'selectTypeDefinition': 2,
    'executeIndexSql': 2, 'executeTriggerSql': 2, 'executeTypeSql': 2,
    'dropTrigger': 3, 'dropType': 3,
    'selectIndexes': 2, 'selectPrimaryKeys': 2, 'selectTypes': 1, 'selectTriggers': 1,
    'tableSize': 1, 'viewSize': 1, 'procedureSize': 1, 'functionSize': 1,
}

body_cache = {}


def body_text(m):
    b = m['body']
    i = b.find('{')
    if i < 0:
        return ''
    b = b[i:]
    if b.startswith('{') and b.endswith('}'):
        b = b[1:-1]
    return re.sub(r'\s+', ' ', b).strip()


def is_param_builder(name, body):
    if 'new Shell' not in body and 'new H2' not in body and 'new SQLite' not in body:
        return False
    return re.search(r'return this\.' + name + r'\(\w+\)', body) is not None


def is_self_delegate(name, body, args):
    if not re.fullmatch(r'(return )?this\.' + name + r'\(.*\);?', body):
        return False
    return True


def javadoc_start(lines, idx):
    """从方法声明行向前回溯，返回应一并删除的起始行号（0 基）。"""
    i = idx - 1
    # 跳过注解
    while i >= 0 and lines[i].strip().startswith('@'):
        i -= 1
    if i >= 0 and lines[i].strip().endswith('*/'):
        while i >= 0 and not lines[i].strip().startswith('/**'):
            i -= 1
        return max(i, 0)
    return idx


def strip_method(lines, m):
    start = javadoc_start(lines, m['start'] - 1)
    end = m['end']  # 1 基行号，结束行索引 end-1
    # 删除后随的空行
    while end < len(lines) and lines[end].strip() == '':
        end += 1
    # 删除前面的多余空行（最多保留一个）
    while start > 0 and lines[start - 1].strip() == '' and start >= 2 and lines[start - 2].strip() == '':
        start -= 1
    return start, end


def process(path, apply=False):
    src = open(path, encoding='utf-8').read()
    lines = src.split('\n')
    ms = parse(path)
    by_sig = {}
    for m in ms:
        by_sig.setdefault((m['name'], len(m['params'])), []).append(m)

    victims = []
    for m in ms:
        k = len(m['params'])
        if k < 1 or not m['params'][0].startswith('String'):
            continue
        body = body_text(m)
        name = m['name']
        # 规则 A：单作用域委托
        if DB_SINGLE.get(name) == k and is_self_delegate(name, body, m['params']):
            victims.append((m, 'A'))
            continue
        # 规则 B：双作用域参数组装
        if k >= 2 and name in PARAM_FAMILIES and is_param_builder(name, body):
            victims.append((m, 'B'))
            continue
        # 规则 C：单作用域参数组装（DBClient 已提供默认实现）
        if DB_SINGLE.get(name) == k and is_param_builder(name, body):
            victims.append((m, 'C'))

    if not victims:
        return 0, {}

    # 去重、按行倒序删除
    seen = set()
    ranges = []
    for m, rule in victims:
        if m['start'] in seen:
            continue
        seen.add(m['start'])
        s, e = strip_method(lines, m)
        ranges.append((s, e, m['name'], rule))
    ranges.sort(reverse=True)
    # 处理区间重叠
    last_start = None
    for s, e, name, rule in ranges:
        if last_start is not None and e > last_start:
            continue
        del lines[s:e]
        last_start = s

    stat = {}
    for _, rule in victims:
        stat[rule] = stat.get(rule, 0) + 1
    if apply:
        open(path, 'w', encoding='utf-8').write('\n'.join(lines))
    return len(victims), stat


if __name__ == '__main__':
    apply = '--apply' in sys.argv
    total = 0
    names = ['mysql', 'oracle', 'dameng', 'db2', 'h2', 'sqlite', 'mariadb', 'postgresql', 'sqlserver']
    for path in [f'src/main/java/cn/oyzh/easyshell/{n}/Shell{n.capitalize()}Client.java' for n in names]:
        n, stat = process(path, apply)
        total += n
        print(f"{os.path.basename(path):32s} 删除 {n:4d}  {stat}")
    print('合计', total)
