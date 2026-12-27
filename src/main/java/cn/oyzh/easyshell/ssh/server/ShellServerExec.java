package cn.oyzh.easyshell.ssh.server;

import java.util.Locale;

import cn.oyzh.common.date.DateHelper;
import cn.oyzh.common.file.FileNameUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.DownLatch;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.common.util.RegexUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.file.ShellFileUtil;
import cn.oyzh.easyshell.ssh.ShellBaseSSHClient;
import cn.oyzh.easyshell.ssh.ShellSSHUtil;
import cn.oyzh.easyshell.util.ShellUtil;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

/**
 * 服务器执行器，用于获取服务器信息与执行文件操作
 *
 * @author oyzh
 * @since 2025-03-15
 */
public class ShellServerExec implements AutoCloseable {

    /**
     * shell客户端
     */
    private volatile ShellBaseSSHClient client;

    /**
     * 服务器磁盘对象
     */
    private ShellServerDisk disk;

    /**
     * 服务器网络对象
     */
    private ShellServerNetwork network;

    /**
     * wmic命令可用
     */
    private boolean wmicUsable = true;

    /**
     * 获取ssh客户端
     *
     * @return ssh客户端
     */
    public ShellBaseSSHClient getClient() {
        return client;
    }

    /**
     * 构造服务器执行器
     *
     * @param client ssh客户端
     */
    public ShellServerExec(ShellBaseSSHClient client) {
        this.client = client;
        this.disk = new ShellServerDisk();
        this.network = new ShellServerNetwork();
    }

    /**
     * 获取服务信息
     *
     * @return 服务信息
     */
    public ShellServerInfo info() {
        ShellServerInfo info = new ShellServerInfo();
        DownLatch latch = DownLatch.of(8);
        ThreadUtil.startVirtual(() -> {
            try {
                String arch = this.arch();
                info.setArch(arch);
            } finally {
                latch.countDown();
            }
        });
        ThreadUtil.startVirtual(() -> {
            try {
                String uname = this.uname();
                info.setUname(uname);
            } finally {
                latch.countDown();
            }
        });
        ThreadUtil.startVirtual(() -> {
            try {
                String ulimit = this.ulimit();
                info.setUlimit(ulimit);
            } finally {
                latch.countDown();
            }
        });
        ThreadUtil.startVirtual(() -> {
            try {
                String uptime = this.uptime();
                info.setUptime(uptime);
            } finally {
                latch.countDown();
            }
        });
        ThreadUtil.startVirtual(() -> {
            try {
                String locale = this.locale();
                info.setLocale(locale);
            } finally {
                latch.countDown();
            }
        });
        ThreadUtil.startVirtual(() -> {
            try {
                String timezone = this.timezone();
                info.setTimezone(timezone);
            } finally {
                latch.countDown();
            }
        });
        ThreadUtil.startVirtual(() -> {
            try {
                double totalMemory = this.totalMemory();
                info.setTotalMemory(totalMemory);
            } finally {
                latch.countDown();
            }
        });
        ThreadUtil.startVirtual(() -> {
            try {
                String shellName = this.client.getShellName();
                info.setShellName(shellName);
            } finally {
                latch.countDown();
            }
        });
        latch.await();
        return info;
    }

    //    public ShellServerMonitor monitor() {
    //        ShellServerMonitor monitor = this.monitorSimple();
    //        String arch = this.arch();
    //        String uname = this.uname();
    //        String ulimit = this.ulimit();
    //        String uptime = this.uptime();
    //        double totalMemory = this.totalMemory();
    //        monitor.setArch(arch);
    //        monitor.setUname(uname);
    //        monitor.setUlimit(ulimit);
    //        monitor.setUptime(uptime);
    //        monitor.setTotalMemory(totalMemory);
    //        return monitor;
    //    }

    /**
     * 上一次缓存时间
     */
    private long lastMonitorTime;

    /**
     * 缓存记录
     */
    private ShellServerMonitor lastMonitor;

    /**
     * 获取服务监控信息
     * <p>
     * 此方法很消耗资源和通道，调用方应优先复用缓存，并尽量同步执行。
     *
     * @param async 异步执行
     * @return 服务监控信息
     */
    public synchronized ShellServerMonitor monitor(boolean async) {
        if (this.client == null) {
            return new ShellServerMonitor();
        }
        // 如果缓存的记录在指定时间内，则返回缓存记录
        if (this.lastMonitor != null && System.currentTimeMillis() - this.lastMonitorTime < 3000) {
            return this.lastMonitor;
        }
        if (!async && this.syncEexcuting.get()) {
            return this.lastMonitor;
        }
        if (async && this.asyncEexcuting.get()) {
            return this.lastMonitor;
        }
        ShellServerMonitor monitor = async ? this.monitorAsync() : this.monitorSync();
        this.lastMonitor = monitor;
        this.lastMonitorTime = System.currentTimeMillis();
        return monitor;
    }

    private final AtomicBoolean asyncEexcuting = new AtomicBoolean();

    /**
     * 获取服务监控信息，异步
     *
     * @return 服务监控信息
     */
    private ShellServerMonitor monitorAsync() {
        if (this.client == null) {
            return null;
        }
        this.asyncEexcuting.set(true);
        try {
            ShellServerMonitor monitor = new ShellServerMonitor();
            DownLatch latch = DownLatch.of(4);
            ThreadUtil.start(() -> {
                if (this.client != null) {
                    try {
                        double cpuUsage = this.cpuUsage();
                        monitor.setCpuUsage(cpuUsage);
                    } finally {
                        latch.countDown();
                    }
                }
            });

            ThreadUtil.start(() -> {
                if (this.client != null) {
                    try {
                        double memoryUsage = this.memoryUsage();
                        monitor.setMemoryUsage(memoryUsage);
                    } finally {
                        latch.countDown();
                    }
                }
            });

            ThreadUtil.start(() -> {
                if (this.client != null) {
                    try {
                        double[] data = this.disk();
                        if (this.client.isUnix() || this.client.isWindows()) {
                            monitor.setDiskReadSpeed(data[0]);
                            monitor.setDiskWriteSpeed(data[1]);
                        } else {
                            double[] speed = this.disk.calcSpeed(data);
                            monitor.setDiskReadSpeed(speed[0]);
                            monitor.setDiskWriteSpeed(speed[1]);
                        }
                    } finally {
                        latch.countDown();
                    }
                }
            });

            ThreadUtil.start(() -> {
                if (this.client != null) {
                    try {
                        double[] data = this.network();
                        if (this.client.isWindows()) {
                            monitor.setNetworkSendSpeed(data[0]);
                            monitor.setNetworkReceiveSpeed(data[1]);
                        } else {
                            double[] speed = this.network.calcSpeed(data);
                            monitor.setNetworkSendSpeed(speed[0]);
                            monitor.setNetworkReceiveSpeed(speed[1]);
                        }
                    } finally {
                        latch.countDown();
                    }
                }
            });

            latch.await();
            return monitor;
        } finally {
            this.asyncEexcuting.set(false);
        }
    }

