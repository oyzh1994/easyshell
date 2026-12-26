package cn.oyzh.easyshell.etcdv3;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.terminal.etcdv3.EtcdV3TerminalPane;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
import cn.oyzh.fx.terminal.util.TerminalManager;
import javafx.application.Platform;
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * etcdv3 终端真实集成测试（需本地 127.0.0.1:2379 运行 etcdv3）
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class EtcdV3TerminalIntegrationTest {

    /**
     * 测试用键前缀
     */
    private static final String PREFIX = "easyshell-terminal-test/";

    /**
     * 客户端
     */
    private ShellEtcdV3Client client;

    /**
     * 检查本地etcdv3是否可用
     *
     * @return 是否可用
     */
    private static boolean available() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", 2379), 800);
            return true;
        } catch (IOException ex) {
            return false;
        }
    }

    /**
     * 初始化
     */
    @Before
    public void setUp() throws Exception {
        Assume.assumeTrue("本地 etcdv3(127.0.0.1:2379) 未运行，跳过集成测试", available());
        JavaFxToolkitSupport.ensureStarted();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ETCDV3);
        connect.setName("etcdv3-terminal-test");
        connect.setHost("127.0.0.1:2379");
        this.client = new ShellEtcdV3Client(connect);
        this.client.start(3000);
        this.client.deletePrefix(PREFIX);
    }

    /**
     * 清理
     */
    @After
    public void tearDown() {
        if (this.client != null) {
            if (this.client.isConnected()) {
                try {
                    this.client.deletePrefix(PREFIX);
                } catch (Exception ignored) {
                }
            }
            this.client.close();
        }
    }

    /**
     * 校验终端执行真实 etcdv3 命令、错误提示与帮助补全注册
     *
     * @throws Throwable 异常
     */
    @Test
    public void terminalEvaluatesCommands() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            EtcdV3TerminalPane pane = null;
            try {
                pane = new EtcdV3TerminalPane();
                pane.initNode();
                pane.init(this.client);
                // 终端名称与命令注册
                assertNotNull(TerminalManager.findHandler(EtcdV3TerminalPane.TERMINAL_NAME, "help"));
                // put
                TerminalExecuteResult put = pane.eval("put " + PREFIX + "term hello");
                assertTrue(put.isSuccess());
                assertTrue(String.valueOf(put.getResult()).contains("OK"));
                // get
                TerminalExecuteResult get = pane.eval("get " + PREFIX + "term");
                assertTrue(get.isSuccess());
                assertTrue(String.valueOf(get.getResult()).contains("hello"));
                // ls
                TerminalExecuteResult ls = pane.eval("ls " + PREFIX);
                assertTrue(ls.isSuccess());
                assertTrue(String.valueOf(ls.getResult()).contains(PREFIX + "term"));
                // 帮助
                TerminalExecuteResult help = pane.eval("help put");
                assertTrue(help.isSuccess());
                assertTrue(String.valueOf(help.getResult()).contains("--ttl"));
                // 未知命令
                TerminalExecuteResult unknown = pane.eval("no-such-command");
                assertFalse(unknown.isSuccess());
                assertTrue(unknown.getErrMsg(), unknown.getErrMsg().contains("Unknown command"));
                // 写入后键真实存在
                assertNotNull(this.client.get(PREFIX + "term"));
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                if (pane != null) {
                    pane.destroy();
                }
                done.countDown();
            }
        });
        assertTrue(done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
    }
}