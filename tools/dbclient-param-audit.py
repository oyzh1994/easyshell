#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""DBClient 方言子类审计工具。

两个模式：

  1. 参数入口审计（默认）
     扫描 9 个方言客户端的 `public ... selectXxx(XxxSelectParam ...)` 方法，
     核对方法体是否真的使用了参数对象上的收窄字段。
     例如 `DBCheckSelectParam` 有 `checkName` / `tableName` 两个语义：
       - 只传 checkName  -> 按检查名查询
       - 只传 tableName  -> 查该表的全部检查
       - 两者都传        -> AND 组合
     方法体若不出现 `param.getCheckName()` / `param.getTableName()`，
     说明该入口忽略了收窄条件，会把「查某个对象」退化成「查整个作用域」。

  2. 业务层裸 SQL 扫描（--raw-ddl）
     `data/**` 下的 Handler 不允许手写结构变更 SQL（DDL/DML 字面量），
     必须改为调用 DBClient 的对象方法（dropTableIfExists / clearTable 等）。
     与架构测试 DBClientScopeArchitectureTest#testBusinessHandlersAvoidRawDdl 保持同一口径。

用法：
  python tools/dbclient-param-audit.py
  python tools/dbclient-param-audit.py --raw-ddl
  python tools/dbclient-param-audit.py --silent-entries   # 报告型，恒返回 0
  python tools/dbclient-param-audit.py --show mariadb:710,1340
  python tools/dbclient-param-audit.py --json

