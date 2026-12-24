import re
import collections

lines = open('tools/diag/vclass.out', encoding='utf-8', errors='ignore').read().splitlines()
pk = collections.Counter()
names = []
last_t = 0.0
for ln in lines:
    m = re.match(r'\[([\d.]+)s\]\[info\]\[class,load\] (\S+) source: (\S+)', ln)
    if not m:
        continue
    t = float(m.group(1))
    name = m.group(2)
    src = m.group(3)
    last_t = t
    names.append((t, name, src))
    parts = name.split('.')
    p = '.'.join(parts[:3])
    pk[p] += 1

print('total', len(names), 'last_t', last_t)
for k, v in pk.most_common(25):
    print(f'{v:5d} {k}')

print('--- cn.oyzh by 4 seg ---')
c = collections.Counter()
for t, name, src in names:
    if name.startswith('cn.oyzh.'):
        parts = name.split('.')
        c['.'.join(parts[:4])] += 1
for k, v in c.most_common(30):
    print(f'{v:5d} {k}')

print('--- classes loaded after 3.0s ---')
late = [n for t, n, s in names if t > 3.0]
print('late count', len(late))
for n in late[:80]:
    print(' ', n)