    private final AtomicBoolean syncEexcuting = new AtomicBoolean();

    /**
     * 获取服务监控信息，同步
     *
     * @return 服务监控信息
     */
    private ShellServerMonitor monitorSync() {
        if (this.client == null) {
            return null;
        }
        this.syncEexcuting.set(true);
        try {
            ShellServerMonitor monitor = new ShellServerMonitor();
            double cpuUsage = this.cpuUsage();
            monitor.setCpuUsage(cpuUsage);
            double memoryUsage = this.memoryUsage();
            monitor.setMemoryUsage(memoryUsage);
            double[] data = this.disk();
            if (this.client.isUnix() || this.client.isWindows()) {
                monitor.setDiskReadSpeed(data[0]);
                monitor.setDiskWriteSpeed(data[1]);
            } else {
                double[] speed = this.disk.calcSpeed(data);
                monitor.setDiskReadSpeed(speed[0]);
                monitor.setDiskWriteSpeed(speed[1]);
            }
            double[] data1 = this.network();
            if (this.client.isWindows()) {
                monitor.setNetworkSendSpeed(data1[0]);
                monitor.setNetworkReceiveSpeed(data1[1]);
            } else {
                double[] speed = this.network.calcSpeed(data1);
                monitor.setNetworkSendSpeed(speed[0]);
                monitor.setNetworkReceiveSpeed(speed[1]);
            }
            return monitor;
        } finally {
            this.syncEexcuting.set(false);
        }
    }

