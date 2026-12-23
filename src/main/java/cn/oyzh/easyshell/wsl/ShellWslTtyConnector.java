package cn.oyzh.easyshell.wsl;

import cn.oyzh.common.util.IOUtil;
import cn.oyzh.fx.tty.TtyProcessTtyConnector;
import com.pty4j.PtyProcess;

import java.util.List;

/**
 * WSL 终端tty连接器，关闭时同步关闭客户端状态。
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellWslTtyConnector extends TtyProcessTtyConnector {

    /**
     * WSL 客户端
     */
    private volatile ShellWslClient client;

    /**
     * 构造WSL终端tty连接器
     *
     * @param client       客户端
     * @param process      进程
     * @param commandLines 命令行
     */
    public ShellWslTtyConnector(ShellWslClient client, PtyProcess process, List<String> commandLines) {
        super(process, client.getCharset(), commandLines);
        this.client = client;
    }

    @Override
    public String getName() {
        return "wsl-tty";
    }

    @Override
    public synchronized void close() {
        ShellWslClient current = this.client;
        this.client = null;
        if (current != null) {
            IOUtil.close(current);
        }
        super.close();
    }
}
