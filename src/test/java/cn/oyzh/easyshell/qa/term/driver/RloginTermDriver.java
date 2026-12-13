package cn.oyzh.easyshell.qa.term.driver;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.qa.term.AbstractTermDriver;
import cn.oyzh.easyshell.rlogin.ShellRLoginClient;
import cn.oyzh.easyshell.rlogin.ShellRLoginTtyConnector;
import cn.oyzh.fx.tty.TtyStreamConnector;

/**
 * RLogin 协议适配器。
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class RloginTermDriver extends AbstractTermDriver {

    @Override
    public String id() {
        return "rlogin";
    }

    @Override
    public String type() {
        return "rlogin";
    }

    @Override
    public boolean matchesType(ShellConnect connect) {
        return connect.isRloginType();
    }

    @Override
    public Class<? extends ShellBaseClient> clientClass() {
        return ShellRLoginClient.class;
    }

    @Override
    public String ttyName() {
        return "rlogin-tty";
    }

    @Override
    public TtyStreamConnector newConnector(ShellBaseClient client) {
        return new ShellRLoginTtyConnector((ShellRLoginClient) client);
    }

    @Override
    public String authLineEnding() {
        return "\r";
    }
}
