# -*- coding: utf-8 -*-
"""Java 大型接口/实现类的成员排序与 Javadoc 补齐工具。

用法：
    python3 java_member_sorter.py sort <file.java>
    python3 java_member_sorter.py doc  <file.java>
    python3 java_member_sorter.py both <file.java>

sort：按功能分组重排顶层方法，并重建 `// ===== 分组名 =====` 分节注释。
doc ：为缺少 Javadoc 的方法按签名生成规范注释。
both：先 sort 再 doc。

设计要点：先对源码做注释与字符串屏蔽，再解析成员边界，
避免整块注释掉的旧代码、文本块字符串里的花括号干扰切分。
"""
import re
import sys

def mask_lines(lines):
    out = []
    in_block = False
    in_text = False
    for line in lines:
        buf = []
        i = 0
        n = len(line)
        while i < n:
            ch = line[i]
            two = line[i:i + 2]
            three = line[i:i + 3]
            if in_block:
                if two == '*/':
                    in_block = False
                    i += 2
                    buf.append('  ')
                else:
                    i += 1
                    buf.append(' ')
                continue
            if in_text:
                if three == '"""':
                    in_text = False
                    i += 3
                    buf.append('   ')
                else:
                    i += 1
                    buf.append(' ')
                continue
            if two == '//':
                buf.append(' ' * (n - i))
                i = n
                continue
            if two == '/*':
                in_block = True
                i += 2
                buf.append('  ')
                continue
            if three == '"""':
                in_text = True
                i += 3
                buf.append('   ')
                continue
            if ch == '"' or ch == "'":
                quote = ch
                i += 1
                buf.append(' ')
                while i < n:
                    if line[i] == '\\' and i + 1 < n:
                        i += 2
                        buf.append('  ')
                        continue
                    if line[i] == quote:
                        i += 1
                        buf.append(' ')
                        break
                    i += 1
                    buf.append(' ')
                continue
            buf.append(ch)
            i += 1
        out.append(''.join(buf))
    return out


GROUP_ORDER = [
 "连接与属性", "库与模式", "表", "视图", "字段", "约束与键", "索引",
 "触发器", "类型", "序列", "例程（函数/过程）", "记录", "SQL 执行",
 "事件", "元信息", "特性",
]

G = {g:i for i,g in enumerate(GROUP_ORDER)}

MAP = {}
def put(group, *names):
    for n in names: MAP[n]=group

put("连接与属性",
    "getConnManager","getProperties","getProperty","hasProperty","putProperty",
    "dialect","connection","newConnection","scopeOf","applyScope","isReadonly","tableSpaces")
put("库与模式",
    "database","existDatabase","selectDatabases","createDatabase","alterDatabase","dropDatabase",
    "selectSchemas","schema","createSchema","alterSchema","dropSchema")
put("表",
    "selectTables","selectTablesSimple","selectTable","selectTableSimple","createTable","alertTable","showCreateTable",
    "renameTable","clearTable","truncateTable","dropTable","cloneTable","tableSize","showCreateDdl",
    "selectParentTables","existTable")
put("视图",
    "selectViews","selectViewsSimple","selectView","selectViewSimple","createView","alertView",
    "renameView","dropView","cloneView","existView","showCreateView","viewSize","viewRecords","viewColumns")
put("字段", "selectColumns")
put("约束与键", "selectChecks","selectForeignKeys","selectForeignKeyTables","selectPrimaryKeys","existPrimaryKey")
put("索引",
    "selectIndexes","selectIndexDefinition","existIndex","showCreateIndex","createIndex","dropIndex",
    "executeIndexSql","cloneIndex","renameIndex")
put("触发器",
    "selectTriggers","existTrigger","showCreateTrigger","createTrigger","dropTrigger","executeTriggerSql",
    "cloneTrigger","renameTrigger")
put("类型",
    "selectTypes","existType","showCreateType","createType","alertType","renameType","cloneType","dropType",
    "executeTypeSql")
