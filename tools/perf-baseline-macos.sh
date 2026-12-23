#!/usr/bin/env bash
# EasyShell startup performance baseline sampler (macOS)
# Usage:
#   ./tools/perf-baseline-macos.sh \
#       --app '/tmp/easyshell-perf/EasyShell.app' \
#       --jcmd "$(/usr/libexec/java_home -v 27)/bin/jcmd" \
#       --seconds 30 \
#       --out './tools/perf-baseline-macos.md'
#
# Target: the macOS jpackage launcher process itself, which IS the Java process
# (unlike Windows, where the launcher spawns a separate Java child).
# Metrics via libproc (no setuid ps required):
#   Footprint_MB = phys_footprint (Activity Monitor "Memory" column, main metric,
#                  closest equivalent of Windows Task Manager PWS)
#   RSS_MB       = proc_taskinfo.pti_resident_size (approx. Windows WS)
#   VSZ_MB       = proc_taskinfo.pti_virtual_size
#   Threads/CPU  = proc_taskinfo.pti_threadnum / total_user + total_system
# JVM metrics (every 5 seconds, also at sec 1) via external jcmd:
#   GC.heap_info / VM.metaspace (packaged runtime does not ship jcmd).

set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
APP="/tmp/easyshell-perf/EasyShell.app"
JCMD="$(/usr/libexec/java_home -v 27 2>/dev/null || true)/bin/jcmd"
SECONDS_SAMPLE=30
OUT_MD="$ROOT/tools/perf-baseline-macos.md"
VM_ARGS="$ROOT/resource/vmArgs.macos.txt"

while [[ $# -gt 0 ]]; do
    case "$1" in
        --app) APP="$2"; shift 2 ;;
        --jcmd) JCMD="$2"; shift 2 ;;
        --seconds) SECONDS_SAMPLE="$2"; shift 2 ;;
        --out) OUT_MD="$2"; shift 2 ;;
        --vm-args) VM_ARGS="$2"; shift 2 ;;
        *) echo "Unknown option: $1" >&2; exit 2 ;;
    esac
done

if [[ ! -x "$JCMD" ]]; then
    echo "jcmd not found: $JCMD" >&2
    exit 1
fi
if [[ ! -d "$APP" ]]; then
    echo "app not found: $APP" >&2
    exit 1
fi

APP_BIN="$APP/Contents/MacOS/EasyShell"
CFG="$APP/Contents/app/EasyShell.cfg"

exec python3 - "$APP_BIN" "$CFG" "$JCMD" "$SECONDS_SAMPLE" "$OUT_MD" "$VM_ARGS" <<'PY'
import ctypes
import os
import re
import struct
import subprocess
import sys
import tempfile
import time

app_bin, cfg_path, jcmd, seconds_s, out_md, vm_args = sys.argv[1:7]
seconds_s = int(seconds_s)
MB = 1048576.0

lib = ctypes.CDLL('/usr/lib/libproc.dylib')
lib.proc_listallpids.argtypes = [ctypes.c_void_p, ctypes.c_int]
lib.proc_pidpath.argtypes = [ctypes.c_int, ctypes.c_char_p, ctypes.c_uint32]
lib.proc_pidinfo.argtypes = [ctypes.c_int, ctypes.c_int, ctypes.c_uint64,
                             ctypes.c_void_p, ctypes.c_int]
lib.proc_pid_rusage.argtypes = [ctypes.c_int, ctypes.c_int, ctypes.c_void_p]

PROC_PIDTASKINFO = 4
RUSAGE_INFO_V4 = 4


