package cn.oyzh.easyshell.ssh;

import cn.oyzh.easyshell.terminal.ShellStreamTermWidget;
import com.jediterm.core.util.TermSize;

/**
 * ShellSSHTermWidget 类。
 *
 * @author oyzh
 * @since 2025-03-05
 */
public class ShellSSHTermWidget extends ShellStreamTermWidget {

    /**
     * 创建TtyConnector
     *
     * @param client 客户端
     * @return 处理结果
     * @throws Exception 异常
     */
    public ShellSSHTtyConnector createTtyConnector(ShellSSHClient client) throws Exception {
        ShellSSHTtyConnector connector = new ShellSSHTtyConnector(client);
        connector.terminalSizeProperty().addListener(observable -> this.initPtySize());
        return connector;
    }

    @Override
    public ShellSSHTtyConnector getTtyConnector() {
        return (ShellSSHTtyConnector) super.getTtyConnector();
    }

    /**
     * 获取客户端
     *
     * @return 处理结果
     */
    public ShellSSHClient client() {
        ShellSSHTtyConnector connector = this.getTtyConnector();
        return connector == null ? null : connector.getClient();
    }

    /**
     * 初始化Pty大小
     */
    public void initPtySize() {
        ShellSSHClient client = this.client();
        if (client == null) {
            return;
        }
        TermSize termSize = this.getTermSize();
        if (termSize == null) {
            return;
        }
        int width = this.getPixelWidth();
        int height = this.getPixelHeight();
        client.setPtySize(termSize.getColumns(), termSize.getRows(), width, height);
    }
}