put("序列",
    "selectSequences","selectSequencesSimple","selectSequence","existSequence","showCreateSequence",
    "createSequence","alertSequence","renameSequence","cloneSequence","dropSequence","executeSequenceSql","existAutoIncrement",
    "sequenceSize")
put("例程（函数/过程）",
    "selectFunctions","selectFunctionsSimple","selectFunction","selectFunctionSimple",
    "selectProcedures","selectProceduresSimple","selectProcedure","selectProcedureSimple",
    "createFunction","alertFunction","dropFunction","cloneFunction","renameFunction",
    "createProcedure","alertProcedure","dropProcedure","cloneProcedure","renameProcedure",
    "listRoutineParam","listFunctionParam","listProcedureParam",
    "showCreateFunction","showCreateProcedure","functionSize","procedureSize")
put("记录",
    "selectRecords","selectRecord","insertRecord","updateRecord","deleteRecord","selectRecordCount")
put("SQL 执行",
    "executeSql","executeSqlSimple","executeSqlRaw","executeSqlList","executeSingleSql","explainSql",
    "insertBatch","queryString","queryLong","count","fillParams","getGeneratedKeys","printSql")
put("事件",
    "selectEvents","selectEventsSimple","selectEvent","selectEventSimple","newEvent","newEventInstance",
    "createEvent","alertEvent","renameEvent","cloneEvent","dropEvent","showCreateEvent","eventSize",
    "eventCreateSql","eventAlertSql","eventDefinitionSql","eventIntervalClause","eventStatusClause")
put("元信息", "selectVersion","selectProduct","selectClientCharacter","charsets",
    "engines","collation","databaseCollation")
put("连接与属性", "start","close","isConnected","getShellConnect","initHost","initClient",
    "closeProxyTunnel","stateProperty","valueForBinding","initConnection","connManager","dispose")
put("库与模式", "databaseNames")
put("视图", "initViewGeneratedColumns","initViewGeneratedColumnsFromDefinition")
put("SQL 执行", "unquoteIdentifier","quoteIdentifier","parseSql","splitSql")
put("特性", "isSupportFeature","isSupportCheckFeature","isSupportEventFeature")

# 组内顺序：查询 → 存在性 → 创建 → 修改 → 重命名 → 克隆 → 清空/截断 → 删除
#            → 定义（showCreate）→ 执行相关 SQL → 统计 → 其他辅助
OVERRIDE = {
    # 连接与属性
    "applyScope": 5, "scopeOf": 6, "connection": 10, "newConnection": 12,
    "dialect": 15, "getConnManager": 20,
    "getProperties": 30, "getProperty": 31, "hasProperty": 32, "putProperty": 33,
    "isReadonly": 40, "tableSpaces": 45,
    # 库与模式：单对象查询排在列表查询之后
    "database": 12, "schema": 13,
    # 视图
    "viewColumns": 15, "viewRecords": 16,
    # 索引
    "selectIndexDefinition": 15,
    # 例程
    "listRoutineParam": 16, "listFunctionParam": 17, "listProcedureParam": 18,
    # 事件
    "newEvent": 28, "newEventInstance": 29,
    "eventCreateSql": 88, "eventAlertSql": 89, "eventDefinitionSql": 90,
    "eventIntervalClause": 91, "eventStatusClause": 92,
    # SQL 执行辅助
    "count": 92, "queryString": 93, "queryLong": 94, "fillParams": 95,
    "getGeneratedKeys": 96, "printSql": 97,
    # 特性
    "isSupportFeature": 10, "isSupportCheckFeature": 11, "isSupportEventFeature": 12,
}
PREFIX = [
 ("select", 10), ("exist", 20), ("create", 30), ("alert", 35), ("alter", 35),
 ("rename", 50), ("clone", 60), ("clear", 72), ("truncate", 73), ("drop", 75),
 ("showCreate", 80), ("execute", 85), ("insert", 30), ("update", 35), ("delete", 70),
]
def order_of(name):
    if name in OVERRIDE: return OVERRIDE[name]
    for k, v in PREFIX:
        if name.startswith(k): return v
    if name.endswith("Size") or name.endswith("Count"): return 98
    return 90   # 其他（辅助/子句）

