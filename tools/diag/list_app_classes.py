import re
names = []
for ln in open('tools/diag/vclass.out', encoding='utf-8', errors='ignore'):
    m = re.match(r'\[([\d.]+)s\]\[info\]\[class,load\] (\S+) source: (\S+)', ln)
    if m and m.group(2).startswith('cn.oyzh.easyshell'):
        names.append((float(m.group(1)), m.group(2)))
for t, n in names:
    print(f'{t:5.2f} {n}')
