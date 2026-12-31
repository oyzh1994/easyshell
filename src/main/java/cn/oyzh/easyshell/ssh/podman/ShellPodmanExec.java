package cn.oyzh.easyshell.ssh.podman;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.ssh.ShellSSHClient;
import cn.oyzh.easyshell.ssh.container.AbstractShellContainerExec;
import cn.oyzh.easyshell.ssh.docker.ShellDockerRun;

/**
 * podman执行器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellPodmanExec extends AbstractShellContainerExec {

    /**
     * 构造podman执行器
     *
     * @param client ssh客户端
     */
    public ShellPodmanExec(ShellSSHClient client) {
        super(client);
    }

    @Override
    public String command() {
        return "podman";
    }

    @Override
    public String engineName() {
        return "Podman";
    }

    @Override
    public String composeVersion() {
        String output = this.client.execUtf8("podman compose version");
        boolean unavailable = this.isCommandUnavailable(output, "podman")
                || StringUtil.containsIgnoreCase(output, "error");
        if (unavailable) {
            String legacy = this.client.execUtf8("podman-compose version");
            if (!this.isCommandUnavailable(legacy, "podman-compose")
                    && !StringUtil.containsIgnoreCase(legacy, "error")) {
                return legacy;
            }
            String legacy2 = this.client.execUtf8("podman-compose --version");
            if (!this.isCommandUnavailable(legacy2, "podman-compose")
                    && !StringUtil.containsIgnoreCase(legacy2, "error")) {
                return legacy2;
            }
        }
        return output;
    }

    @Override
    public String ps() {
        return this.client.execUtf8(this.command() + " ps --filter status=running --filter status=paused --format " + this.getContainerFormat());
    }

    @Override
    protected String getCommitFormatOption() {
        return "--format docker";
    }

    @Override
    protected String portMapping(ShellDockerRun.DockerPort port) {
        if (port.getOuterPort() <= 0) {
            if (port.isTcp()) {
                return String.valueOf(port.getInnerPort());
            }
            return port.getInnerPort() + "/udp";
        }
        return super.portMapping(port);
    }

    @Override
    public String history(String imageId) {
        String output = super.history(imageId);
        if (StringUtil.isBlank(output)) {
            return output;
        }
        String comment = this.inspect(imageId, "{{.Comment}}");
        if (StringUtil.isBlank(comment)
                || StringUtil.containsIgnoreCase(comment, "error")
                || StringUtil.containsIgnoreCase(comment, "no such")) {
            return output;
        }
        String[] lines = output.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (StringUtil.isBlank(line) || !line.contains("\u001f")) {
                continue;
            }
            String[] columns = line.split("\u001f", -1);
            if (columns.length >= 5) {
                columns[4] = comment.trim();
                lines[i] = String.join("\u001f", columns);
            }
            break;
        }
        return String.join("\n", lines);
    }

    @Override
    public String getConfigFilePath() {
        String home = this.client.getUserHome();
        if (this.client.isWindows()) {
            String appDataFile = this.joinPath(home + "AppData\\Roaming\\containers\\", "containers.conf");
            try {
                if (this.client.sftpClient().exist(appDataFile)) {
                    return appDataFile;
                }
                String userFile = this.joinPath(home + ".config\\containers\\", "containers.conf");
                if (this.client.sftpClient().exist(userFile)) {
                    return userFile;
                }
            } catch (Exception ex) {
                // 忽略sftp异常，回退默认路径
            }
            return appDataFile;
        }
        return this.joinPath(home + ".config/containers/", "containers.conf");
    }

    /**
     * 拼接路径，兼容未带分隔符的用户目录
     *
     * @param directory 目录
     * @param name      文件名
     * @return 路径
     */
    private String joinPath(String directory, String name) {
        if (directory.endsWith("/") || directory.endsWith("\\")) {
            return directory + name;
        }
        if (this.client.isWindows()) {
            return directory + "\\" + name;
        }
        return directory + "/" + name;
    }
}
