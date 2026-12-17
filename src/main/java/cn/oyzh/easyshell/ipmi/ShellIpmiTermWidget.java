package cn.oyzh.easyshell.ipmi;

import cn.oyzh.easyshell.terminal.ShellStreamTermWidget;

import java.io.IOException;

/**
 * IPMI终端组件
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class ShellIpmiTermWidget extends ShellStreamTermWidget {

    /**
     * 创建Tty连接器
     *
     * @param client IPMI客户端
     * @return Tty连接器
     * @throws IOException IO异常
     */
    public ShellIpmiTtyConnector createTtyConnector(ShellIpmiClient client) throws IOException {
        return new ShellIpmiTtyConnector(client);
    }

    @Override
    public ShellIpmiTtyConnector getTtyConnector() {
        return (ShellIpmiTtyConnector) super.getTtyConnector();
    }
}
