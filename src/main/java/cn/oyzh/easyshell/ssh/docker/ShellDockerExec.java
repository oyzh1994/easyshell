package cn.oyzh.easyshell.ssh.docker;

import cn.oyzh.easyshell.ssh.ShellSSHClient;
import cn.oyzh.easyshell.ssh.container.AbstractShellContainerExec;

/**
 * docker执行器
 *
 * @author oyzh
 * @since 2025-03-13
 */
public class ShellDockerExec extends AbstractShellContainerExec {

    /**
     * 构造docker执行器
     *
     * @param client ssh客户端
     */
    public ShellDockerExec(ShellSSHClient client) {
        super(client);
    }

    @Override
    public String command() {
        return "docker";
    }

    @Override
    public String engineName() {
        return "Docker";
    }

    @Override
    public String composeVersion() {
        String output = this.client.execUtf8("docker-compose version");
        if (this.isCommandUnavailable(output, "docker-compose")) {
            String pluginOutput = this.client.execUtf8("docker compose version");
            if (!this.isCommandUnavailable(pluginOutput, "docker")) {
                return pluginOutput;
            }
        }
        return output;
    }

    @Override
    public boolean supportsEngineRestart() {
        return true;
    }

    @Override
    public String restartEngine() {
        return this.client.execUtf8("systemctl restart docker");
    }

    @Override
    public String getConfigFilePath() {
        if (this.client.isMacos()) {
            return this.client.getUserHome() + ".docker/daemon.json";
        } else if (this.client.isWindows()) {
            try {
                String daemonFile = this.client.getUserHome() + ".docker\\daemon.json";
                if (this.client.sftpClient().exist(daemonFile)) {
                    return daemonFile;
                }
            } catch (Exception ex) {
                // 忽略sftp异常，回退默认路径
            }
            return "C:\\Users\\Administrator\\.docker\\daemon.json";
        }
        return "/etc/docker/daemon.json";
    }
}