def key(name):
    if name not in MAP:
        return (99, 99, name)
    return (G[MAP[name]], order_of(name), name)


PARAM_DESC = {
    'database': '库名称，可为空', 'dbName': '库名称，可为空', 'databaseContext': '库上下文',
    'schema': '模式名称，可为空', 'scope': '模式名称，可为空',
    'tableName': '表名称', 'viewName': '视图名称', 'indexName': '索引名称',
    'triggerName': '触发器名称', 'functionName': '函数名称', 'procedureName': '存储过程名称',
    'sequenceName': '序列名称', 'eventName': '事件名称', 'typeName': '类型名称',
    'columnName': '字段名称', 'objectName': '对象名称', 'oldName': '原名称', 'newName': '新名称',
    'param': '参数', 'sql': 'SQL 语句', 'sqlList': 'SQL 列表', 'start': '起始位置',
    'limit': '数量限制', 'name': '名称', 'definition': '定义对象', 'table': '表', 'view': '视图',
    'index': '索引', 'trigger': '触发器', 'function': '函数', 'procedure': '存储过程',
    'sequence': '序列', 'event': '事件', 'type': '类型', 'column': '字段',
    'connection': '连接', 'statement': '语句', 'resultSet': '结果集', 'oid': '对象 ID',
    'newTableName': '新表名称', 'newViewName': '新视图名称', 'newIndexName': '新索引名称',
    'newTriggerName': '新触发器名称', 'newFunctionName': '新函数名称',
    'newProcedureName': '新存储过程名称', 'newSequenceName': '新序列名称',
    'newEventName': '新事件名称', 'oldTableName': '原表名称', 'oldViewName': '原视图名称',
    'oldIndexName': '原索引名称', 'oldTriggerName': '原触发器名称',
    'oldFunctionName': '原函数名称', 'oldProcedureName': '原存储过程名称',
    'oldSequenceName': '原序列名称', 'oldEventName': '原事件名称',
    'filter': '过滤条件', 'filters': '过滤条件列表', 'columns': '字段列表',
    'records': '记录列表', 'objectType': '对象类型', 'sqlBuilder': 'SQL 构造器',
    'tableNames': '表名称列表', 'value': '值', 'key': '键', 'file': '文件', 'path': '路径',
    'db': '库名称，可为空', 'catalog': '目录名称',
}

NOUN = {
    'Table': '表', 'Tables': '表', 'View': '视图', 'Views': '视图', 'Column': '字段',
    'Columns': '字段', 'Index': '索引', 'Indexes': '索引', 'Trigger': '触发器',
    'Triggers': '触发器', 'Function': '函数', 'Functions': '函数', 'Procedure': '存储过程',
    'Procedures': '存储过程', 'Sequence': '序列', 'Sequences': '序列', 'Event': '事件',
    'Events': '事件', 'Type': '类型', 'Types': '类型', 'Database': '数据库',
    'Databases': '数据库', 'Schema': '模式', 'Schemas': '模式', 'Record': '记录',
    'Records': '记录', 'Checks': '检查约束', 'ForeignKeys': '外键', 'PrimaryKeys': '主键',
    'RoutineParam': '例程参数', 'Version': '版本', 'Product': '产品信息',
    'ClientCharacter': '客户端字符集', 'Charsets': '字符集', 'ParentTables': '父表',
    'TableSize': '表数量', 'ViewSize': '视图数量', 'FunctionSize': '函数数量',
    'ProcedureSize': '存储过程数量', 'EventSize': '事件数量', 'SequenceSize': '序列数量',
    'Sql': 'SQL', 'Batch': '批量 SQL', 'EventDefinition': '事件定义',
    'DatabaseNames': '库名称列表', 'Engines': '存储引擎', 'Collation': '排序规则',
    'DatabaseCollation': '库排序规则', 'GeneratedColumns': '生成列',
    'ConnManager': '连接管理器', 'Properties': '属性', 'Property': '属性',
    'ShellConnect': '连接信息', 'Session': '会话', 'Host': '主机', 'Port': '端口',
    'ConnConfig': '连接配置', 'Config': '配置', 'Result': '结果',
    'TableSpace': '表空间', 'TableSpaces': '表空间', 'Dialect': '方言',
}

