package cn.oyzh.easyshell.wsl;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.terminal.ShellProcessTermWidget;
import com.pty4j.PtyProcess;

import java.io.IOException;
import java.util.List;

/**
 * WSL 终端组件，通过 ConPTY 启动 wsl.exe 并创建tty连接器。
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellWslTermWidget extends ShellProcessTermWidget {

    /**
     * 当前客户端
     */
    private ShellWslClient wslClient;

    @Override
    protected String[] getProcessCommand() {
        return ShellWslCommand.buildCommand(this.wslClient.getShellConnect());
    }

    /**
     * 创建WSL终端tty连接器
     *
     * @param client WSL客户端
     * @return tty连接器
     * @throws IOException 异常
     */
    public ShellWslTtyConnector createTtyConnector(ShellWslClient client) throws IOException {
        this.wslClient = client;
        ShellConnect connect = client.getShellConnect();
        if (connect.getTermType() != null) {
            this.putEnvironment("TERM", connect.getTermType());
        } else {
            this.putEnvironment("TERM", "xterm-256color");
        }
        if (client.getCharset() != null) {
            this.putEnvironment("LANG", "en_US." + client.getCharset());
        }
        PtyProcess process = this.createProcess();
        String[] command = this.getProcessCommand();
        return new ShellWslTtyConnector(client, process, List.of(command));
    }

    @Override
    public ShellWslTtyConnector getTtyConnector() {
        return (ShellWslTtyConnector) super.getTtyConnector();
    }
}
