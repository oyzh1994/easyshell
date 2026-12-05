package cn.oyzh.easyshell.ssh.exec;


import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.file.ShellFileUtil;
import cn.oyzh.easyshell.ssh.ShellSSHClient;
import cn.oyzh.easyshell.ssh.ShellSSHUtil;
import cn.oyzh.easyshell.util.ShellUtil;

import java.util.Collections;
import java.util.List;

/**
 * ssh执行器，用于获取系统信息与执行shell命令
 *
 * @author oyzh
 * @since 2025-03-18
 */
public class ShellSSHExec implements AutoCloseable {

    /**
     * ssh客户端
     */
    private ShellSSHClient client;

    /**
     * wmic命令可用
     */
    private boolean wmicUsable = true;

    /**
     * 构造ssh执行器
     *
     * @param client ssh客户端
     */
    public ShellSSHExec(ShellSSHClient client) {
        this.client = client;
    }

    /**
     * 获取cpu信息
     *
     * @return cpu信息
     */
    public String cpu_info() {
        if (this.client.isMacos()) {
            return this.client.exec("sysctl machdep.cpu");
        }
        if (this.client.isWindows()) {
            String output = !this.wmicUsable ? "" : this.client.execWindows("wmic cpu");
            if (StringUtil.isNotBlank(output) && !ShellUtil.isWindowsCommandNotFound(output, "wmic")) {
                return ShellUtil.wmicTableToText(output);
            }
            this.wmicUsable = false;
            // wmic不可用时，使用powershell替代
            output = this.client.execWindows("powershell -NoProfile -c \"Get-CimInstance Win32_Processor | Format-List *\"");
            if (StringUtil.isNotBlank(output) && !ShellUtil.isWindowsCommandNotFound(output, "powershell")) {
                return output;
            }
            return "N/A";
        }
        if (this.client.isOpenBSD()) {
            // OpenBSD 没有 FreeBSD 的 hw.clockrate，混用会导致整条 sysctl 命令失败。
            return this.client.exec("sysctl hw.model hw.machine hw.ncpu hw.pagesize");
        }
        if (this.client.isUnix()) {
            return this.client.exec("sysctl hw.model hw.machine hw.ncpu hw.clockrate");
        }
        return this.client.exec("lscpu");
    }

    /**
     * 获取磁盘信息
     *
     * @return 磁盘信息
     */
    public List<ShellSSHDiskInfo> disk_info() {
        if (this.client.isWindows()) {
            String output = !this.wmicUsable ? "" : this.client.execWindows("wmic logicaldisk  get name, size, freespace, volumeName");
            if (StringUtil.isNotBlank(output) && !ShellUtil.isWindowsCommandNotFound(output, "wmic")) {
                List<ShellSSHDiskInfo> disks = ShellSSHExecParser.diskForWindows(output);
                if (!disks.isEmpty()) {
                    return disks;
                }
            }
            this.wmicUsable = false;
            // wmic不可用时，使用powershell替代
            output = this.client.execWindows("powershell -NoProfile -c \"Get-CimInstance Win32_LogicalDisk | Select-Object DeviceID,Size,FreeSpace,VolumeName | ConvertTo-Csv -NoTypeInformation\"");
            if (StringUtil.isNotBlank(output) && !ShellUtil.isWindowsCommandNotFound(output, "powershell")) {
                List<ShellSSHDiskInfo> disks = ShellSSHExecParser.diskForWindows2(output);
                if (!disks.isEmpty()) {
                    return disks;
                }
            }
            return Collections.emptyList();
        }
        String output = this.client.exec("df -h");
        if (this.client.isMacos()) {
            return ShellSSHExecParser.diskForMacos(output);
        }
        return ShellSSHExecParser.diskForLinux(output);
    }

    /**
     * 获取网卡信息
     *
     * @return 网卡信息
     */
    public String network_interface_info() {
        if (this.client.isWindows()) {
            return this.client.execWindows("ipconfig /all");
        }
        String output = this.client.exec("ifconfig");
        if (ShellUtil.isCommandNotFound(output)) {
            output = this.client.exec("ip addr");
        }
        return output;
    }

