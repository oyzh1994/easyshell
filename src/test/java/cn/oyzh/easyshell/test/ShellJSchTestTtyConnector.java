package cn.oyzh.easyshell.test;

import cn.oyzh.fx.tty.TtyStreamConnector;
import com.jcraft.jsch.ChannelShell;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.Charset;

/**
 * ShellJSchTestTtyConnector 测试类。
 *
 * @author oyzh
 * @since 2026-10-22
 */
public class ShellJSchTestTtyConnector extends TtyStreamConnector {

    private ChannelShell shell;

    /**
     * 构造ShellJSchTestTtyConnector实例
     *
     * @param charset 字符集
     */
    public ShellJSchTestTtyConnector(Charset charset) {
        super(charset);
    }

    /**
     * 初始化
     *
     * @param shell Shell
     * @throws IOException 异常
     */
    public void init(ChannelShell shell) throws IOException {
        this.shell = shell;
        this.reader = new InputStreamReader(shell.getInputStream(), this.charset());
        this.writer = new OutputStreamWriter(shell.getOutputStream(), this.charset());
    }

    @Override
    public String getName() {
        return "jsch-test-tty";
    }

    @Override
    public boolean isConnected() {
        return this.shell != null && this.shell.isConnected();
    }

    @Override
    public InputStream input() {
        try {
            return this.shell == null ? null : this.shell.getInputStream();
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    @Override
    public OutputStream output() {
        try {
            return this.shell == null ? null : this.shell.getOutputStream();
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    @Override
    public void close() {
        super.close();
        if (this.shell != null) {
            this.shell.disconnect();
            this.shell = null;
        }
    }
}
