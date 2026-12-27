package cn.oyzh.easyshell.test;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.easyshell.ssh.ShellSSHClient;
import cn.oyzh.fx.tty.TtyStreamConnector;
import com.jcraft.jsch.ChannelShell;
import net.schmizz.sshj.connection.channel.direct.Session;
import org.mosh4j.core.MoshTerminalFrontend;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

/**
 * Shell 测试用的 TTY 连接器
 *
 * @author oyzh
 * @since 2025-03-04
 */
public class ShellTestTtyConnector extends TtyStreamConnector {

    /**
     * ssh客户端
     */
    private ShellSSHClient client;

    //    private InputStreamReader shellReader;
    //
    //    private OutputStreamWriter shellWriter;

    private Session.Shell shell;

    /**
     * 初始化
     *
     * @param shell Shell
     * @throws IOException 异常
     */
    public void init(Session.Shell shell) throws IOException {
        this.shell = shell;
        this.reader = new InputStreamReader(shell.getInputStream(), this.charset());
        this.writer = new OutputStreamWriter(shell.getOutputStream(), this.charset());
    }

    private MoshTerminalFrontend frontend;

    private final BlockingQueue<byte[]> dataQueue = new ArrayBlockingQueue<>(1000);

    /**
     * 初始化
     *
     * @param frontend 前端
     * @throws IOException 异常
     */
    public void init(MoshTerminalFrontend frontend) throws IOException {
        this.frontend = frontend;
        Thread reader = new Thread(() -> {
            try {
                while (frontend.isRunning()) {
                    // 从 mosh4j 获取数据 (等待最多 100ms)
                    byte[] data = frontend.takeHostBytes(100);
                    if (data != null && data.length > 0) {
                        // 将数据放入队列，供 JediTerm 主线程消费
                        dataQueue.offer(data);
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        reader.setDaemon(true);
        reader.start();

    }

    private InputStream in;
    private OutputStream out;

    /**
     * 初始化
     *
     * @param out 参数
     * @param in 参数
     * @throws IOException 异常
     */
    public void init(OutputStream out, InputStream in) throws IOException {
        this.in = in;
        this.out = out;
        this.reader = new InputStreamReader(in, this.charset());
        this.writer = new OutputStreamWriter(out, this.charset());
    }

    /**
     * 初始化
     *
     * @param out 参数
     * @throws IOException 异常
     */
    public void init(OutputStream out) throws IOException {
        this.out = out;
        this.writer = new OutputStreamWriter(out, this.charset());
    }

    /**
     * 初始化
     *
     * @param in 参数
     * @throws IOException 异常
     */
    public void init(InputStream in) throws IOException {
        this.in = in;
        this.reader = new InputStreamReader(in, this.charset());
        this.writer = new OutputStreamWriter(out, this.charset());
    }

    private ChannelShell shell1;

    /**
     * 初始化
     *
     * @param shell Shell
     * @throws IOException 异常
     */
    public void init(ChannelShell shell) throws IOException {
        this.shell1 = shell;
        this.reader = new InputStreamReader(shell.getInputStream(), this.charset());
        this.writer = new OutputStreamWriter(shell.getOutputStream(), this.charset());
    }

    private org.apache.sshd.client.channel.ChannelShell shell2;

    /**
     * 初始化
     *
     * @param shell Shell
     * @throws IOException 异常
     * @throws InterruptedException 异常
     */
    public void init(org.apache.sshd.client.channel.ChannelShell shell) throws IOException, InterruptedException {
        this.shell2 = shell;
        ThreadUtil.sleep(200);
        this.reader = new InputStreamReader(shell.getInvertedOut(), this.charset());
        this.writer = new OutputStreamWriter(shell.getInvertedIn(), this.charset());
    }

    //    public ShellTestTtyConnector(PtyProcess process, Charset charset, List<String> commandLines) {
    //        super(process, charset, commandLines);
    //    }

    /**
     * 构造ShellTestTtyConnector实例
     *
     * @param charset 字符集
     */
    public ShellTestTtyConnector(Charset charset) {
        super(charset);
    }

    @Override
    public String getName() {
        return "test-tty";
    }

    @Override
    public int read(char[] buf, int offset, int length) throws IOException {
        if (frontend == null) {
            //            int len;
            //            if (this.shellReader == null) {
            //                len = super.read(buf, offset, length);
            //            } else {
            //                len = this.shellReader.read(buf, offset, length);
            //            }
            //            if (len > 0) {
            //                return this.doRead(buf, offset, len);
            //            }
            return super.read(buf, offset, length);
        } else {
            // 这个方法会被 JediTerm 的渲染循环持续调用，以获取数据
            try {
                // 尝试从队列中取出一批数据 (等待最多 50ms)
                byte[] data = dataQueue.poll();
                if (data == null) {
                    return 0; // 没有新数据
                }

                // 将字节数据转换为字符，并填入 buf 数组
                String chunk = new String(data, StandardCharsets.UTF_8);
                int charsToCopy = Math.min(chunk.length(), length);
                chunk.getChars(0, charsToCopy, buf, offset);
                return charsToCopy;
            } catch (Exception e) {
                throw new IOException("Error reading from Mosh", e);
            }
        }
    }

    // private Runnable reset;
    //
    // public Runnable getReset() {
    //     return reset;
    // }
    //
    // public void setReset(Runnable reset) {
    //     this.reset = reset;
    // }

    @Override
    public void write(String str) throws IOException {
        // if (str.equals("reset--1")) {
        //     // reset.run();
        //
        //     try {
        //         // shell1.resetPty("xterm");
        //     } catch (Exception e) {
        //         throw new RuntimeException(e);
        //     }
        //     return;
        // }
        JulLog.warn("shell write : {}", str);
        // super.write(str);

        if (frontend != null) {
            frontend.sendUserInput(str.getBytes(this.charset()));
        } else {
            //            this.shellWriter.write(str);
            //            this.shellWriter.flush();
            super.write(str);
        }
    }

    @Override
    public void write(byte[] bytes) throws IOException {
        if (frontend != null) {
            frontend.sendUserInput(bytes);
        } else {
            super.write(bytes);
        }
    }

    @Override
    public boolean isConnected() {
        return true;
    }

    @Override
    public void close() {
        super.close();
        IOUtil.close(this.client);
        this.client = null;
        //        if (this.shellReader != null) {
        //            IOUtil.close(this.shellReader);
        //            this.shellReader = null;
        //        }
        //        if (this.shellWriter != null) {
        //            IOUtil.close(this.shellWriter);
        //            this.shellWriter = null;
        //        }
    }

    @Override
    protected int doRead(char[] buf, int offset, int len) throws IOException {
        super.doRead(buf, offset, len);
        String str = new String(buf, offset, len);
        if (this.client != null) {
            ThreadUtil.start(() -> this.client.resolveWorkerDir(str));
        }
        return len;
    }

    @Override
    public InputStream input() {
        try {
            if (this.shell1 != null) {
                return this.shell1.getInputStream();
            }
            if (this.shell2 != null) {
                return this.shell2.getInvertedOut();
            }
            if (this.shell != null) {
                return this.shell.getInputStream();
            }
            return this.in;
        } catch (IOException ex) {
            JulLog.error("Exception caught", ex);
        }
        return null;
    }

    @Override
    public OutputStream output() {
        try {
            if (this.shell1 != null) {
                return this.shell1.getOutputStream();
            }
            if (this.shell2 != null) {
                return this.shell2.getInvertedIn();
            }
            if (this.shell != null) {
                return this.shell.getOutputStream();
            }
            return this.out;
        } catch (IOException ex) {
            JulLog.error("Exception caught", ex);
        }
        return null;
    }
}