    /**
     * 获取内存信息
     *
     * @return 内存信息
     */
    public String memory_info() {
        if (this.client.isMacos()) {
            return this.client.exec("system_profiler SPMemoryDataType");
        }
        if (this.client.isWindows()) {
            String output = !this.wmicUsable ? "" : this.client.execWindows("wmic memorychip");
            if (StringUtil.isNotBlank(output) && !ShellUtil.isWindowsCommandNotFound(output, "wmic")) {
                return ShellUtil.wmicTableToText(output);
            }
            this.wmicUsable = false;
            // wmic不可用时，使用powershell替代
            output = this.client.execWindows("powershell -NoProfile -c \"Get-CimInstance Win32_PhysicalMemory | Format-List *\"");
            if (StringUtil.isNotBlank(output) && !ShellUtil.isWindowsCommandNotFound(output, "powershell")) {
                return output;
            }
            return "N/A";
        }
        if (this.client.isOpenBSD()) {
            return this.openBsdMemoryInfo();
        }
        if (this.client.isUnix()) {
            return this.client.exec("dmesg | grep -i memory");
        }
        String output = this.client.exec("lshw -C memory");
        if (ShellUtil.isCommandNotFound(output)) {
            output = this.client.exec("dmidecode -t memory");
        }
        return output;
    }

    /**
     * 获取gpu信息
     *
     * @return gpu信息
     */
    public String gpu_info() {
        if (this.client.isMacos()) {
            return this.client.exec("system_profiler SPDisplaysDataType");
        }
        if (this.client.isWindows()) {
            String output = this.client.execWindows("nvidia-smi");
            if (isNvidiaSmiOutput(output)) {
                return output;
            }
            output = !this.wmicUsable ? "" : this.client.execWindows("wmic path win32_VideoController");
            if (StringUtil.isNotBlank(output) && !ShellUtil.isWindowsCommandNotFound(output, "wmic")) {
                return ShellUtil.wmicTableToText(output);
            }
            this.wmicUsable = false;
            // wmic不可用时，使用powershell替代
            output = this.client.execWindows("powershell -NoProfile -c \"Get-CimInstance Win32_VideoController | Format-List *\"");
            if (StringUtil.isNotBlank(output) && !ShellUtil.isWindowsCommandNotFound(output, "powershell")) {
                return output;
            }
            return "N/A";
        }
        if (this.client.isOpenBSD()) {
            return this.openBsdGpuInfo();
        }
        if (this.client.isUnix()) {
            return this.client.exec("pciconf -lv | grep -i vga");
        }
        String output = this.client.exec("nvidia-smi");
        if (ShellUtil.isCommandNotFound(output)) {
            output = this.client.exec("lspci | grep -i '3d'");
            if (StringUtil.isBlank(output)) {
                output = this.client.exec("lspci | grep -i vga");
            }
        }
        if (ShellUtil.isCommandNotFound(output)) {
            output = this.client.exec("lshw -C display");
        }
        if (ShellUtil.isCommandNotFound(output)) {
            output = this.client.exec("lsmod | grep -i drm");
        }
        return output;
    }

    /**
     * nvidia-smi 在部分 Windows 环境中可能被同名程序占用并返回无关内容，
     * 只有包含驱动或 GPU 标志的输出才可信。
     *
     * @param output 输出
     */
    private static boolean isNvidiaSmiOutput(String output) {
        return StringUtil.isNotBlank(output)
                && !ShellUtil.isCommandNotFound(output)
                && StringUtil.containsAnyIgnoreCase(output,
                "NVIDIA-SMI", "Driver Version", "CUDA Version", "GPU Name", "GPU  Name");
    }

    /**
     * 获取 OpenBSD 内存信息。sysctl 提供物理内存总量，vmstat 提供页级使用情况；
     * 两者均不依赖可能被限制的 dmesg。
     *
     * @return 内存信息
     */
    private String openBsdMemoryInfo() {
        String output = this.client.exec("sysctl hw.physmem hw.usermem hw.pagesize 2>/dev/null; vmstat -s 2>/dev/null");
        if (ShellSSHUtil.isUsableInfo(output)) {
            return output;
        }
        output = this.client.exec("dmesg 2>/dev/null | grep -Ei 'real mem|avail mem'");
        return ShellSSHUtil.isUsableInfo(output) ? output : "N/A";
    }

