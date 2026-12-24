import re
import collections
c = collections.Counter()
for ln in open('tools/diag/vclass.out', encoding='utf-8', errors='ignore'):
    m = re.match(r'\[([\d.]+)s\]\[info\]\[class,load\] (\S+) source: (\S+)', ln)
    if not m:
        continue
    name = m.group(2)
    if name.startswith('com.sun.javafx') or name.startswith('javafx.'):
        parts = name.split('.')
        key = '.'.join(parts[:4])
        c[key] += 1
for k, v in c.most_common(40):
    print(f'{v:4d} {k}')
