package cn.oyzh.easyshell.qa.term.driver;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.qa.term.AbstractTermDriver;
import cn.oyzh.easyshell.rsh.ShellRshClient;
import cn.oyzh.easyshell.rsh.ShellRshTtyConnector;
import cn.oyzh.fx.tty.TtyStreamConnector;

/**
 * Rsh 协议适配器。
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class RshTermDriver extends AbstractTermDriver {

    @Override
    public String id() {
        return "rsh";
    }

    @Override
    public String type() {
        return "rsh";
    }

    @Override
    public boolean matchesType(ShellConnect connect) {
        return connect.isRshType();
    }

    @Override
    public Class<? extends ShellBaseClient> clientClass() {
        return ShellRshClient.class;
    }

    @Override
    public String ttyName() {
        return "rsh-tty";
    }

    @Override
    public TtyStreamConnector newConnector(ShellBaseClient client) {
        return new ShellRshTtyConnector((ShellRshClient) client);
    }

    @Override
    public boolean supportsRshPty() {
        return true;
    }
}
