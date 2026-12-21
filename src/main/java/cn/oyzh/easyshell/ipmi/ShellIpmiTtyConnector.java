package cn.oyzh.easyshell.ipmi;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.fx.tty.TtyStreamConnector;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;

/**
 * IPMI SOL Tty连接器
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class ShellIpmiTtyConnector extends TtyStreamConnector {

    /**
     * 会话输出日志上限（字符数），超出后丢弃最早内容
     */
    private static final int MAX_SESSION_LOG_CHARS = 256 * 1024;

    /**
     * IPMI客户端
     */
    private volatile ShellIpmiClient client;

    /**
     * SOL 终端输出缓存（供导出会话日志）
     */
    private final StringBuilder sessionLog = new StringBuilder();

    /**
     * 构造函数
     *
     * @param client IPMI客户端
     */
    public ShellIpmiTtyConnector(ShellIpmiClient client) {
        super(client.getCharset());
        this.client = client;
    }

    @Override
    public int read(char[] buf, int offset, int length) throws IOException {
        if (this.client == null) {
            return -1;
        }
        if (this.reader == null) {
            this.ready();
        }
        if (this.reader == null) {
            return -1;
        }
        int read = this.reader.read(buf, offset, length);
        if (read > 0) {
            this.appendSessionLog(buf, offset, read);
            this.fireOutput(buf, offset, read);
        }
        return read;
    }

    /**
     * 追加会话输出到日志缓存（超出上限时裁剪最早内容）。
     *
     * @param buf    缓冲区
     * @param offset 偏移
     * @param length 长度
     */
    private synchronized void appendSessionLog(char[] buf, int offset, int length) {
        this.sessionLog.append(buf, offset, length);
        int overflow = this.sessionLog.length() - MAX_SESSION_LOG_CHARS;
        if (overflow > 0) {
            this.sessionLog.delete(0, overflow);
        }
    }

    /**
     * 获取本次 SOL 会话的输出日志。
     *
     * @return 会话输出文本
     */
    public synchronized String getSessionLog() {
        return this.sessionLog.toString();
    }

    @Override
    public void write(String str) throws IOException {
        ShellIpmiClient current = this.client;
        if (current == null) {
            return;
        }
        if (JulLog.isDebugEnabled()) {
            JulLog.debug("shell write : {}", str);
        }
        current.write(str.getBytes(this.charset()));
    }

    @Override
    public void write(byte[] bytes) throws IOException {
        ShellIpmiClient current = this.client;
        if (current == null) {
            return;
        }
        if (JulLog.isDebugEnabled()) {
            JulLog.debug("shell write : {}", new String(bytes, this.charset()));
        }
        current.write(bytes);
    }

    @Override
    public boolean isConnected() {
        ShellIpmiClient current = this.client;
        return current != null && current.isConnected();
    }

    @Override
    public boolean ready() throws IOException {
        if (this.client == null) {
            throw new IOException("ipmi tty connector is closed");
        }
        if (this.reader == null) {
            InputStream input = this.client.getSolInputStream();
            if (input == null) {
                throw new IOException("IPMI SOL console is not available");
            }
            this.reader = new InputStreamReader(input, this.charset());
        }
        return super.ready();
    }

    @Override
    public String getName() {
        return "ipmi-tty";
    }

    @Override
    public synchronized void close() {
        ShellIpmiClient current = this.client;
        if (current == null) {
            return;
        }
        this.client = null;
        IOUtil.close(this.reader);
        this.reader = null;
        super.close();
        // 终端结束（SOL 负载被停用/会话重建）只释放 SOL 控制台，不能关闭共享的 IPMI 客户端：
        // 设备信息等管理操作复用同一客户端与主会话，误关会导致后续刷新全部报 “IPMI client is not connected”
        current.releaseSolConsole();
        // 取代说明：原实现关闭整个共享客户端，现仅释放该终端持有的 SOL 控制台。
        // IOUtil.close(current);
    }

    @Override
    public InputStream input() {
        return null;
    }

    @Override
    public OutputStream output() {
        return null;
    }
}