退出码：发现缺口（参数入口忽略收窄字段 / 业务层裸 SQL）时返回 1，否则 0。
"""
import argparse
import json
import os
import re
import sys

# 仓库根目录按脚本位置推导，避免写死本机绝对路径
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MAIN_JAVA = os.path.join(ROOT, "src", "main", "java")
CLIENT_ROOT = os.path.join(MAIN_JAVA, "cn", "oyzh", "easyshell")
# 契约定义在兄弟仓库 fx-base，可用 FXD_PATH 环境变量覆盖
DB_CLIENT_PATH = os.environ.get("FXD_PATH") or os.path.join(
    os.path.dirname(ROOT), "fx-base", "fx-db", "src", "main", "java",
    "cn", "oyzh", "fx", "db", "DBClient.java")

# 方言包名 -> 客户端类名
CLIENTS = [
    ("mysql", "ShellMysqlClient"),
    ("mariadb", "ShellMariadbClient"),
    ("postgresql", "ShellPostgresqlClient"),
    ("oracle", "ShellOracleClient"),
    ("sqlserver", "ShellSqlServerClient"),
    ("db2", "ShellDb2Client"),
    ("h2", "ShellH2Client"),
    ("sqlite", "ShellSqliteClient"),
    ("dameng", "ShellDamengClient"),
    ("trino", "ShellTrinoClient"),
]

# 参数类型 -> 必须参与收窄的字段。
# 只列「名称 + 归属」这类真正影响 SQL 谓词的字段；
# isFull / start / limit 属于投影与分页，不在此列，避免把分页实现差异误判成缺口。
EXPECT = {
    "DBCheckSelectParam": ["getCheckName", "getTableName"],
    "DBIndexSelectParam": ["getIndexName", "getTableName"],
    "DBTriggerSelectParam": ["getTriggerName", "getTableName"],
    "DBColumnSelectParam": ["getTableName"],
    "DBTableSelectParam": ["getTableName"],
    "DBViewSelectParam": ["getViewName"],
    "DBFunctionSelectParam": ["getFunctionName"],
    "DBProcedureSelectParam": ["getProcedureName"],
    "DBSequenceSelectParam": ["getSequenceName"],
    "DBTypeSelectParam": ["getTypeName"],
    "DBEventSelectParam": ["getEventName"],
    "DBForeignKeySelectParam": ["getTableName"],
}

# 允许保留 SQL 字面量、不属于「业务层执行型 SQL」的文件后缀
RAW_DDL_EXEMPT = ("DataDumpHandler.java", "RunSqlFileHandler.java",
                  "DataFormatter.java", "SqlTypeFileWriter.java")
RAW_DDL_TOKENS = ['"DROP ', '"DELETE FROM ', '"TRUNCATE ',
                  '"SET FOREIGN_KEY_CHECKS', '"SET IDENTITY_INSERT', '"ALTER SEQUENCE ']

METHOD_HEAD = re.compile(
    r"(?m)^    (?:@\w+(?:\([^)]*\))?\s*\n\s*)*public [^\n;{]*\([^;{]*Param[^;{]*\)\s*\{")
PARAM_ARG = re.compile(r"(\w+Param(?:<[^>]*>)?)\s+(\w+)")

# 契约方法声明（含 default / abstract / 泛型前缀），用于「静默失效」检查
CONTRACT_HEAD = re.compile(
    r"(?m)^    (?:(?:public|protected)\s+)?(?:default\s+)?(?:<[^>]+>\s+)?"
    r"[A-Za-z_][\w<>\[\], .]*\s+(\w+)\s*\(([^)]*)\)\s*\{")
# 视为「空实现」的方法体：空块、返回 null/false/0/空集合
NOOP_BODY = re.compile(
    r"\s*(?:\{\s*\}|return\s+(?:null|false|0|List\.of\(\)|Collections\.emptyList\(\));"
    r"|\{\s*return\s+(?:null|false|0|List\.of\(\)|Collections\.emptyList\(\));\s*\})\s*$")
KEYWORDS = {"if", "for", "while", "switch", "catch", "else", "return", "try", "synchronized"}


def signature_params(text):
    """把形参列表解析成类型简称元组，用于跨文件按签名匹配（而非仅按方法名）。"""
    result = []
    for part in [item.strip() for item in text.split(",") if item.strip()]:
        part = part.split("@")[-1].strip()
        tokens = part.split()
        if len(tokens) < 2:
            return None
        type_name = " ".join(tokens[:-1])
        type_name = re.sub(r"<.*?>", "", type_name).replace("...", "[]").strip()
        result.append(type_name.split(".")[-1])
    return tuple(result)


def iter_methods(text):
    """产出 (name, params, body)：按声明行匹配的 public/default 方法。"""
    for match in CONTRACT_HEAD.finditer(text):
        name = match.group(1)
        if name in KEYWORDS:
            continue
        params = signature_params(match.group(2))
        if params is None:
            continue
        brace = text.index("{", match.end() - 1)
        depth = 0
        for pos in range(brace, len(text)):
            if text[pos] == "{":
                depth += 1
            elif text[pos] == "}":
                depth -= 1
                if depth == 0:
                    yield name, params, text[brace:pos + 1]
                    break


def analyze_silent_entries():
    """找出契约层默认是空实现、但方言没有覆写同签名的入口。

    这类入口会让调用「看起来成功、实际什么都没做」，H2 的 createFunction
    就是这么漏掉的：方言只提供了同名不同参的便捷重载。
    """
    db_client = DB_CLIENT_PATH
    if not os.path.isfile(db_client):
        raise SystemExit(f"找不到契约文件: {db_client}")
    with open(db_client, encoding="utf-8") as handle:
        contract = {}
        for name, params, body in iter_methods(handle.read()):
            contract.setdefault((name, params), body)

    noops = {sig for sig, body in contract.items() if NOOP_BODY.match(body)}
    rows = []
    for pkg, cls in CLIENTS:
        path = os.path.join(CLIENT_ROOT, pkg, cls + ".java")
        if not os.path.isfile(path):
            continue
        with open(path, encoding="utf-8") as handle:
            declared = {(name, params) for name, params, _ in iter_methods(handle.read())}
        for name, params in sorted(noops - declared):
            rows.append({"client": cls, "method": name, "params": ",".join(params)})
    return rows


def method_spans(text):
    """产出 (start, end, signature) ：带 *Param 形参的 public 方法及其方法体范围。"""
    for match in METHOD_HEAD.finditer(text):
        start = match.start()
        pos = text.index("{", match.end() - 1)
        depth = 0
        while pos < len(text):
            char = text[pos]
            if char == "{":
                depth += 1
            elif char == "}":
                depth -= 1
                if depth == 0:
                    yield start, pos + 1, match.group(0)
                    break
            pos += 1


def analyze_param_entries():
    """返回参数入口审计结果：[{client, line, param, var, missing, used, delegated}]"""
    rows = []
    for pkg, cls in CLIENTS:
        path = os.path.join(CLIENT_ROOT, pkg, cls + ".java")
        if not os.path.isfile(path):
            continue
        with open(path, encoding="utf-8") as handle:
            text = handle.read()
        for start, end, sig in method_spans(text):
            arg = PARAM_ARG.search(sig)
            if not arg:
                continue
            ptype, var = arg.group(1).split("<")[0], arg.group(2)
            expected = EXPECT.get(ptype)
            if not expected:
                continue
            body = text[start:end]
            used = sorted(set(re.findall(r"\b" + re.escape(var) + r"\.(get\w+|is\w+)\(\)", body)))
            missing = [item for item in expected if item not in used]
            rows.append({
                "client": cls,
                "file": os.path.relpath(path, ROOT).replace("\\", "/"),
                "line": text[:start].count("\n") + 1,
                "param": ptype,
                "var": var,
                "missing": missing,
                "used": used,
                # 方法体只是转调同名方法时，收窄逻辑在别处，属于「待人工确认」而非确定缺口
                "delegated": bool(re.search(r"return\s+this\.\w+\s*\(", body)),
            })
    return rows


def scan_raw_ddl():
    """扫描 data/** 下业务层手写的结构变更 SQL 字面量。"""
    base = os.path.join(MAIN_JAVA, "cn", "oyzh", "easyshell", "data")
    hits = []
    for current, _, files in os.walk(base):
        for name in files:
            if not name.endswith(".java") or name.endswith(RAW_DDL_EXEMPT):
                continue
            path = os.path.join(current, name)
            with open(path, encoding="utf-8") as handle:
                for lineno, line in enumerate(handle, 1):
                    trimmed = line.strip()
                    # 注释里记录方言语法参考，不算业务层执行
                    if trimmed.startswith("//") or trimmed.startswith("*"):
                        continue
                    for token in RAW_DDL_TOKENS:
                        if token in line:
                            hits.append({
                                "file": os.path.relpath(path, ROOT).replace("\\", "/"),
                                "line": lineno,
                                "token": token,
                                "text": trimmed,
                            })
                            break
    return hits


def show_snippets(targets, context=26):
    """按 `client:line,line` 打印方法片段，便于人工核对缺口。"""
    for target in targets:
        client, _, lines = target.partition(":")
        line_no = [int(item) for item in lines.split(",") if item.strip().isdigit()]
        match = [item for item in CLIENTS if item[1] == client or item[0] == client]
        if not match:
            print(f"!! 未知客户端: {client}")
            continue
        pkg, cls = match[0]
        path = os.path.join(CLIENT_ROOT, pkg, cls + ".java")
        with open(path, encoding="utf-8") as handle:
            source = handle.read().splitlines()
        print(f"\n######## {cls}")
        for start in line_no:
            print(f"\n----- line {start} -----")
            for index in range(start - 1, min(start + context, len(source))):
                print(f"{index + 1:>5} {source[index]}")


def main():
    parser = argparse.ArgumentParser(description="DBClient 方言子类审计")
    parser.add_argument("--raw-ddl", action="store_true", help="扫描业务层手写 DDL/DML")
    parser.add_argument("--silent-entries", action="store_true",
                        help="找出契约默认空实现且方言未覆写的入口")
    parser.add_argument("--json", action="store_true", help="输出 JSON")
    parser.add_argument("--show", nargs="*", default=None,
                        help="打印方法片段，格式 client:line,line（如 mariadb:710,1340）")
    parser.add_argument("--all", action="store_true", help="参数入口模式下列出全部入口，不只列缺口")
    args = parser.parse_args()

    if args.show:
        show_snippets(args.show)
        return 0

    if args.silent_entries:
        rows = analyze_silent_entries()
        if args.json:
            print(json.dumps(rows, ensure_ascii=False, indent=2))
        else:
            current = None
            for row in rows:
                if row["client"] != current:
                    current = row["client"]
                    print(f"\n## {current}")
                print(f"  {row['method']}({row['params']})")
            print(f"\n契约默认空实现但未覆写 {len(rows)} 处（含方言本身不支持的能力，需人工分诊）"
                  if rows else "\n所有方言都覆写了空实现契约方法")
        # 报告型检查：方言不支持某能力属正常差异，因此不参与失败判定
        return 0

    if args.raw_ddl:
        hits = scan_raw_ddl()
        if args.json:
            print(json.dumps(hits, ensure_ascii=False, indent=2))
        else:
            for hit in hits:
                print(f"{hit['file']}:{hit['line']}  {hit['text']}")
            print(f"\n裸 SQL 命中 {len(hits)} 处"
                  if hits else "\n未发现业务层手写结构变更 SQL")
        return 1 if hits else 0

    rows = analyze_param_entries()
    missing = [row for row in rows if row["missing"]]
    # 转调型：方法体只有 return this.xxx(param)，收窄逻辑在被调方法里，需要人工确认而非直接判定缺陷
    delegated = [row for row in missing if row["delegated"]]
    gaps = [row for row in missing if not row["delegated"]]
    if args.json:
        print(json.dumps({"total": len(rows), "gaps": gaps, "review": delegated},
                         ensure_ascii=False, indent=2))
        return 1 if gaps else 0

    header = f"{'client':26} {'line':>5} {'param':24} missing"
    if args.all:
        print(header)
        for row in rows:
            print(f"{row['client']:26} {row['line']:>5} {row['param']:24} "
                  f"{','.join(row['missing'])}")
    if gaps:
        print("\n## 缺口（方法体未使用收窄字段）")
        print(header)
        for row in gaps:
            print(f"{row['client']:26} {row['line']:>5} {row['param']:24} "
                  f"{','.join(row['missing'])}")
    if delegated:
        print("\n## 待人工确认（仅转调，收窄逻辑在被调方法）")
        print(header)
        for row in delegated:
            print(f"{row['client']:26} {row['line']:>5} {row['param']:24} "
                  f"{','.join(row['missing'])}")
    print(f"\n参数入口 {len(rows)} 个；缺口 {len(gaps)} 个；待确认 {len(delegated)} 个")
    return 1 if gaps else 0


if __name__ == "__main__":
    sys.exit(main())