    /**
     * 获取 OpenBSD 显卡信息。dmesg 能给出驱动名，权限不足或输出为空时使用 pcidump
     * 按 PCI Display 类筛选完整设备块。
     *
     * @return 显卡信息
     */
    private String openBsdGpuInfo() {
        String output = this.client.exec("dmesg 2>/dev/null | grep -Ei 'vga|gpu|drm|display|wsdisplay|viogpu'");
        if (ShellSSHUtil.isUsableInfo(output)) {
            return output;
        }
        output = this.client.exec("pcidump -v 2>/dev/null | awk '"
                + "/^[[:space:]]*[0-9]+:[0-9]+:[0-9]+:/ { if (display) print block; block=$0; display=0; next } "
                + "{ block=block \"\\n\" $0; if ($0 ~ /Class: 03 Display/) display=1 } "
                + "END { if (display) print block }'");
        return ShellSSHUtil.isUsableInfo(output) ? output : "N/A";
    }

    /**
     * 查看profile
     *
     * @return 结果
     */
    public String cat_profile() {
        // return this.client.exec("cat /etc/profile");
        return this.cat_file("/etc/profile");
    }

    /**
     * 查看环境变量
     *
     * @return 结果
     */
    public String cat_environment() {
        if (this.client.isWindows()) {
            if (this.client.isWindowsPosixShellType()) {
                return this.client.exec("env");
            }
            if (this.client.isPowershellType()) {
                return this.client.exec("Get-ChildItem Env: | ForEach-Object { $_.Name + '=' + $_.Value }");
            }
            return this.client.exec("set");
        }
        // return this.client.exec("cat /etc/environment");
        return this.cat_file("/etc/environment");
    }

    /**
     * 查看解析文件
     *
     * @return 结果
     */
    public String cat_resolv() {
        // return this.client.exec("cat /etc/resolv.conf");
        return this.cat_file("/etc/resolv.conf");
    }

    /**
     * 查看host文件
     *
     * @return 结果
     */
    public String cat_hosts() {
        if (this.client.isWindows()) {
            // return this.client.exec("type C:\\Windows\\System32\\drivers\\etc\\HOSTS");
            return this.cat_file("C:\\Windows\\System32\\drivers\\etc\\HOSTS");
        }
        // return this.client.exec("cat /etc/hosts");
        return this.cat_file("/etc/hosts");
    }

    /**
     * 查看sshd配置
     *
     * @return 结果
     */
    public String cat_sshd_config() {
        if (this.client.isWindows()) {
            // return this.client.exec("type C:\\ProgramData\\ssh\\sshd_config");
            return this.cat_file("C:\\ProgramData\\ssh\\sshd_config");
        }
        // return this.client.exec("cat /etc/ssh/sshd_config");
        return this.cat_file("/etc/ssh/sshd_config");
    }

    /**
     * 查看bash配置
     *
     * @return 结果
     */
    public String cat_bash_bashrc() {
        // return this.client.exec("cat /etc/bash.bashrc");
        return this.cat_file("/etc/bash.bashrc");
    }

    /**
     * 查看用户profile
     *
     * @return 结果
     */
    public String cat_user_profile() {
        // return this.client.exec("cat ~/.profile");
        return this.cat_file("~/.profile");
    }

    /**
     * 查看用户bash profile
     *
     * @return 结果
     */
    public String cat_user_bash_profile() {
        // return this.client.exec("cat ~/.bash_profile");
        return this.cat_file("~/.bash_profile");
    }

    /**
     * 查看用户bash配置
     *
     * @return 结果
     */
    public String cat_user_bashrc() {
        // return this.client.exec("cat ~/.bashrc");
        return this.cat_file("~/.bashrc");
    }

    /**
     * 查看用户zsh配置
     *
     * @return 结果
     */
    public String cat_user_zshrc() {
        // return this.client.exec("cat ~/.zshrc");
        return this.cat_file("~/.zshrc");
    }

    /**
     * 执行source命令
     *
     * @param file 文件
     * @return 结果
     */
    public String source(String file) {
        return this.client.exec("source " + file);
    }

    /**
     * 查看文件 内容
     *
     * @param filePath 文件路径
     * @return 内容
     */
    public String cat_file(String filePath) {
        if (this.client.isWindows()) {
            if (this.client.isWindowsPosixShellType()) {
                return this.client.exec("cat -- " + ShellSSHUtil.quoteCommand(
                        ShellSSHUtil.toWindowsPosixPath(filePath)));
            }
            filePath = ShellSSHUtil.fixWindowsFilePath(filePath);
            if (this.client.isPowershellType()) {
                return this.client.exec("Get-Content -LiteralPath "
                        + ShellSSHUtil.quotePowerShellArgument(filePath) + " -Raw -Encoding UTF8");
            }
            return this.client.exec("type " + ShellSSHUtil.quoteCmdArgument(filePath));
        }
        return this.client.exec("cat -- " + ShellSSHUtil.quoteCommand(filePath));
    }