class ProcTaskInfo(ctypes.Structure):
    _fields_ = [
        ('pti_virtual_size', ctypes.c_uint64),
        ('pti_resident_size', ctypes.c_uint64),
        ('pti_total_user', ctypes.c_uint64),
        ('pti_total_system', ctypes.c_uint64),
        ('pti_threads_user', ctypes.c_uint64),
        ('pti_threads_system', ctypes.c_uint64),
        ('pti_policy', ctypes.c_int32),
        ('pti_faults', ctypes.c_int32),
        ('pti_pageins', ctypes.c_int32),
        ('pti_cow_faults', ctypes.c_int32),
        ('pti_messages_sent', ctypes.c_int32),
        ('pti_messages_received', ctypes.c_int32),
        ('pti_syscalls_mach', ctypes.c_int32),
        ('pti_syscalls_unix', ctypes.c_int32),
        ('pti_csw', ctypes.c_int32),
        ('pti_threadnum', ctypes.c_int32),
        ('pti_numrunning', ctypes.c_int32),
        ('pti_priority', ctypes.c_int32),
    ]


def find_app_pids():
    total = lib.proc_listallpids(None, 0)
    pids = (ctypes.c_int * (total + 32))()
    n = lib.proc_listallpids(pids, ctypes.sizeof(pids))
    buf = ctypes.create_string_buffer(4096)
    found = []
    for i in range(n):
        pid = pids[i]
        r = lib.proc_pidpath(pid, buf, 4096)
        if r > 0 and buf.raw[:r].decode('utf-8', 'replace') == os.path.realpath(app_bin):
            found.append(pid)
    return found


def os_metrics(pid):
    info = ProcTaskInfo()
    r = lib.proc_pidinfo(pid, PROC_PIDTASKINFO, 0, ctypes.byref(info), ctypes.sizeof(info))
    if r <= 0:
        return None
    buf = ctypes.create_string_buffer(512)
    r2 = lib.proc_pid_rusage(pid, RUSAGE_INFO_V4, buf)
    footprint = info.pti_resident_size
    if r2 == 0:
        # rusage_info_v4: 16-byte uuid then 9 uint64 fields, phys_footprint is #7
        vals = struct.unpack_from('<9Q', buf.raw, 16)
        footprint = vals[7]
    cpu = (info.pti_total_user + info.pti_total_system) / 1e9
    return {
        'footprint': round(footprint / MB, 2),
        'rss': round(info.pti_resident_size / MB, 2),
        'vsz': round(info.pti_virtual_size / MB, 2),
        'threads': info.pti_threadnum,
        'cpu': round(cpu, 2),
    }


def jcmd_out(pid, cmd):
    try:
        r = subprocess.run([jcmd, str(pid), cmd], capture_output=True, text=True, timeout=5)
        return r.stdout if r.returncode == 0 else ''
    except (OSError, subprocess.SubprocessError):
        return ''


def jvm_metrics(pid):
    heap = jcmd_out(pid, 'GC.heap_info')
    meta = jcmd_out(pid, 'VM.metaspace')
    heap_used = heap_cap = ''
    # G1GC: "garbage-first heap   total reserved ..., committed 50176K, used 35000K"
    m = re.search(r'committed (\d+)K,\s+used (\d+)K', heap)
    if m:
        heap_cap = str(round(int(m.group(1)) / 1024))
        heap_used = str(round(int(m.group(2)) / 1024))
    else:
        # ZGC: "used 126M, capacity 210M"
        m = re.search(r'used (\d+)M,\s+capacity (\d+)M', heap)
        if m:
            heap_used, heap_cap = m.group(1), m.group(2)
    meta_used = classes = ''
    m = re.search(r'Metaspace\s+used (\d+)K', meta)
    if m:
        meta_used = str(round(int(m.group(1)) / 1024, 2))
    m = re.search(r'(\d+) classes:', meta)
    if m:
        classes = m.group(1)
    return heap_used, heap_cap, meta_used, classes


