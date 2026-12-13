package cn.oyzh.easyshell.qa.term;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.util.ShellClientUtil;

/**
 * 终端协议适配器基类：收敛连接构造与客户端工厂。
 *
 * @author oyzh
 * @since 2026-12-13
 */
public abstract class AbstractTermDriver implements TermDriver {

    /**
     * 测试用主机与端口
     */
    public static final String TEST_HOST = "127.0.0.1:22222";

    @Override
    public ShellConnect newConnect() {
        ShellConnect connect = new ShellConnect();
        connect.setId("qa-term-" + this.id());
        connect.setName("qa-term-" + this.id());
        connect.setType(this.type());
        connect.setHost(TEST_HOST);
        connect.setUser("qa-user");
        connect.setPassword("qa-password");
        connect.setCharset("UTF-8");
        connect.setTermType("xterm-256color");
        connect.setConnectTimeOut(6);
        return connect;
    }

    @Override
    public ShellBaseClient newClient() {
        return ShellClientUtil.newClient(this.newConnect());
    }

    @Override
    public String toString() {
        return this.id();
    }
}