VERB = {
    'dialect': '获取', 'viewRecords': '查询视图', 'viewColumns': '查询视图',
    'tableSpaces': '查询', 'clear': '清空', 'truncate': '截断',
    'select': '查询', 'exist': '判断是否存在', 'create': '创建', 'alert': '修改', 'alter': '修改',
    'drop': '删除', 'rename': '重命名', 'clone': '克隆', 'showCreate': '查询创建语句',
    'execute': '执行', 'list': '查询', 'insert': '新增', 'update': '更新', 'delete': '删除',
    'new': '创建', 'start': '启动', 'close': '关闭', 'init': '初始化',
    'get': '获取', 'set': '设置', 'is': '判断是否', 'valueForBinding': '绑定值',
    'stateProperty': '状态属性', 'print': '打印', 'query': '查询', 'count': '统计',
}

RETURN_DESC = {
    'boolean': '是否存在', 'void': None, 'DBDialect': '方言', 'int': '处理数量', 'long': '数量',
    'String': '创建语句', 'Connection': '连接', 'Statement': '语句',
    'DBObjects': '对象列表', 'DBQueryResults': '执行结果', 'DBColumns': '字段列表',
    'Map': '结果映射',
}


def split_params(text):
    out, depth, cur = [], 0, ''
    for ch in text:
        if ch in '<([':
            depth += 1
        elif ch in '>)]':
            depth -= 1
        if ch == ',' and depth == 0:
            out.append(cur.strip())
            cur = ''
        else:
            cur += ch
    if cur.strip():
        out.append(cur.strip())
    return out


def noun_of(name):
    low = name.lower()
    for k, v in sorted(NOUN.items(), key=lambda x: -len(x[0])):
        if k.lower() in low:
            return v
    return '对象'


SPECIAL = {
    'database': '查询数据库', 'schema': '查询模式',
    'isReadonly': '判断是否只读', 'isConnected': '判断是否已连接',
    'isConnecting': '判断是否连接中', 'stateProperty': '状态属性',
    'valueForBinding': '获取绑定值', 'printSql': '打印 SQL',
}

def noun_key(name):
    low = name.lower()
    for k in sorted(NOUN, key=lambda x: -len(x)):
        if k.lower() in low:
            return k
    return None


def describe(name, ret):
    if name in SPECIAL:
        return SPECIAL[name]
    if name.endswith('Size'):
        return f'查询{noun_of(name)}'
    if name.endswith('Count'):
        return f'统计{noun_of(name)}'
    for k in sorted(VERB, key=lambda x: -len(x)):
        if name.startswith(k):
            verb = VERB[k]
            break
    else:
        return name
    nk = noun_key(name)
    noun = NOUN.get(nk, '对象') if nk else '对象'
    if name.endswith('Size'):
        return f'查询{noun}'
    if name.endswith('Count') or name.startswith('count'):
        return f'统计{noun}'
    if nk and nk.endswith('s') and nk not in ('Checks', 'ForeignKeys', 'PrimaryKeys', 'Charsets'):
        return f'{verb}{noun}列表'
    return f'{verb}{noun}'


