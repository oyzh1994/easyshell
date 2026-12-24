import re
import collections
names = []
for ln in open('tools/diag/vclass.out', encoding='utf-8', errors='ignore'):
    m = re.match(r'\[([\d.]+)s\]\[info\]\[class,load\] (\S+) source: (\S+)', ln)
    if m:
        names.append((float(m.group(1)), m.group(2)))
buckets = collections.Counter()
for t, n in names:
    buckets[round(t * 10) / 10] += 1
for k in sorted(buckets):
    if buckets[k] >= 30:
        print(f'{k:5.1f}s {buckets[k]:4d}')
print('--- around biggest bursts, classes with cn.oyzh ---')
for t, n in names:
    if 1.42 <= t <= 1.47 and n.startswith('cn.oyzh'):
        print(f'{t:5.2f} {n}')
