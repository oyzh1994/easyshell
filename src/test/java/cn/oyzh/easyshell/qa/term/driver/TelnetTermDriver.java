package cn.oyzh.easyshell.qa.term.driver;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.qa.term.AbstractTermDriver;
import cn.oyzh.easyshell.telnet.ShellTelnetClient;
import cn.oyzh.easyshell.telnet.ShellTelnetTtyConnector;
import cn.oyzh.fx.tty.TtyStreamConnector;

/**
 * Telnet 协议适配器。
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class TelnetTermDriver extends AbstractTermDriver {

    @Override
    public String id() {
        return "telnet";
    }

    @Override
    public String type() {
        return "telnet";
    }

    @Override
    public boolean matchesType(ShellConnect connect) {
        return connect.isTelnetType();
    }

    @Override
    public Class<? extends ShellBaseClient> clientClass() {
        return ShellTelnetClient.class;
    }

    @Override
    public String ttyName() {
        return "telnet-tty";
    }

    @Override
    public TtyStreamConnector newConnector(ShellBaseClient client) {
        return new ShellTelnetTtyConnector((ShellTelnetClient) client);
    }

    @Override
    public String authLineEnding() {
        return "\r\n";
    }
}
