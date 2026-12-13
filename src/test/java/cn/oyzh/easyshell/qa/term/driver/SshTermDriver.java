package cn.oyzh.easyshell.qa.term.driver;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.qa.term.AbstractTermDriver;
import cn.oyzh.easyshell.ssh.ShellSSHClient;
import cn.oyzh.easyshell.ssh.ShellSSHTtyConnector;
import cn.oyzh.fx.tty.TtyStreamConnector;

/**
 * SSH 协议适配器。
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class SshTermDriver extends AbstractTermDriver {

    @Override
    public String id() {
        return "ssh";
    }

    @Override
    public String type() {
        return "ssh";
    }

    @Override
    public boolean matchesType(ShellConnect connect) {
        return connect.isSSHType();
    }

    @Override
    public Class<? extends ShellBaseClient> clientClass() {
        return ShellSSHClient.class;
    }

    @Override
    public String ttyName() {
        return "ssh-tty";
    }

    @Override
    public TtyStreamConnector newConnector(ShellBaseClient client) throws Exception {
        return new ShellSSHTtyConnector((ShellSSHClient) client);
    }

    @Override
    public boolean supportsOsc() {
        return true;
    }

    @Override
    public boolean supportsExec() {
        return true;
    }

    @Override
    public boolean supportsServerParser() {
        return true;
    }
}