    /**
     * echo命令
     *
     * @param text 内容
     * @return 结果
     */
    public String echo(String text) {
        return this.client.exec("echo " + text);
    }

    /**
     * echo命令
     *
     * @param text 内容
     * @param file 文件
     * @return 结果
     */
    public String echo(String text, String file) {
        return this.client.exec("echo \"" + text + "\" > " + file);
    }

    /**
     * cat命令
     *
     * @param sourceFile 源文件
     * @param targetFile 目标文件
     * @return 结果
     */
    public String cat_file(String sourceFile, String targetFile) {
        if (this.client.isWindowsPosixShellType()) {
            return this.client.exec("cp -f -- " + ShellSSHUtil.quoteCommand(
                    ShellSSHUtil.toWindowsPosixPath(sourceFile)) + " "
                    + ShellSSHUtil.quoteCommand(ShellSSHUtil.toWindowsPosixPath(targetFile)));
        }
        if (this.client.isWindows()) {
            sourceFile = ShellSSHUtil.fixWindowsFilePath(sourceFile);
            targetFile = ShellSSHUtil.fixWindowsFilePath(targetFile);
            if (this.client.isPowershellType()) {
                return this.client.exec("Copy-Item -LiteralPath " + ShellSSHUtil.quotePowerShellArgument(sourceFile)
                        + " -Destination " + ShellSSHUtil.quotePowerShellArgument(targetFile) + " -Force");
            }
            return this.client.exec("copy /Y " + ShellSSHUtil.quoteCmdArgument(sourceFile) + " "
                    + ShellSSHUtil.quoteCmdArgument(targetFile));
        }
        if (this.client.isMacos() || this.client.isLinux()) {
            return this.echo("$(cat " + sourceFile + ")", targetFile);
        }
        return this.client.exec("cat -- " + ShellSSHUtil.quoteCommand(sourceFile) + " > "
                + ShellSSHUtil.quoteCommand(targetFile));
    }

    /**
     * 追加内容
     *
     * @param text 文本
     * @param file 文件
     * @return 结果
     */
    public String append(String text, String file) {
        return this.client.exec("echo \"" + text + "\" >> " + file);
    }

    /**
     * 追加文件
     *
     * @param sourceFile 源文件
     * @param targetFile 目标文件
     * @return 结果
     */
    public String append_file(String sourceFile, String targetFile) {
        if (this.client.isWindowsPosixShellType()) {
            return this.client.exec("cat -- " + ShellSSHUtil.quoteCommand(
                    ShellSSHUtil.toWindowsPosixPath(sourceFile)) + " >> "
                    + ShellSSHUtil.quoteCommand(ShellSSHUtil.toWindowsPosixPath(targetFile)));
        }
        if (this.client.isWindows()) {
            sourceFile = ShellSSHUtil.fixWindowsFilePath(sourceFile);
            targetFile = ShellSSHUtil.fixWindowsFilePath(targetFile);
            if (this.client.isPowershellType()) {
                return this.client.exec("Get-Content -LiteralPath " + ShellSSHUtil.quotePowerShellArgument(sourceFile)
                        + " -Encoding UTF8 | Add-Content -LiteralPath "
                        + ShellSSHUtil.quotePowerShellArgument(targetFile) + " -Encoding UTF8");
            }
            return this.client.exec("type " + ShellSSHUtil.quoteCmdArgument(sourceFile) + " >> "
                    + ShellSSHUtil.quoteCmdArgument(targetFile));
        }
        if (this.client.isMacos() || this.client.isLinux()) {
            return this.echo("$(cat " + sourceFile + ")", targetFile);
        }
        return this.client.exec("cat -- " + ShellSSHUtil.quoteCommand(sourceFile) + " >> "
                + ShellSSHUtil.quoteCommand(targetFile));
    }

    /**
     * 执行whoami命令
     *
     * @return 结果
     */
    public String whoami() {
        return this.client.exec("whoami");
    }

    @Override
    public void close() throws Exception {
        this.client = null;
    }
}
