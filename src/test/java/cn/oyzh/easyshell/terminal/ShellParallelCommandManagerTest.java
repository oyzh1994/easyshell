package cn.oyzh.easyshell.terminal;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.fx.tty.TtyTermWidget;
import cn.oyzh.fx.tty.TtyTerminalEngine;
import com.jediterm.core.util.TermSize;
import com.jediterm.terminal.TtyConnector;
import com.jediterm.terminal.ui.settings.FXDefaultSettingsProvider;
import javafx.application.Platform;
import org.junit.After;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 命令并行管理器端到端测试：验证终端用户输入通过广播器同步到其他终端。
 *
 * @author oyzh
 * @since 2026-12-21
 */
public class ShellParallelCommandManagerTest {

    /**
     * 管理器实例
     */
    private final ShellParallelCommandManager manager = ShellParallelCommandManager.getInstance();

    /**
     * 测试终端
     */
    private final List<TtyTermWidget> widgets = new ArrayList<>();

    /**
     * 启动 JavaFX
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(() -> {
                Platform.setImplicitExit(false);
                startup.countDown();
            });
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 清理终端和开关状态
     *
     * @throws Exception 异常
     */
    @After
    public void cleanup() throws Exception {
        this.manager.setEnabled(false);
        this.runFx(() -> {
            for (TtyTermWidget widget : this.widgets) {
                try {
                    widget.close();
                } catch (Throwable ex) {
                    JulLog.error("Exception caught", ex);
                }
            }
        });
        this.widgets.clear();
    }

    /**
     * 关闭时不同步，开启后一个终端的文本/字节输入同步到其他终端，但不回写来源终端
     *
     * @throws Exception 异常
     */
    @Test
    public void broadcastsUserInputFromOneTerminalToOthers() throws Exception {
        FakeConnector connectorA = new FakeConnector();
        FakeConnector connectorB = new FakeConnector();
        FakeConnector connectorC = new FakeConnector();
        this.runFx(() -> {
            this.widgets.add(this.openWidget(connectorA));
            this.widgets.add(this.openWidget(connectorB));
            this.widgets.add(this.openWidget(connectorC));
        });

        // 关闭状态：输入只到达当前终端
        this.runFx(() -> this.widgets.get(0).getTerminalStarter().sendString("ls\r", true));
        assertTrue("来源终端应收到自己的输入", connectorA.awaitWrite("string:ls\r", 3000));
        assertFalse("关闭状态不应广播到其他终端", connectorB.awaitWrite("string:ls\r", 300));

        // 开启状态：文本输入同步到其他终端
        this.manager.setEnabled(true);
        this.runFx(() -> this.widgets.get(0).getTerminalStarter().sendString("pwd\r", true));
        assertTrue("来源终端应收到自己的文本输入", connectorA.awaitWrite("string:pwd\r", 3000));
        assertTrue("其他终端应同步收到文本输入", connectorB.awaitWrite("string:pwd\r", 3000));
        assertTrue("其他终端应同步收到文本输入", connectorC.awaitWrite("string:pwd\r", 3000));

        // 开启状态：字节输入（如 Ctrl+C）同步到其他终端
        this.runFx(() -> this.widgets.get(0).getTerminalStarter().sendBytes(new byte[]{3}, true));
        assertTrue("来源终端应收到自己的字节输入", connectorA.awaitWrite("bytes:[3]", 3000));
        assertTrue("其他终端应同步收到字节输入", connectorB.awaitWrite("bytes:[3]", 3000));
        assertTrue("其他终端应同步收到字节输入", connectorC.awaitWrite("bytes:[3]", 3000));
        assertTrue("来源终端不应重复收到广播", connectorA.countWrite("string:pwd\r") == 1);
    }

    /**
     * 在 JavaFX 线程创建并打开测试终端
     *
     * @param connector 测试连接器
     * @return 终端组件
     */
    private TtyTermWidget openWidget(FakeConnector connector) {
        TestTermWidget widget = new TestTermWidget();
        widget.setEngine(TtyTerminalEngine.JEDITERM);
        widget.setInputListener(this.manager);
        widget.openSession(connector);
        return widget;
    }

    /**
     * 在 JavaFX 线程执行
     *
     * @param action 操作
     * @throws Exception 异常
     */
    private void runFx(Runnable action) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue("JavaFX action timed out", latch.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
    }

    /**
     * 测试用终端组件
     */
    private static final class TestTermWidget extends TtyTermWidget {

        private TestTermWidget() {
            super(new FXDefaultSettingsProvider());
        }

        @Override
        public TtyConnector createTtyConnector() throws IOException {
            throw new UnsupportedOperationException();
        }
    }

    /**
     * 记录写入内容的测试连接器
     */
    private static final class FakeConnector implements TtyConnector {

        /**
         * 写入记录
         */
        private final List<String> writes = new CopyOnWriteArrayList<>();

        /**
         * 是否已关闭
         */
        private volatile boolean closed;

        /**
         * 等待出现指定写入记录
         *
         * @param expected 期望记录
         * @param timeout  超时毫秒
         * @return 是否出现
         * @throws InterruptedException 异常
         */
        private boolean awaitWrite(String expected, long timeout) throws InterruptedException {
            long deadline = System.currentTimeMillis() + timeout;
            while (System.currentTimeMillis() < deadline) {
                if (this.writes.contains(expected)) {
                    return true;
                }
                Thread.sleep(10);
            }
            return this.writes.contains(expected);
        }

        /**
         * 统计写入次数
         *
         * @param expected 指定记录
         * @return 次数
         */
        private int countWrite(String expected) {
            int count = 0;
            for (String write : this.writes) {
                if (write.equals(expected)) {
                    count++;
                }
            }
            return count;
        }

        @Override
        public int read(char[] buf, int offset, int length) {
            return -1;
        }

        @Override
        public void write(byte[] bytes) {
            this.writes.add("bytes:" + java.util.Arrays.toString(bytes));
        }

        @Override
        public void write(String string) {
            this.writes.add("string:" + string);
        }

        @Override
        public boolean isConnected() {
            return !this.closed;
        }

        @Override
        public void resize(TermSize termSize) {
        }

        @Override
        public int waitFor() {
            return 0;
        }

        @Override
        public boolean ready() {
            return true;
        }

        @Override
        public String getName() {
            return "parallel-test";
        }

        @Override
        public void close() {
            this.closed = true;
        }
    }
}