def doc_for(sig, ret, params):
    name = sig
    title = describe(name, ret)
    lines = ['    /**', f'     * {title}']
    if name.startswith('showCreate'):
        lines.append('     *')
        lines.append('     * @return 创建语句，不存在时返回 {@code null}')
        return lines + ['     */']
    if params:
        lines.append('     *')
        for p in params:
            pname = re.sub(r'\[\]$', '', p.split('=')[0].strip()).split()[-1]
            lines.append(f'     * @param {pname} {PARAM_DESC.get(pname, "参数")}')
    if ret and ret != 'void':
        if not params:
            lines.append('     *')
        base = re.match(r'[\w\.]+', ret).group(0)
        if base == 'boolean':
            if name.startswith('exist'):
                desc = '是否存在'
            elif name.startswith('is'):
                desc = SPECIAL.get(name, '判断是否成立').replace('判断', '')
            elif name.startswith('contains') or name.startswith('has'):
                desc = '是否包含'
            elif name.startswith('support'):
                desc = '是否支持'
            else:
                desc = '是否成功'
        elif base in ('int', 'long', 'Integer', 'Long', 'double', 'float', 'short'):
            desc = '数量' if (name.endswith('Size') or name.endswith('Count')) else '结果'
        elif base == 'String':
            desc = '创建语句' if name.startswith('showCreate') else ('SQL' if 'Sql' in name else '结果')
        elif base in RETURN_DESC:
            desc = RETURN_DESC[base]
        elif base and base[0].isupper() and noun_key(name):
            noun = noun_of(name)
            if name.startswith('select') or name in ('database', 'schema'):
                desc = noun + '，不存在时返回 {@code null}'
            else:
                desc = noun
        else:
            desc = '结果'
        lines.append(f'     * @return {desc}')
    lines.append('     */')
    return lines


DECL_DOC = re.compile(r'^    (?:default |static |public |private |protected |final )*([A-Za-z_][\w<>,\[\]\.\? ]*?)\s+(\w+)\s*\(')


def process(path):
    lines = open(path).read().split('\n')
    code = mask_lines(lines)
    added = 0
    i = 0
    out = []
    while i < len(lines):
        m = DECL_DOC.match(code[i])
        if not m:
            out.append(lines[i])
            i += 1
            continue
        # 已有 javadoc 则跳过
        j = len(out) - 1
        while j >= 0 and (not out[j].strip() or out[j].strip().startswith('@')):
            j -= 1
        if j >= 0 and out[j].strip() == '*/':
            out.append(lines[i])
            i += 1
            continue
        ret, name = m.group(1).strip(), m.group(2)
        # 收集完整签名（可能跨行）
        buf = []
        depth = 0
        k = i
        while k < len(code):
            buf.append(code[k])
            depth += code[k].count('(') - code[k].count(')')
            if depth <= 0:
                break
            k += 1
        full = ' '.join(buf)
        inner = full[full.index('(') + 1:]
        if ')' in inner:
            inner = inner[:inner.rindex(')')]
        params = split_params(inner)
        if not params or params == ['']:
            params = []
        ret_clean = ret.strip()
        # 注释插到注解之前，保持 “javadoc → 注解 → 声明” 的规范顺序
        pos = len(out)
        while pos - 1 >= 0 and out[pos - 1].strip().startswith('@'):
            pos -= 1
        out[pos:pos] = doc_for(name, ret_clean, params)
        added += 1
        out.append(lines[i])
        i += 1
    text = '\n'.join(out)
    # javadoc 与注解之间不留空行
    text = re.sub(r'\*/\n\n(    @)', r'*/\n\1', text)
    open(path, 'w').write(text)
    return added




DECL = re.compile(r'^    (?:default |static |public |private |protected |final )*[A-Za-z_][\w<>,\[\]\.\? ]*\s+(\w+)\s*\(')
CTOR = re.compile(r'^    (?:public |private |protected )?([A-Z]\w+)\s*\(')


group_key = key