    /**
     * 获取cpu使用率
     *
     * @return cpu使用率
     */
    public double cpuUsage() {
        if (this.client != null) {
            try {
                if (this.client.isMacos()) {
                    String cpuUsage = this.client.exec("top -l 1 -s 0 | sed -n '4p'");
                    cpuUsage = cpuUsage.substring(cpuUsage.lastIndexOf(",") + 1, cpuUsage.lastIndexOf("%")).trim();
                    return 100 - Double.parseDouble(cpuUsage);
                }
                if (this.client.isWindows()) {
                    String cpuUsage = !this.wmicUsable ? "" : this.client.execWindows("wmic cpu get loadpercentage");
                    if (StringUtil.isNotBlank(cpuUsage) && !ShellUtil.isWindowsCommandNotFound(cpuUsage, "wmic")) {
                        cpuUsage = ShellUtil.getWindowsCommandResult(cpuUsage);
                    } else {
                        this.wmicUsable = false;
                        // wmic不可用时，使用powershell替代
                        cpuUsage = this.client.execWindows("powershell -NoProfile -c \"(Get-CimInstance Win32_Processor | Measure-Object -Property LoadPercentage -Average).Average\"");
                    }
                    if (StringUtil.isBlank(cpuUsage) || ShellUtil.isWindowsCommandNotFound(cpuUsage, "powershell")) {
                        return -1;
                    }
                    return Double.parseDouble(cpuUsage.trim());
                }
                if (this.client.isOpenBSD()) {
                    return this.openBsdCpuUsage();
                }
                if (this.client.isUnix()) {
                    String cpuUsage = this.client.exec("vmstat 1 2 | tail -1 | awk '{print $15\"=\"$19}'\n");
                    String[] arr = cpuUsage.split("=");
                    double usage;
                    if (arr.length == 2) {
                        String val1 = arr[0];
                        String val2 = arr[1];
                        // 较新版本
                        if (RegexUtil.isNumber(val2) || RegexUtil.isDecimal(val2)) {
                            usage = 100 - Double.parseDouble(val2);
                        } else {// 早期版本
                            usage = 100 - Double.parseDouble(val1);
                        }
                    } else {
                        usage = 100 - Double.parseDouble(arr[0]);
                    }
                    if (usage < 0 || usage > 100) {
                        return -1;
                    }
                    return usage;
                }
                String cpuUsage = this.client.exec("top -bn1 | grep \"Cpu(s)\" | awk '{print $2 + $4}'");
                if (StringUtil.isBlank(cpuUsage)) {
                    cpuUsage = this.client.exec("ps -aux | awk '{sum+=$3} END {print sum}'");
                }
                if (StringUtil.isNotBlank(cpuUsage)) {
                    return Double.parseDouble(cpuUsage);
                }
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
        return -1;
    }

    /**
     * 获取内存使用率
     *
     * @return 内存使用率
     */
    public double memoryUsage() {
        if (this.client == null) {
            return -1;
        }
        try {
            if (this.client.isMacos()) {
                String output = this.client.exec("vm_stat | awk '/Pages active/ {active = $3} /Pages inactive/ {inactive = $3} /Pages speculative/ {speculative = $3} /Pages wired down/ {wired = $3} END {total = active + inactive + speculative + wired; used = active + wired; printf \"%.2f%%\\n\", (used / total) * 100}'");
                if (StringUtil.isBlank(output)) {
                    return -1;
                }
                if (output.contains("%")) {
                    output = output.replace("%", "");
                }
                return Double.parseDouble(output);
            }
            if (this.client.isWindows()) {
                long free = -1;
                long total = -1;
                String output = !this.wmicUsable ? "" : this.client.execWindows("wmic OS get FreePhysicalMemory,TotalVisibleMemorySize /value");
                if (StringUtil.isNotBlank(output) && !ShellUtil.isWindowsCommandNotFound(output, "wmic")) {
                    String[] arr = output.split("\n");
                    for (String s : arr) {
                        if (StringUtil.startWithAnyIgnoreCase(s, "FreePhysicalMemory")) {
                            free = Long.parseLong(s.split("=")[1].trim());
                        } else if (StringUtil.startWithAnyIgnoreCase(s, "TotalVisibleMemorySize")) {
                            total = Long.parseLong(s.split("=")[1].trim());
                        }
                        if (free != -1 && total != -1) {
                            break;
                        }
                    }
                } else {
                    this.wmicUsable = false;
                    // wmic不可用时，使用powershell替代
                    output = this.client.execWindows("powershell -NoProfile -c \"Get-CimInstance Win32_OperatingSystem | Select-Object FreePhysicalMemory,TotalVisibleMemorySize | ConvertTo-Csv -NoTypeInformation\"");
                    if (StringUtil.isNotBlank(output) && !ShellUtil.isWindowsCommandNotFound(output, "powershell")) {
                        String[] lines = output.split("\n");
                        if (lines.length > 1) {
                            List<String> cols = ShellUtil.splitWindowsCommandResult(lines[1].trim());
                            if (cols.size() >= 2) {
                                free = Long.parseLong(cols.get(0));
                                total = Long.parseLong(cols.get(1));
                            }
                        }
                    }
                }
                if (free == -1 || total == -1) {
                    return -1;
                }
                return (total - free) * 1D / total * 100D;
            }
            if (this.client.isOpenBSD()) {
                return this.openBsdMemoryUsage();
            }
            if (this.client.isUnix()) {
                //                String output = this.client.exec("top -b -n 1 | awk '/Mem:/ {printf \"%.2f%%\\n\", ($3 / $2) * 100}'");
                //                if (StringUtil.isBlank(output)) {
                //                    return -1;
                //                }
                //                if (output.contains("%")) {
                //                    output = output.replace("%", "");
                //                }
                //                return Double.parseDouble(output);
                String output = this.client.exec("sysctl -n hw.physmem vm.stats.vm.v_free_count");
                if (StringUtil.isBlank(output)) {
                    return -1;
                }
                String[] array = output.lines().toArray(String[]::new);
                Double used = Double.parseDouble(array[1]) * 4096;
                Double total = Double.parseDouble(array[0]);
                return (1 - used / total) * 100;
            }
            String output = this.client.exec("free | awk '/^Mem:/ {printf \"%.2f%%\\n\", $3/$2 * 100.0}'");
            // deepin 等环境下 free | awk 可能返回空，回退解析 free 原始输出
            if (StringUtil.isBlank(output)) {
                output = this.client.exec("free");
                if (StringUtil.isNotBlank(output)) {
                    String[] lines = output.lines().toArray(String[]::new);
                    if (lines.length > 2) {
                        String[] cols = lines[1].split("\\s+");
                        double used = Double.parseDouble(cols[2]);
                        double total = Double.parseDouble(cols[1]);
                        return (used / total) * 100;
                    }
                }
            }
            if (StringUtil.isBlank(output)) {
                return -1;
            }
            if (output.contains("%")) {
                output = output.replace("%", "");
            }
            return Double.parseDouble(output);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return -1;
    }

    /**
     * 获取文件限制
     *
     * @return 文件限制
     */
    public String ulimit() {
        try {
            if (!this.client.isWindows()) {
                String ulimit = this.client.exec("ulimit -n");
                if (StringUtil.isBlank(ulimit)) {
                    return "N/A";
                }
                if (ulimit.endsWith("\n")) {
                    ulimit = ulimit.replace("\n", "");
                }
                return ulimit;
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return "N/A";
    }

    /**
     * 获取系统名称
     *
     * @return 系统名称
     */
    public String uname() {
        try {
            if (this.client.isWindows()) {
                String output = this.client.execWindows("hostname");
                return output == null ? "N/A" : output.trim();
            }
            return this.client.exec("uname -rs");
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return "N/A";
    }

    /**
     * 获取系统架构
     *
     * @return 系统架构
     */
    public String arch() {
        try {
            if (this.client.isWindows()) {
                String output = !this.wmicUsable ? "" : this.client.execWindows("wmic os get osarchitecture");
                if (StringUtil.isNotBlank(output) && !ShellUtil.isWindowsCommandNotFound(output, "wmic")) {
                    String arch = ArrayUtil.indexOf(output.split("\n"), 1);
                    return arch == null ? "N/A" : arch.trim();
                }
                this.wmicUsable = false;
                // wmic不可用时，使用powershell替代
                output = this.client.execWindows("powershell -NoProfile -c \"(Get-CimInstance Win32_OperatingSystem).OSArchitecture\"");
                if (StringUtil.isNotBlank(output) && !ShellUtil.isWindowsCommandNotFound(output, "powershell")) {
                    return output.trim();
                }
                return "N/A";
            }
            return this.client.exec("uname -m");
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return "N/A";
    }

    /**
     * 获取内存大小
     *
     * @return 内存大小
     */
    public long totalMemory() {
        try {
            if (this.client.isMacos()) {
                String totalMemory = this.client.exec("sysctl -n hw.memsize");
                if (StringUtil.isBlank(totalMemory)) {
                    return -1;
                }
                return Long.parseLong(totalMemory) / 1024 / 1024;
            }
            if (this.client.isWindows()) {
                String totalMemory = !this.wmicUsable ? "" : this.client.execWindows("wmic memorychip get capacity");
                if (StringUtil.isNotBlank(totalMemory) && !ShellUtil.isWindowsCommandNotFound(totalMemory, "wmic")) {
                    totalMemory = ArrayUtil.indexOf(totalMemory.split("\n"), 1);
                    if (totalMemory == null) {
                        return -1;
                    }
                    return Long.parseLong(totalMemory.trim()) / 1024 / 1024;
                }
                this.wmicUsable = false;
                // wmic不可用时，使用powershell替代
                totalMemory = this.client.execWindows("powershell -NoProfile -c \"(Get-CimInstance Win32_PhysicalMemory | Measure-Object -Property Capacity -Sum).Sum\"");
                if (StringUtil.isNotBlank(totalMemory) && !ShellUtil.isWindowsCommandNotFound(totalMemory, "powershell")) {
                    return Long.parseLong(totalMemory.trim()) / 1024 / 1024;
                }
                return -1;
            }
            if (this.client.isUnix()) {
                if (this.client.isOpenBSD()) {
                    String totalMemory = this.client.exec("sysctl -n hw.physmem");
                    return StringUtil.isBlank(totalMemory) ? -1 : Long.parseLong(totalMemory.trim()) / 1024 / 1024;
                }
                String totalMemory = this.client.exec("sysctl hw.physmem");
                if (StringUtil.isBlank(totalMemory)) {
                    return -1;
                }
                return Long.parseLong(totalMemory.split(":")[1].trim()) / 1024 / 1024;
            }
            String totalMemory = this.client.exec("cat /proc/meminfo | awk '/MemTotal/ {print int($2/1024)}'");
            if (StringUtil.isBlank(totalMemory)) {
                return -1;
            }
            if (totalMemory.startsWith("\"")) {
                totalMemory = totalMemory.substring(1);
            }
            if (totalMemory.endsWith("\n")) {
                totalMemory = totalMemory.replace("\n", "");
            }
            return Long.parseLong(totalMemory);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return -1;
    }

    /**
     * 获取磁盘读写信息
     *
     * @return 磁盘读写信息
     */
    public double[] disk() {
        if (this.client != null) {
            try {
                if (this.client.isMacos()) {
                    String output = this.client.exec("top -l 1 -s 0 | grep -E '^Disks'");
                    if (StringUtil.isBlank(output)) {
                        return new double[]{-1L, -1L};
                    }
                    String r = output.substring(output.indexOf(":") + 1, output.indexOf("/")).trim();
                    String w = output.substring(output.indexOf(",") + 1, output.lastIndexOf("/")).trim();
                    double read = Double.parseDouble(r);
                    double write = Double.parseDouble(w);
                    return new double[]{read, write};
                }
                if (this.client.isWindows()) {
                    String output = this.client.execWindows("typeperf \"\\PhysicalDisk(*)\\Disk Read Bytes/sec\" \"\\PhysicalDisk(*)\\Disk Write Bytes/sec\" -sc 1");
                    if (StringUtil.isBlank(output)) {
                        return new double[]{-1L, -1L};
                    }
                    String[] arr = output.split("\n");
                    if (arr.length < 3) {
                        return new double[]{-1L, -1L};
                    }
                    output = arr[2].trim();
                    arr = output.split(",");
                    double read = 0;
                    double write = 0;
                    int mid = (arr.length - 1) / 2;
                    for (int i = 1; i < arr.length; i++) {
                        String col = arr[i].trim().substring(1, arr[i].trim().length() - 1);
                        if (i <= mid) {
                            read += Double.parseDouble(col);
                        } else {
                            write += Double.parseDouble(col);
                        }
                    }
                    return new double[]{read / 1024 / 1024, write / 1024 / 1024};
                }
                if (this.client.isOpenBSD()) {
                    return this.openBsdDiskUsage();
                }
                //            if (this.client.isUnix()) {
                //                String output = this.client.exec("iostat -d -x 1 1");
                //                if (StringUtil.isBlank(output)) {
                //                    return new double[]{-1L, -1L};
                //                }
                //                String[] lines = output.split("\n");
                //                double read = 0;
                //                double write = 0;
                //                for (int i = 2; i < lines.length; i++) {
                //                    String line = lines[i];
                //                    String[] cols = line.trim().split("\\s+");
                //                    String readTotal = cols[3];
                //                    String writeTotal = cols[4];
                //                    read += Double.parseDouble(readTotal);
                //                    write += Double.parseDouble(writeTotal);
                //                }
                //                return new double[]{read * 1024, write * 1024};
                //            }
                if (this.client.isUnix()) {
                    String output = this.client.exec("timeout 2.5s gstat");
                    if (StringUtil.isBlank(output)) {
                        return new double[]{-1L, -1L};
                    }
                    String[] lines = output.split("\n");
                    double read = 0;
                    double write = 0;
                    for (int i = 2; i < lines.length; i++) {
                        String line = lines[i];
                        String[] cols = line.trim().split("\\s+");
                        String readTotal = cols[4];
                        String writeTotal = cols[7];
                        read += Double.parseDouble(readTotal);
                        write += Double.parseDouble(writeTotal);
                    }
                    return new double[]{read, write};
                }
                String output = this.client.exec("cat /proc/diskstats");
                if (StringUtil.isBlank(output)) {
                    return new double[]{-1L, -1L};
                }
                String[] lines = output.split("\n");
                double read = 0;
                double write = 0;
                List<String> handleIds = new ArrayList<>();
                for (String line : lines) {
                    String[] cols = line.trim().split("\\s+");
                    String mainId = cols[0];
                    if (handleIds.contains(mainId)) {
                        continue;
                    }
                    String readTotal = cols[5];
                    String writeTotal = cols[9];
                    read += Double.parseDouble(readTotal);
                    write += Double.parseDouble(writeTotal);
                    handleIds.add(mainId);
                }
                return new double[]{read, write};
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
        return new double[]{-1L, -1L};
    }

    /**
     * 获取网络使用情况
     *
     * @return 网络使用情况
     */
    public double[] network() {
        if (this.client == null) {
            return new double[]{-1L, -1L};
        }
        try {
            if (this.client.isMacos()) {
                String output = this.client.exec("top -l 1 -s 0 | grep -E '^Networks'");
                if (StringUtil.isBlank(output)) {
                    return new double[]{-1L, -1L};
                }
                int fIndex = output.indexOf(":");
                String in = output.substring(output.indexOf(":", fIndex + 1) + 1, output.indexOf("/")).trim();
                String out = output.substring(output.indexOf(",") + 1, output.lastIndexOf("/")).trim();
                double send = Double.parseDouble(out);
                double receive = Double.parseDouble(in);
                return new double[]{send, receive};
            }
            if (this.client.isWindows()) {
                String output = this.client.execWindows("typeperf \"\\Network Interface(*)\\Bytes Received/sec\" \"\\Network Interface(*)\\Bytes Sent/sec\" -sc 1");
                if (StringUtil.isBlank(output)) {
                    return new double[]{-1L, -1L};
                }
                String[] arr = output.split("\n");
                if (arr.length < 3) {
                    return new double[]{-1L, -1L};
                }
                output = arr[2].trim();
                arr = output.split(",");
                double send = 0;
                double receive = 0;
                int mid = (arr.length - 1) / 2;
                for (int i = 1; i < arr.length; i++) {
                    String col = arr[i].trim().substring(1, arr[i].trim().length() - 1);
                    if (i <= mid) {
                        receive += Double.parseDouble(col);
                    } else {
                        send += Double.parseDouble(col);
                    }
                }
                return new double[]{send / 1024, receive / 1024};
            }
            if (this.client.isOpenBSD()) {
                return this.openBsdNetworkUsage();
            }
            if (this.client.isUnix()) {
                String output = this.client.exec("netstat -i");
                if (StringUtil.isBlank(output)) {
                    return new double[]{-1L, -1L};
                }
                String[] lines = output.split("\n");
                double send = 0;
                double receive = 0;
                for (int i = 1; i < lines.length; i++) {
                    String line = lines[i];
                    String[] cols = line.split("\\s+");
                    receive += Double.parseDouble(cols[4]);
                    send += Double.parseDouble(cols[7]);
                }
                return new double[]{send, receive};
            }
            String output = this.client.exec("cat /proc/net/dev | grep -vE 'lo|^[ ]*$' | awk -F: '{print $2 \" \" $10}' | awk '{print $1 \" \" $2}'\n");
            if (StringUtil.isBlank(output)) {
                return new double[]{-1L, -1L};
            }
            String[] lines = output.split("\n");
            double send = 0;
            double receive = 0;
            for (String line : lines) {
                if (line.isBlank()) {
                    continue;
                }
                String[] cols = line.split("\\s+");
                receive += Double.parseDouble(cols[0]);
                send += Double.parseDouble(cols[1]);
            }
            return new double[]{send, receive};
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return new double[]{-1L, -1L};
    }

    /**
     * OpenBSD 的 vmstat 列布局与 FreeBSD 不同，直接按列号读取会得到错误结果。
     */
    private double openBsdCpuUsage() {
        String output = this.client.exec("vmstat 1 2");
        if (StringUtil.isBlank(output)) {
            return -1;
        }
        String[] lines = output.lines().filter(line -> !line.isBlank()).toArray(String[]::new);
        int idleIndex = -1;
        for (String line : lines) {
            String[] columns = line.trim().split("\\s+");
            for (int i = 0; i < columns.length; i++) {
                if ("id".equals(columns[i])) {
                    idleIndex = i;
                    break;
                }
            }
            if (idleIndex >= 0) {
                break;
            }
        }
        if (idleIndex < 0) {
            return -1;
        }
        String[] columns = lines[lines.length - 1].trim().split("\\s+");
        if (columns.length <= idleIndex) {
            return -1;
        }
        return 100 - Double.parseDouble(columns[idleIndex]);
    }

    /**
     * 从 OpenBSD 的 vmstat -s 中读取受管页和空闲页，避免使用 FreeBSD 的 sysctl 键。
     */
    private double openBsdMemoryUsage() {
        Long managed = null;
        Long free = null;
        String output = this.client.exec("vmstat -s");
        if (StringUtil.isNotBlank(output)) {
            for (String line : output.lines().toList()) {
                String[] columns = line.trim().split("\\s+", 2);
                if (columns.length != 2) {
                    continue;
                }
                if ("pages managed".equals(columns[1])) {
                    managed = Long.parseLong(columns[0]);
                } else if ("pages free".equals(columns[1])) {
                    free = Long.parseLong(columns[0]);
                }
            }
        }
        if (managed == null || managed <= 0 || free == null) {
            return -1;
        }
        return (managed - free) * 100D / managed;
    }

    /**
     * OpenBSD iostat -d 输出 MB/s 汇总值，无法区分读写方向，读速度使用汇总值。
     */
    private double[] openBsdDiskUsage() {
        String output = this.client.exec("iostat -d");
        if (StringUtil.isBlank(output)) {
            return new double[]{-1L, -1L};
        }
        String last = null;
        for (String line : output.lines().toList()) {
            String value = line.trim();
            if (!value.isEmpty() && Character.isDigit(value.charAt(0))) {
                last = value;
            }
        }
        if (last == null) {
            return new double[]{-1L, -1L};
        }
        String[] columns = last.split("\\s+");
        if (columns.length < 3) {
            return new double[]{-1L, -1L};
        }
        return new double[]{Double.parseDouble(columns[2]), 0};
    }

    /**
     * netstat -ibn 同时输出收发包和字节数，同一网卡的多行需要去重。
     */
    private double[] openBsdNetworkUsage() {
        String output = this.client.exec("netstat -ibn");
        if (StringUtil.isBlank(output)) {
            return new double[]{-1L, -1L};
        }
        Set<String> interfaces = new HashSet<>();
        double send = 0;
        double receive = 0;
        for (String line : output.lines().toList()) {
            String[] columns = line.trim().split("\\s+");
            if (columns.length < 6 || "Name".equals(columns[0]) || !interfaces.add(columns[0])) {
                continue;
            }
            try {
                receive += Double.parseDouble(columns[4]);
                send += Double.parseDouble(columns[5]);
            } catch (NumberFormatException ignored) {
            }
        }
        return interfaces.isEmpty() ? new double[]{-1L, -1L} : new double[]{send, receive};
    }

    /**
     * 获取主机启动时间
     *
     * @return 启动时间
     */
    public String uptime() {
        try {
            if (this.client.isWindows()) {
                String output = !this.wmicUsable ? "" : this.client.execWindows("wmic path Win32_OperatingSystem get LastBootUpTime");
                if (StringUtil.isNotBlank(output) && !ShellUtil.isWindowsCommandNotFound(output, "wmic")) {
                    output = ArrayUtil.indexOf(output.split("\n"), 1);
                } else {
                    this.wmicUsable = false;
                    // wmic不可用时，使用powershell替代
                    output = this.client.execWindows("powershell -NoProfile -c \"(Get-CimInstance Win32_OperatingSystem).LastBootUpTime.ToString('yyyyMMddHHmmss')\"");
                    if (StringUtil.isNotBlank(output) && !ShellUtil.isWindowsCommandNotFound(output, "powershell")) {
                        output = output.trim();
                    } else {
                        output = null;
                    }
                }
                if (StringUtil.isNotBlank(output)) {
                    Date date = new SimpleDateFormat("yyyyMMddHHmmss", Locale.ROOT).parse(output.trim());
                    return "up at " + DateHelper.formatDateTimeSimple(date);
                }
            } else {
                String output = this.client.exec("uptime");
                if (StringUtil.isNotBlank(output)) {
                    output = output.substring(output.indexOf("up"));
                    output = output.substring(0, output.indexOf(","));
                    return output.trim();
                }
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return "N/A";
    }

    /**
     * 移动文件
     *
     * @param src 源文件
     * @param dst 目标文件
     * @return 结果
     */
    public String move(String src, String dst) {
        try {
            if (this.client.isWindowsPosixShellType()) {
                return this.client.exec("mv -f -- " + this.quoteShellArgument(ShellSSHUtil.toWindowsPosixPath(src))
                        + " " + this.quoteShellArgument(ShellSSHUtil.toWindowsPosixPath(dst)));
            }
            if (this.client.isPowershellType()) {
                return this.client.exec("Move-Item -LiteralPath "
                        + ShellSSHUtil.quotePowerShellArgument(ShellSSHUtil.fixWindowsFilePath(src))
                        + " -Destination " + ShellSSHUtil.quotePowerShellArgument(ShellSSHUtil.fixWindowsFilePath(dst))
                        + " -Force");
            }
            if (this.client.isCmdType()) {
                return this.client.exec("move /Y "
                        + ShellSSHUtil.quoteCmdArgument(ShellSSHUtil.fixWindowsFilePath(src)) + " "
                        + ShellSSHUtil.quoteCmdArgument(ShellSSHUtil.fixWindowsFilePath(dst)));
            }
            if (this.client.isLinux() || this.client.isMacos() || this.client.isUnix()) {
                return this.client.exec("mv -f -- " + this.quoteShellArgument(src) + " "
                        + this.quoteShellArgument(dst));
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return null;
    }

    /**
     * 复制文件
     *
     * @param src 源文件
     * @param dst 目标文件
     * @return 结果
     */
    public String copy(String src, String dst) {
        try {
            if (this.client.isWindowsPosixShellType()) {
                return this.client.exec("cp -rf -- " + this.quoteShellArgument(ShellSSHUtil.toWindowsPosixPath(src))
                        + " " + this.quoteShellArgument(ShellSSHUtil.toWindowsPosixPath(dst)));
            }
            if (this.client.isPowershellType()) {
                return this.client.exec("Copy-Item -LiteralPath "
                        + ShellSSHUtil.quotePowerShellArgument(ShellSSHUtil.fixWindowsFilePath(src))
                        + " -Destination " + ShellSSHUtil.quotePowerShellArgument(ShellSSHUtil.fixWindowsFilePath(dst))
                        + " -Force");
            }
            if (this.client.isCmdType()) {
                return this.client.exec("copy /Y "
                        + ShellSSHUtil.quoteCmdArgument(ShellSSHUtil.fixWindowsFilePath(src)) + " "
                        + ShellSSHUtil.quoteCmdArgument(ShellSSHUtil.fixWindowsFilePath(dst)));
            }
            if (this.client.isLinux()
                    || this.client.isMacos()
                    || this.client.isUnix()) {
                return this.client.exec("cp -rf -- " + this.quoteShellArgument(src) + " "
                        + this.quoteShellArgument(dst));
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return null;
    }

    /**
     * 强制删除
     *
     * @param files 文件
     * @return 结果
     */
    public String forceDel(List<String> files) {
        if (this.client.isLinux()
                || this.client.isMacos()
                || this.client.isUnix()
                || this.client.isWindowsPosixShellType()) {
            StringBuilder builder = new StringBuilder();
            for (String file : files) {
                String path = this.client.isWindowsPosixShellType()
                        ? ShellSSHUtil.toWindowsPosixPath(file) : file;
                builder.append(" ").append(this.quoteShellArgument(path));
            }
            return this.client.exec("rm -rf " + builder.substring(1));
        }
        if (this.client.isWindows()) {
            for (String file : files) {
                this.forceDel(file, false);
            }
        }
        return null;
    }

    /**
     * 强制删除
     *
     * @param file   文件
     * @param isFile 是否文件
     * @return 结果
     */
    public String forceDel(String file, boolean isFile) {
        try {
            if (this.client.isWindowsPosixShellType()) {
                String path = ShellSSHUtil.toWindowsPosixPath(file);
                if (isFile) {
                    return this.client.exec("rm -f -- " + this.quoteShellArgument(path));
                }
                return this.client.exec("rm -rf -- " + this.quoteShellArgument(path));
            }
            if (this.client.isPowershellType()) {
                String path = ShellSSHUtil.quotePowerShellArgument(ShellSSHUtil.fixWindowsFilePath(file));
                if (isFile) {
                    return this.client.exec("Remove-Item -LiteralPath " + path + " -Force");
                }
                return this.client.exec("Remove-Item -LiteralPath " + path + " -Force -Recurse");
            }
            if (this.client.isCmdType()) {
                String path = ShellSSHUtil.quoteCmdArgument(ShellSSHUtil.fixWindowsFilePath(file));
                if (isFile) {
                    return this.client.exec("del /f /q " + path);
                }
                return this.client.exec("rmdir /s /q " + path);
            }
            if (this.client.isLinux()
                    || this.client.isMacos()
                    || this.client.isUnix()) {
                if (isFile) {
                    return this.client.exec("rm -f -- " + this.quoteShellArgument(file));
                }
                return this.client.exec("rm -rf -- " + this.quoteShellArgument(file));
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return null;
    }

    /**
     * 压缩
     *
     * @param file 文件
     * @param type 类型
     * @return 结果
     */
    public String compress(String file, String type) {
        try {
            if ((this.client.isLinux() || this.client.isUnix())
                    && StringUtil.isNotBlank(file)
                    && StringUtil.isNotBlank(type)) {
                String fName = FileNameUtil.name(file);
                String pName = FileNameUtil.parent(file);
                if (StringUtil.isBlank(pName)) {
                    pName = ".";
                }
                String source = this.quoteShellArgument(fName);
                String parent = this.quoteShellArgument(pName);
                String cmd = null;
                if (StringUtil.equalsAnyIgnoreCase(type, "tgz", "tar.gz", "tar")) {
                    String compressName = this.quoteShellArgument(fName + "." + type);
                    cmd = "cd " + parent + " && tar -zcvf " + compressName + " " + source;
                } else if (StringUtil.equalsAnyIgnoreCase(type, "xz")) {
                    String compressName = this.quoteShellArgument(fName + ".tar." + type);
                    cmd = this.client.isOpenBSD()
                            ? "cd " + parent + " && tar -cf - " + source + " | xz -c > " + compressName
                            : "cd " + parent + " && tar -Jcvf " + compressName + " " + source;
                } else if (StringUtil.equalsAnyIgnoreCase(type, "bz2")) {
                    String compressName = this.quoteShellArgument(fName + ".tar." + type);
                    cmd = "cd " + parent + " && tar -jcvf " + compressName + " " + source;
                } else if (StringUtil.equalsAnyIgnoreCase(type, "lz")) {
                    String compressName = this.quoteShellArgument(fName + ".tar." + type);
                    // 需要安装lzip
                    cmd = "cd " + parent + " && tar --lzma -cvf " + compressName + " " + source;
                } else if (StringUtil.equalsAnyIgnoreCase(type, "lzo")) {
                    String compressName = this.quoteShellArgument(fName + ".tar." + type);
                    // 需要安装lzop
                    cmd = "cd " + parent + " && tar --lzop -cvf " + compressName + " " + source;
                } else if (StringUtil.equalsAnyIgnoreCase(type, "zst")) {
                    String compressName = this.quoteShellArgument(fName + ".tar." + type);
                    // 需要安装zstd
                    cmd = this.client.isOpenBSD()
                            ? "cd " + parent + " && tar -cf - " + source + " | zstd -c > " + compressName
                            : "cd " + parent + " && tar --zstd -cvf " + compressName + " " + source;
                } else if (StringUtil.equalsAnyIgnoreCase(type, "rar")) {
                    String compressName = this.quoteShellArgument(fName + "." + type);
                    cmd = "cd " + parent + " && rar a " + compressName + " " + source;
                } else if (StringUtil.equalsAnyIgnoreCase(type, "7z", "zip")) {
                    String compressName = this.quoteShellArgument(fName + "." + type);
                    cmd = "cd " + parent + " && 7z a " + compressName + " " + source;
                }
                if (cmd == null) {
                    JulLog.warn("unsupported compress type: {}", type);
                    return null;
                }
                return this.client.exec(cmd);
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return null;
    }

    /**
     * 解压
     *
     * @param file 文件
     * @return 结果
     */
    public String uncompress(String file) {
        try {
            if (this.client.isLinux() || this.client.isUnix()) {
                String extName = FileNameUtil.extName(file);
                String pName = FileNameUtil.parent(file);
                String fName = FileNameUtil.name(file);
                if (StringUtil.isBlank(pName)) {
                    pName = ".";
                }
                String parent = this.quoteShellArgument(pName);
                String source = this.quoteShellArgument(fName);
                if (StringUtil.equalsAnyIgnoreCase(extName, "7z", "rar", "zip")) {
                    return this.client.exec("cd " + parent + " && 7z x " + source + " -y");
                }
                if (this.client.isOpenBSD()) {
                    if (StringUtil.equalsAnyIgnoreCase(extName, "tgz", "gz")) {
                        return this.client.exec("cd " + parent + " && tar -zxf " + source);
                    }
                    if (StringUtil.equalsAnyIgnoreCase(extName, "bz2")) {
                        return this.client.exec("cd " + parent + " && tar -jxf " + source);
                    }
                    if (StringUtil.equalsAnyIgnoreCase(extName, "xz")) {
                        return this.client.exec("cd " + parent + " && xz -dc " + source + " | tar -xf -");
                    }
                    if (StringUtil.equalsAnyIgnoreCase(extName, "zst")) {
                        return this.client.exec("cd " + parent + " && zstd -dc " + source + " | tar -xf -");
                    }
                    return this.client.exec("cd " + parent + " && tar -xf " + source);
                }
                return this.client.exec("cd " + parent + " && tar -axof " + source + " --owner=$(whoami) --group=$(id -gn)");
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return null;
    }

    /**
     * 保护 shell 参数，避免空格、引号等字符被远端 shell 解释。
     *
     * @param value 参数值
     * @return 处理后的参数
     */
    private String quoteShellArgument(String value) {
        return "'" + value.replace("'", "'\"'\"'") + "'";
    }

    /**
     * 获取时区
     *
     * @return 时区
     */
    public String timezone() {
        try {
            if (this.client.isWindows()) {
                return this.client.execWindows("tzutil /g");
            }
            if (this.client.isLinux()) {
                String output = this.client.exec("cat /etc/timezone");
                if (StringUtil.containsIgnoreCase(output, "Is a directory")) {
                    output = this.client.exec("cat /etc/timezone/timezone");
                }
                if (StringUtil.isNotBlank(output) && !StringUtil.containsIgnoreCase(output, "No such file")) {
                    if (output.startsWith("/")) {
                        output = output.substring(1);
                    }
                    return output;
                }
            }
            if (this.client.isOpenBSD()) {
                return this.openBsdTimezone();
            }

            if (this.client.isUnix()) {
                String output = this.client.exec("cat /var/db/zoneinfo");
                if (!StringUtil.containsAnyIgnoreCase(output, "没有这个文件", "No such file")) {
                    return this.client.exec("cat /var/db/zoneinfo 2>/dev/null");
                }
                output = this.client.exec("ls -l /etc/localtime");
                if (!StringUtil.containsAnyIgnoreCase(output, "没有这个文件", "No such file")) {
                    return output;
                }
                return "UTC";
            }
            String output = this.client.exec("ls -l /etc/localtime");
            if (StringUtil.isBlank(output)) {
                return "N/A";
            }
            String[] lines = output.split("->");
            if (lines.length == 2) {
                String time = lines[1].trim().split("zoneinfo")[1];
                return time.substring(1);
            }
            return "N/A";
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return "N/A";
    }

    /**
     * 获取 OpenBSD 时区。OpenBSD 不维护 /etc/timezone 或 /var/db/zoneinfo，
     * 通常通过 /etc/localtime 指向 zoneinfo 数据库的符号链接表示时区。
     *
     * @return 时区
     */
    private String openBsdTimezone() {
        String timezone = this.timezoneFromLocaltime();
        if (StringUtil.isNotBlank(timezone)) {
            return timezone;
        }
        String abbreviation = this.client.exec("date +%Z 2>/dev/null");
        return StringUtil.isBlank(abbreviation) ? "N/A" : abbreviation.trim();
    }

    /**
     * 从 /etc/localtime 的链接目标中提取 zoneinfo 时区标识。
     *
     * @return 时区标识，无法解析时返回 null
     */
    private String timezoneFromLocaltime() {
        String output = this.client.exec("readlink /etc/localtime 2>/dev/null");
        String timezone = this.parseZoneinfoPath(output);
        if (timezone != null) {
            return timezone;
        }
        return this.parseZoneinfoPath(this.client.exec("ls -l /etc/localtime 2>/dev/null"));
    }

    /**
     * 解析 zoneinfo 路径，兼容 readlink 原始目标和 ls -l 的链接展示。
     *
     * @param output 命令输出
     * @return 时区标识，无法解析时返回 null
     */
    private String parseZoneinfoPath(String output) {
        if (StringUtil.isBlank(output)
                || StringUtil.containsAnyIgnoreCase(output, "No such file", "没有这个文件")) {
            return null;
        }
        String marker = "/zoneinfo/";
        int index = output.indexOf(marker);
        if (index < 0) {
            return null;
        }
        String timezone = output.substring(index + marker.length()).trim();
        return timezone.isEmpty() ? null : timezone;
    }

    /**
     * 获取区域
     *
     * @return 区域
     */
    public String locale() {
        try {
            if (this.client.isWindows()) {
                if (this.client.isWindowsPosixShellType()) {
                    String output = this.client.execMetadata("echo $LANG");
                    return StringUtil.isBlank(output) ? this.getCharset() : output.trim();
                }
                String output = this.client.execWindows("chcp");
                return ShellUtil.getCharsetFromChcp(output);
            }
            return this.client.exec("echo $LANG");
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return "N/A";
    }

    /**
     * 持久化命令
     */
    public void persistentCommand() {
        if (this.client.isLinux() || this.client.isUnix()) {
            this.client.exec("history -a");
        }
    }

    /**
     * 获取命令历史
     *
     * @param limit 限制数量
     * @param kw    过滤关键字
     * @return 命令历史
     */
    public List<String> history(Integer limit, String kw) {
        try {
            String shellName = this.client.getShellName();
            if (shellName == null) {
                return null;
            }
            String result = null;
            if (this.client.isMacos() || this.client.isLinux() || this.client.isUnix()) {
                result = this.client.exec("cat ~/." + shellName + "_history");
            }
            if (result != null) {
                List<String> list = result.lines().collect(Collectors.toList());
                if (StringUtil.isNotBlank(kw)) {
                    list = list.parallelStream().filter(line -> StringUtil.containsIgnoreCase(line, kw)).collect(Collectors.toList());
                }
                if (limit != null) {
                    long count = list.size();
                    long skip = Math.max(0, count - limit);
                    list = list.parallelStream().skip(skip).collect(Collectors.toList());
                }
                return list.reversed();
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return Collections.emptyList();
    }

    /**
     * 获取终端类型
     *
     * @return 终端类型
     */
    public String getShellType() {
        try {
            if (!this.client.isWindows()) {
                return parseUnixShellType(this.client.execMetadata("echo $SHELL"));
            }
            // Windows 的 ComSpec 始终指向 cmd.exe，不能代表当前交互式 shell。
            // PowerShell 能展开 $env:ComSpec，cmd 只会原样输出；Git Bash 的 $SHELL 则是 POSIX 路径。
            String powerShellComspec = this.client.execMetadata("echo $env:ComSpec");
            if (isWindowsExecutablePath(powerShellComspec)) {
                return "powershell.exe";
            }
            String posixShell = this.client.execMetadata("echo $SHELL");
            String posixShellPath = posixShell == null ? null : posixShell.strip();
            if (StringUtil.isNotBlank(posixShellPath) && posixShellPath.startsWith("/")) {
                return posixShellPath;
            }
            String comspec = this.client.execMetadata("echo %ComSpec%");
            if (isWindowsExecutablePath(comspec)) {
                return comspec.strip();
            }
            if (StringUtil.isNotBlank(comspec)) {
                return comspec;
            }
            return posixShell;
        } catch (Exception ex) {
            JulLog.error("getShellType error", ex);
        }
        return "bash";
    }

    /**
     * 从探测结果中提取 shell 路径。csh/tcsh 对内部注入的 export 命令会输出额外错误，
     * 不能把整段输出直接当作 shell 类型。
     *
     * @param output 探测输出
     * @return shell路径
     */
    static String parseUnixShellType(String output) {
        if (StringUtil.isBlank(output)) {
            return null;
        }
        String shellType = null;
        for (String line : output.split("\\R")) {
            String candidate = line.strip();
            if (candidate.startsWith("/") && candidate.indexOf(' ') < 0) {
                shellType = candidate;
            }
        }
        return shellType;
    }

    /**
     * 是否为 Windows 可执行文件路径
     *
     * @param value 值
     * @return 结果
     */
    private static boolean isWindowsExecutablePath(String value) {
        if (StringUtil.isBlank(value)) {
            return false;
        }
        String path = value.strip();
        if (path.length() >= 3 && Character.isLetter(path.charAt(0))
                && path.charAt(1) == ':' && (path.charAt(2) == '\\' || path.charAt(2) == '/')) {
            return true;
        }
        return path.startsWith("\\\\");
    }

    /**
     * 获取windows 原生字符集
     *
     * @return 结果
     */
    public String getWindowsNativeCharset() {
        try {
            String output = this.client.execInternal("cmd.exe /c chcp", this.client.connectTimeout(), false, false, "gbk");
            return ShellUtil.getCharsetFromChcp(output);
        } catch (Exception ex) {
            JulLog.error("getWindowsNativeCharset error", ex);
        }
        return "gbk";
    }

    /**
     * 获取字符集
     *
     * @return 结果
     */
    public String getCharset() {
        try {
            String charset = null;
            if (this.client.isWindows()) {
                if (this.client.isWindowsPosixShellType()) {
                    charset = ShellUtil.getCharsetFromLang(this.client.execMetadata("echo $LANG"));
                    if (this.isSupportedCharset(charset)) {
                        return charset;
                    }
                    charset = this.client.execMetadata("locale charmap");
                    if (this.isSupportedCharset(charset)) {
                        return charset.trim();
                    }
                    return StandardCharsets.UTF_8.name();
                }
                charset = ShellUtil.getCharsetFromChcp(this.client.execMetadata("chcp"));
            } else if (this.client.isLinux() || this.client.isMacos() || this.client.isUnix()) {
                charset = ShellUtil.getCharsetFromLang(this.client.execMetadata("echo $LANG"));
            }
            return charset;
        } catch (Exception ex) {
            JulLog.error("getCharset error", ex);
        }
        return StandardCharsets.UTF_8.name();
    }

    /**
     * 判断是否为Supported字符集
     *
     * @param charset 字符集
     * @return 是否满足条件
     */
    private boolean isSupportedCharset(String charset) {
        if (StringUtil.isBlank(charset)) {
            return false;
        }
        String value = charset.trim();
        return !StringUtil.equalsAnyIgnoreCase(value, "C", "POSIX") && Charset.isSupported(value);
    }

    /**
     * 获取用户目录
     *
     * @return 结果
     */
    public String getUserHome() {
        try {
            String userHome;
            if (this.client.isCmdType()) {
                userHome = this.client.execMetadata("echo %USERPROFILE%");
            } else if (this.client.isPowershellType()) {
                userHome = this.client.execMetadata("echo $env:USERPROFILE");
            } else if (this.client.isWindowsPosixShellType()) {
                // Git Bash 继承 Windows 的 USERPROFILE；HOME 是 /c/... 形式，不能直接给 SFTP 使用。
                userHome = this.client.execMetadata("echo $USERPROFILE");
                if (StringUtil.isBlank(userHome) || userHome.contains("%USERPROFILE%")) {
                    userHome = this.client.execMetadata("echo $HOME");
                }
            } else {
                userHome = this.client.execMetadata("echo $HOME");
            }
            if (StringUtil.isBlank(userHome)) {
                return null;
            }
            userHome = userHome.trim();
            if (this.client.isWindows()) {
                if (userHome.startsWith("/") && userHome.length() >= 3
                        && Character.isLetter(userHome.charAt(1)) && userHome.charAt(2) == '/') {
                    userHome = Character.toUpperCase(userHome.charAt(1)) + userHome.substring(2);
                }
                userHome = userHome.replace('/', '\\');
                if (!userHome.endsWith("\\")) {
                    userHome = userHome + "\\";
                }
            } else if (!userHome.endsWith("/")) {
                userHome = userHome + "/";
            }
            return userHome;
        } catch (Exception ex) {
            JulLog.error("getUserHome error", ex);
        }
        return null;
    }

    /**
     * 获取系统类型
     *
     * @return 结果
     */
    public String getOsType() {
        try {
            String msystem = this.client.execMetadata("echo $MSYSTEM");
            if (StringUtil.isNotBlank(msystem)) {
                return "Windows";
            }
            String osType = this.client.execMetadata("echo $OSTYPE");
            if (StringUtil.isNotBlank(osType)) {
                return osType;
            }
            String uname = this.client.execMetadata("uname -s");
            if (StringUtil.isNotBlank(uname) && ShellSSHUtil.isOsType_Windows(uname)) {
                //                return this.client.execMetadataUtf8("cmd.exe /c ver");
                return "Windows";
            }
            return uname;
        } catch (Exception ex) {
            JulLog.error("getOsType error", ex);
        }
        return "Linux";
    }

    @Override
    public void close() throws Exception {
        this.disk = null;
        this.client = null;
        this.network = null;
    }
}