def verify_vm_args():
    if not os.path.isfile(cfg_path) or not os.path.isfile(vm_args):
        return
    expected = set()
    with open(vm_args, encoding='latin-1') as fh:
        for line in fh:
            line = line.strip()
            if line and not line.startswith('#') and line != '-XX:+PrintFlagsFinal':
                expected.add(line)
    actual = set()
    with open(cfg_path, encoding='latin-1') as fh:
        for line in fh:
            line = line.strip()
            if line.startswith('java-options='):
                opt = line[len('java-options='):]
                if '$APPDIR' not in opt and 'jpackage.app-version' not in opt:
                    # packaged cfg always uses app.env=prod; vmArgs.macos.txt is for dev
                    opt = opt.replace('-Dapp.env=prod', '-Dapp.env=dev')
                    actual.add(opt)
    if expected != actual:
        print('[WARN] EasyShell.cfg differs from resource/vmArgs.macos.txt')
        print('  only in vmArgs.macos.txt:', sorted(expected - actual))
        print('  only in EasyShell.cfg   :', sorted(actual - expected))
    else:
        print('[OK] EasyShell.cfg matches resource/vmArgs.macos.txt (prod variant)')


def main():
    leftover = find_app_pids()
    if leftover:
        raise RuntimeError('EasyShell already running (PID: %s). Close it before sampling.' % leftover)
    verify_vm_args()

    log_fd, log_path = tempfile.mkstemp(prefix='easyshell-perf-', suffix='.log')
    log = os.fdopen(log_fd, 'wb')
    proc = subprocess.Popen([app_bin], stdout=log, stderr=subprocess.STDOUT)
    pid = proc.pid
    print('launched pid=%d app=%s' % (pid, app_bin))

    try:
        ready = False
        for _ in range(100):
            time.sleep(0.1)
            if proc.poll() is not None:
                raise RuntimeError('App exited early (rc=%s). Log: %s' % (proc.returncode, log_path))
            try:
                listed = subprocess.run([jcmd, '-l'], capture_output=True, text=True, timeout=5).stdout
            except (OSError, subprocess.SubprocessError):
                listed = ''
            if any(line.startswith(str(pid) + ' ') and 'easyshell' in line.lower()
                   for line in listed.splitlines()):
                ready = True
                break
        if not ready:
            # jcmd may attach slightly later; continue anyway and report if metrics stay empty
            print('[WARN] jcmd not ready after 10s; sampling anyway')

        header = '| sec | Footprint_MB | RSS_MB | VSZ_MB | Threads | CPU_s | HeapUsed_MB | HeapCap_MB | Metaspace_MB | Classes |'
        sep = '|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|'
        with open(out_md, 'w', encoding='utf-8') as out:
            out.write(header + '\n' + sep + '\n')
        print(header)
        print(sep)

        footprints = []
        for sec in range(1, seconds_s + 1):
            time.sleep(1)
            if proc.poll() is not None:
                raise RuntimeError('App exited at sec=%d (rc=%s)' % (sec, proc.returncode))
            m = os_metrics(pid)
            if m is None:
                raise RuntimeError('Failed to read os metrics for pid=%d' % pid)
            footprints.append(m['footprint'])
            if sec == 1 or sec % 5 == 0:
                hu, hc, meta, classes = jvm_metrics(pid)
            else:
                hu = hc = meta = classes = ''
            line = ('| %d | %s | %s | %s | %d | %s | %s | %s | %s | %s |'
                    % (sec, m['footprint'], m['rss'], m['vsz'], m['threads'],
                       m['cpu'], hu, hc, meta, classes))
            with open(out_md, 'a', encoding='utf-8') as out:
                out.write(line + '\n')
            print(line)
    finally:
        proc.terminate()
        try:
            proc.wait(timeout=3)
        except subprocess.TimeoutExpired:
            proc.kill()
            proc.wait(timeout=3)
        log.close()
        try:
            os.remove(log_path)
        except OSError:
            pass

    stable = footprints[5:] if len(footprints) > 5 else footprints
    print('SUMMARY peak=%.2f MB stable_avg=%.2f MB last=%.2f MB out=%s'
          % (max(footprints), sum(stable) / len(stable), footprints[-1], out_md))


if __name__ == '__main__':
    main()
PY