def match_end(code, i, end):
    """从方法声明行 i 起，按代码视图的花括号配平找到结束行。"""
    depth = 0
    started = False
    j = i
    while j < end:
        for ch in code[j]:
            if ch == '{':
                depth += 1
                started = True
            elif ch == '}':
                depth -= 1
                if started and depth == 0:
                    return j
        if not started and code[j].rstrip().endswith(';'):
            return j
        j += 1
    return end - 1


def parse_units(lines, code, start, end):
    """把 [start, end) 切成顶层成员单元，返回 [(key, name, text_lines)]。"""
    units = []
    i = start
    pending = []
    last_key = None
    seen_ctor = False
    while i < end:
        st_code = code[i].strip()
        st_raw = lines[i].strip()
        if not st_raw:
            pending.append(lines[i])
            i += 1
            continue
        if st_raw.startswith('//') and '=====' in st_raw:
            if any(x.strip() for x in pending):
                units.append((last_key or (99, 99, 'zzz'), '#comment', pending))
            pending = []
            i += 1
            continue
        if not st_code or st_code.startswith('@'):
            # 注释行 / 注解行：作为下一个成员的前置内容
            pending.append(lines[i])
            i += 1
            continue

        cm = CTOR.match(code[i])
        if cm and not seen_ctor:
            j = match_end(code, i, end)
            units.append(((0, 0, 'ctor'), '__ctor__', pending + lines[i:j + 1]))
            pending = []
            last_key = (0, 0, 'ctor')
            seen_ctor = True
            i = j + 1
            continue

        m = DECL_DOC.match(code[i])
        if m:
            name = m.group(1)
            j = match_end(code, i, end)
            units.append((group_key(name) if name in MAP else (last_key or (99, 99, name)),
                          name, pending + lines[i:j + 1]))
            pending = []
            last_key = units[-1][0]
            i = j + 1
            continue

        # 其他顶层成员（字段、静态块等）
        units.append((last_key or (99, 99, 'zzz'), '#other', pending + [lines[i]]))
        pending = []
        i += 1

    if any(x.strip() for x in pending):
        units.append((last_key or (99, 99, 'zzz'), '#tail', pending))
    return units


def sort_file(path):
    src = open(path).read()
    lines = src.split('\n')
    code = mask_lines(lines)

    first = next(i for i, l in enumerate(code) if DECL.match(l))
    # 回溯首个方法的 javadoc / 注解，字段与静态块留在 header
    k = first
    while k - 1 >= 0:
        prev = lines[k - 1].strip()
        if prev.startswith('//') and '=====' in prev:
            break
        if prev.startswith('@') or prev.startswith('*') or prev.startswith('/**') or prev.startswith('//'):
            k -= 1
            continue
        break
    first = k

    last = max(i for i, l in enumerate(code) if l.strip() == '}')
    header = lines[:first]
    while header and (not header[-1].strip()
                      or ('=====' in header[-1] and header[-1].strip().startswith('//'))):
        header.pop()

    units = parse_units(lines, code, first, last)
    order = sorted(range(len(units)), key=lambda idx: (units[idx][0], idx))

    out = []
    cur = None
    for idx in order:
        kk, name, text = units[idx]
        g = GROUP_ORDER[kk[0]] if kk[0] < len(GROUP_ORDER) else "其他"
        if g != cur:
            if out:
                out.append('')
            out.append(f'    // ===== {g} =====')
            out.append('')
            cur = g
        out.extend(text)
        out.append('')
    while out and out[-1] == '':
        out.pop()

    if header and header[-1].strip():
        header = header + ['']
    new = header + out + [''] + lines[last:]
    text = '\n'.join(new)
    text = re.sub(r'\n{3,}', '\n\n', text)
    open(path, 'w').write(text)
    return len(units)




def main():
    if len(sys.argv) < 3:
        print(__doc__)
        return
    action, path = sys.argv[1], sys.argv[2]
    if action in ('sort', 'both'):
        print('sorted', sort_file(path))
    if action in ('doc', 'both'):
        print('documented', process(path))


if __name__ == '__main__':
    main()
