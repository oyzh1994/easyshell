package cn.oyzh.easyshell.telnet;

import cn.oyzh.common.util.IOUtil;
import cn.oyzh.easyshell.login.ShellLoginScriptManager;
import cn.oyzh.easyshell.terminal.ShellTtyAuthUtil;
import cn.oyzh.fx.tty.TtyStreamConnector;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;

/**
 * telnet终端tty连接器
 *
 * @author oyzh
 * @since 2025-04-24
 */
public class ShellTelnetTtyConnector extends TtyStreamConnector {

    /**
     * telnet客户端
     */
    private volatile ShellTelnetClient client;

    /**
     * 获取telnet客户端
     *
     * @return telnet客户端
     */
    public ShellTelnetClient getClient() {
        return client;
    }

    /**
     * 构造telnet终端tty连接器
     *
     * @param client telnet客户端
     */
    public ShellTelnetTtyConnector(ShellTelnetClient client) {
        super(client.getCharset());
        this.client = client;
    }

    private final ShellTtyAuthUtil authUtil = new ShellTtyAuthUtil();

    @Override
    protected int doRead(char[] buf, int offset, int len) throws IOException {
        ShellLoginScriptManager scripts = ShellLoginScriptManager.getInstance();
        scripts.beginOutputDispatch();
        boolean scriptWrote;
        try {
            super.doRead(buf, offset, len);
        } finally {
            scriptWrote = scripts.endOutputDispatch();
        }
        // 登录脚本已响应本次输出时不再重复自动认证，避免同一提示被输入两次
        if (scriptWrote) {
            return len;
        }
        ShellTelnetClient current = this.client;
        if (current == null) {
            return len;
        }
        this.authUtil.authenticate(buf, offset, len,
                current.getShellConnect().getUser(),
                current.getShellConnect().getPassword(),
                this.writer, "\r\n");
        return len;
    }

    /**
     * 写入终端数据，将孤立回车补全为 CRLF。
     *
     * <p>Commons Net 的 {@code TelnetOutputStream} 对以 {@code \r} 结尾的数据会延迟到下次写入时
     * 才补发 {@code \n}；若期间夹杂 Telnet 选项协商命令，服务端会把延迟的 {@code \n} 误判为
     * 单独换行，导致登录脚本发送的用户名/密码被多出一个空行而认证失败。</p>
     *
     * @param str 写入内容
     * @throws IOException IO 异常
     */
    @Override
    public void write(String str) throws IOException {
        if (str == null || str.indexOf('\r') < 0) {
            super.write(str);
            return;
        }
        StringBuilder builder = new StringBuilder(str.length() + 4);
        for (int i = 0; i < str.length(); i++) {
            char ch = str.charAt(i);
            builder.append(ch);
            if (ch == '\r' && (i + 1 >= str.length() || str.charAt(i + 1) != '\n')) {
                builder.append('\n');
            }
        }
        super.write(builder.toString());
    }

    @Override
    public boolean isConnected() {
        return this.client != null && this.client.isConnected();
    }

    @Override
    public boolean ready() throws IOException {
        if (this.client == null) {
            throw new IOException("telnet tty connector is closed");
        }
        if (this.reader == null) {
            this.reader = new InputStreamReader(this.client.getInputStream(), this.charset());
            this.writer = new OutputStreamWriter(this.client.getOutputStream(), this.charset());
        }
        return super.ready();
    }

    @Override
    public String getName() {
        return "telnet-tty";
    }

    @Override
    public synchronized void close() {
        if (this.client == null) {
            return;
        }
        ShellTelnetClient current = this.client;
        this.client = null;
        IOUtil.close(current);
        super.close();
    }

    @Override
    public InputStream input() {
        return this.client == null ? null : this.client.getInputStream();
    }

    @Override
    public OutputStream output() {
        return this.client == null ? null : this.client.getOutputStream();
    }
}
