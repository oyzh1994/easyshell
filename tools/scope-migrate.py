#!/usr/bin/env python3
"""把客户端的作用域方法改写为「库 + 模式」双入参实现，并保留单入参委托。"""
import re
import sys


def find_method(text, name, arity):
    """按方法名与参数个数定位方法，返回 (start, end, param_text, body_start, body_end, has_override)。"""
    pattern = re.compile(r'\n(?:[ \t]*@Override\s*\n)?[ \t]*public\s+[^;{}()]+?\b' + re.escape(name) + r'\s*\(')
    for m in pattern.finditer(text):
        # 解析参数括号
        i = text.index('(', m.start())
        depth = 0
        j = i
        while j < len(text):
            c = text[j]
            if c == '(':
                depth += 1
            elif c == ')':
                depth -= 1
                if depth == 0:
                    break
            j += 1
        params = text[i + 1:j]
        count = 0
        if params.strip():
            depth2 = 0
            count = 1
            for c in params:
                if c in '(<':
                    depth2 += 1
                elif c in ')>':
                    depth2 -= 1
                elif c == ',' and depth2 == 0:
                    count += 1
        if count != arity:
            continue
        # 首参必须是 String（避免同名参数类的重载被误改）
        first = params.split(',')[0].strip()
        if not first.startswith('String '):
            continue
        # 找方法体
        k = text.index('{', j)
        depth = 0
        e = k
        while e < len(text):
            if text[e] == '{':
                depth += 1
            elif text[e] == '}':
                depth -= 1
                if depth == 0:
                    break
            e += 1
        # 注释起始位置
        start = m.start() + 1
        override = '@Override' in text[m.start():m.start() + 20]
        return start, e + 1, params, k, e, override
    return None


def convert(text, name, arity, scope_param, level):
    """把单作用域方法改造成双入参方法，并在其后追加单入参委托。"""
    found = find_method(text, name, arity)
    if not found:
        print(f'  !! 未找到 {name}/{arity}')
        return text
    start, end, params, body_start, body_end, override = found
    block = text[start:end]

    # 定位紧邻的 javadoc
    doc_start = None
    head = text[:start].rstrip()
    if head.endswith('*/'):
        doc_end = len(head)
        doc_begin = head.rfind('/**')
        if doc_begin != -1:
            doc_start = doc_begin
    doc = text[doc_start:doc_end] if doc_start is not None else ''

    if f'String {scope_param}' not in params:
        print(f'  ?? {name}/{arity} 参数不含 String {scope_param}: {params}')
        return text

    # 1. 替换签名中的首个作用域参数
    old_sig = f'String {scope_param}'
    idx = block.index(old_sig)
    new_block = block[:idx] + f'String database, String schema' + block[idx + len(old_sig):]

    # 2. 去掉 @Override（改造后签名已变化）
    new_block = re.sub(r'^\s*@Override\s*\n', '', new_block, count=1)

    # 3. 方法体首行注入作用域归一
    b = new_block.index('{')
    if scope_param == 'schema':
        inject = '\n        schema = this.scopeOf(database, schema);'
    else:
        inject = f'\n        String {scope_param} = this.scopeOf(database, schema);'
    new_block = new_block[:b + 1] + inject + new_block[b + 1:]

    # 4. 连接获取改为方言驱动的统一入口
    new_block = new_block.replace(
        f'this.getConnManager().connection({scope_param})',
        'this.connection(database, schema)')

    # 5. 双入参 javadoc：把单作用域参数说明拆成库与模式两行
    new_doc = ''
    if doc:
        new_doc = re.sub(r'\*\s*@param\s+' + re.escape(scope_param) + r'\s+([^\n]*)',
                         lambda m: '* @param database 库名称\n     * @param schema   模式名称',
                         doc)

    # 6. 构造单入参委托（保持原签名，调用双入参）
    delegate = build_delegate(name, params, block, scope_param, level, doc)

    if doc_start is not None:
        text = text[:doc_start] + new_doc + text[doc_end:]
        start += len(new_doc) - len(doc)
        end += len(new_doc) - len(doc)
        block = text[start:end]
        new_block = new_block  # 已在上面构造

    return text[:start] + new_block + delegate + text[end:]


def build_delegate(name, params, block, scope_param, level, doc=''):
    """生成单作用域委托方法。"""
    # 返回类型
    sig_start = block.index('public')
    sig = block[sig_start:block.index('{')]
    ret_type = sig[len('public'):sig.index(name)].strip()
    throws = ''
    if ' throws ' in sig:
        throws = ' ' + sig[sig.index(' throws '):].strip()

    # 参数名列表
    names = []
    for p in split_params(params):
        names.append(p.strip().split()[-1])
    args = ', '.join(names)

    # 双入参调用实参：首个作用域参数换算成 (database, schema)
    mapped = f'{names[0]}, null' if level == 'DATABASE' else f'null, {names[0]}'
    new_args = mapped + (f', {", ".join(names[1:])}' if len(names) > 1 else '')
    delegate_doc = ''
    if doc:
        delegate_doc = doc.replace('/**', '/**\n     * 单作用域入口，按方言归属到库或模式。', 1) + '\n    '
    return (f'\n\n'
            f'    {delegate_doc}public {ret_type} {name}({params}){throws} {{\n'
            f'        return this.{name}({new_args});\n'
            f'    }}\n')


def split_params(params):
    out, depth, cur = [], 0, ''
    for c in params:
        if c in '(<':
            depth += 1
        elif c in ')>':
            depth -= 1
        if c == ',' and depth == 0:
            out.append(cur)
            cur = ''
        else:
            cur += c
    if cur.strip():
        out.append(cur)
    return out


def main():
    path = sys.argv[1]
    specs = sys.argv[2:]
    text = open(path).read()
    for spec in specs:
        name, arity, scope, level = spec.split(':')
        text = convert(text, name, int(arity), scope, level)
    open(path, 'w').write(text)
    print('done', path)


if __name__ == '__main__':
    main()
