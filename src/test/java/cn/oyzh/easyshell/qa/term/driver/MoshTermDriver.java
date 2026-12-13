package cn.oyzh.easyshell.qa.term.driver;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.mosh.ShellMoshClient;
import cn.oyzh.easyshell.mosh.ShellMoshTtyConnector;
import cn.oyzh.easyshell.qa.term.AbstractTermDriver;
import cn.oyzh.fx.tty.TtyStreamConnector;

/**
 * Mosh 协议适配器。
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class MoshTermDriver extends AbstractTermDriver {

    @Override
    public String id() {
        return "mosh";
    }

    @Override
    public String type() {
        return "mosh";
    }

    @Override
    public boolean matchesType(ShellConnect connect) {
        return connect.isMoshType();
    }

    @Override
    public Class<? extends ShellBaseClient> clientClass() {
        return ShellMoshClient.class;
    }

    @Override
    public String ttyName() {
        return "mosh-tty";
    }

    @Override
    public TtyStreamConnector newConnector(ShellBaseClient client) {
        return new ShellMoshTtyConnector((ShellMoshClient) client);
    }

    @Override
    public boolean supportsMoshKeys() {
        return true;
    }
}
