package cn.oyzh.easyshell.login;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellLoginScript;
import cn.oyzh.easyshell.terminal.ShellTerminalListener;
import cn.oyzh.easyshell.telnet.ShellTelnetClient;
import cn.oyzh.easyshell.telnet.ShellTelnetTtyConnector;
import cn.oyzh.fx.tty.TtyStreamConnector;
import cn.oyzh.fx.tty.TtyTermWidget;
import cn.oyzh.fx.tty.TtyTerminalEngine;
import com.jediterm.terminal.TtyConnector;
import com.jediterm.terminal.ui.settings.FXDefaultSettingsProvider;
import javafx.application.Platform;
import org.jetbrains.annotations.NotNull;
import org.junit.After;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.StringWriter;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 登录脚本管理器端到端测试：验证终端输出经监听器进入引擎并写入连接器。
 *
 * @author oyzh
 * @since 2026-12-21
 */
public class ShellLoginScriptManagerTest {

    /**
     * 管理器实例
     */
    private final ShellLoginScriptManager manager = ShellLoginScriptManager.getInstance();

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
     * 清理终端
     *
     * @throws Exception 异常
     */
    @After
    public void cleanup() throws Exception {
        this.runFx(() -> {
            for (TtyTermWidget widget : this.widgets) {
                try {
                    widget.close();
                } catch (Throwable ignored) {
                }
            }
        });
        this.widgets.clear();
    }

    /**
     * 终端输出命中特征后按规则顺序写入连接器
     *
     * @throws Exception 异常
     */
    @Test
    public void outputTriggersLoginScriptWrites() throws Exception {
        ShellConnect connect = new ShellConnect();
        ShellLoginScript first = new ShellLoginScript();
        first.setPattern("login:");
        first.setContent("root");
        ShellLoginScript second = new ShellLoginScript();
        second.setPattern("Password:");
        second.setContent("secret");
        ShellLoginScriptOptions.setScripts(connect, List.of(first, second));

        FakeStreamConnector connector = new FakeStreamConnector();
        TtyTermWidget widget = this.runFx(() -> {
            TtyTermWidget w = this.createWidget();
            this.manager.prepare(w, connect);
            w.openSession(connector);
            this.widgets.add(w);
            return w;
        });

        connector.emit("login: ");
        // 默认发送回车，内容后追加回车符
        assertTrue("登录特征命中后应发送用户名", connector.awaitWrite("string:root\r", 3000));

        connector.emit("Password:");
        assertTrue("密码特征命中后应发送密码", connector.awaitWrite("string:secret\r", 3000));
        assertEquals(2, connector.writes.size());
        assertTrue(widget != null);
    }

    /**
     * 首条规则顺序与提示顺序不一致、且延时初始检查已执行后，输出仍能触发匹配
     *
     * @throws Exception 异常
     */
    @Test
    public void outputTriggersRegardlessOfOrderAfterDelay() throws Exception {
        ShellConnect connect = new ShellConnect();
        ShellLoginScript password = new ShellLoginScript();
        password.setPattern("Password:");
        password.setContent("secret");
        ShellLoginScript login = new ShellLoginScript();
        login.setPattern("login:");
        login.setContent("root");
        ShellLoginScriptOptions.setScripts(connect, List.of(password, login));

        FakeStreamConnector connector = new FakeStreamConnector();
        this.runFx(() -> {
            TtyTermWidget w = this.createWidget();
            this.manager.prepare(w, connect);
            w.openSession(connector);
            this.widgets.add(w);
        });

        // 等待管理器的延时初始检查执行
        Thread.sleep(400);
        assertTrue("初始检查不应发送内容", connector.writes.isEmpty());

        connector.emit("f09e1470ff08 login: ");
        assertTrue("login 提示应触发 login 规则", connector.awaitWrite("string:root\r", 3000));

        connector.emit("Password: ");
        assertTrue("Password 提示应触发 password 规则", connector.awaitWrite("string:secret\r", 3000));
        assertEquals(2, connector.writes.size());
    }

    /**
     * 无特征规则在会话打开后自动发送
     *
     * @throws Exception 异常
     */
    @Test
    public void emptyPatternSendsAfterSessionOpened() throws Exception {
        ShellConnect connect = new ShellConnect();
        ShellLoginScript script = new ShellLoginScript();
        script.setContent("whoami");
        ShellLoginScriptOptions.setScripts(connect, List.of(script));

        FakeStreamConnector connector = new FakeStreamConnector();
        this.runFx(() -> {
            TtyTermWidget w = this.createWidget();
            this.manager.prepare(w, connect);
            w.openSession(connector);
            this.widgets.add(w);
        });

        assertTrue("无特征规则应在会话打开后发送", connector.awaitWrite("string:whoami\r", 3000));
    }

    /**
     * 未配置登录脚本时不写入任何内容
     *
     * @throws Exception 异常
     */
    @Test
    public void noScriptsWritesNothing() throws Exception {
        ShellConnect connect = new ShellConnect();
        FakeStreamConnector connector = new FakeStreamConnector();
        this.runFx(() -> {
            TtyTermWidget w = this.createWidget();
            this.manager.prepare(w, connect);
            w.openSession(connector);
            this.widgets.add(w);
        });
        connector.emit("login: Password:");
        Thread.sleep(400);
        assertTrue("未配置脚本时不应写入内容", connector.writes.isEmpty());
    }

    /**
     * 登录脚本已响应同一提示时内置认证不再重复输入
     *
     * @throws Exception 异常
     */
    @Test
    public void authSkipsPromptHandledByLoginScript() throws Exception {
        ShellConnect connect = new ShellConnect();
        connect.setUser("rooot");
        connect.setPassword("malware");
        ShellLoginScript login = new ShellLoginScript();
        login.setPattern("login");
        login.setContent("root");
        ShellLoginScript password = new ShellLoginScript();
        password.setPattern("password");
        password.setContent("malware");
        ShellLoginScriptOptions.setScripts(connect, List.of(password, login));

        StringWriter writer = new StringWriter();
        ShellTelnetClient client = new ShellTelnetClient(connect);
        TestTelnetConnector connector = new TestTelnetConnector(client, writer);
        TtyTermWidget widget = this.runFx(() -> {
            TtyTermWidget w = this.createWidget();
            this.manager.prepare(w, connect);
            this.widgets.add(w);
            return w;
        });
        connector.setOutputListener(text -> this.manager.onOutput(widget, text));
        this.manager.onSessionOpened(widget, connector);

        connector.feed("f09e1470ff08 login: ");
        connector.feed("Password: ");
        assertEquals("root\r\nmalware\r\n", writer.toString());
    }

    /**
     * 测试用 Telnet 连接器
     */
    private static final class TestTelnetConnector extends ShellTelnetTtyConnector {

        private TestTelnetConnector(ShellTelnetClient client, StringWriter writer) {
            super(client);
            this.writer = writer;
        }

        private void feed(String text) throws IOException {
            char[] buf = text.toCharArray();
            this.doRead(buf, 0, buf.length);
        }
    }

    /**
     * 在 JavaFX 线程创建测试终端
     *
     * @return 终端组件
     */
    private TtyTermWidget createWidget() {
        TestTermWidget widget = new TestTermWidget();
        widget.setEngine(TtyTerminalEngine.JEDITERM);
        widget.setInputListener(ShellTerminalListener.getInstance());
        return widget;
    }

    /**
     * 在 JavaFX 线程执行并返回结果
     *
     * @param action 操作
     * @param <T>    结果类型
     * @return 结果
     * @throws Exception 异常
     */
    private <T> T runFx(java.util.concurrent.Callable<T> action) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                result.set(action.call());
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
        return result.get();
    }

    /**
     * 在 JavaFX 线程执行
     *
     * @param action 操作
     * @throws Exception 异常
     */
    private void runFx(Runnable action) throws Exception {
        this.runFx(() -> {
            action.run();
            return null;
        });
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
     * 支持手动注入终端输出的测试连接器
     */
    private static final class FakeStreamConnector extends TtyStreamConnector {

        /**
         * 写入记录
         */
        private final List<String> writes = new CopyOnWriteArrayList<>();

        /**
         * 是否已关闭
         */
        private volatile boolean closed;

        private FakeStreamConnector() {
            super(StandardCharsets.UTF_8);
        }

        /**
         * 注入一段终端输出
         *
         * @param text 输出文本
         */
        private void emit(String text) {
            char[] buf = text.toCharArray();
            try {
                this.doRead(buf, 0, buf.length);
            } catch (IOException ex) {
                throw new RuntimeException(ex);
            }
        }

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

        @Override
        public int read(char[] buf, int offset, int length) {
            return -1;
        }

        @Override
        public void write(String str) {
            this.writes.add("string:" + str);
        }

        @Override
        public void write(byte[] bytes) {
            this.writes.add("bytes:" + java.util.Arrays.toString(bytes));
        }

        @Override
        public InputStream input() {
            return new ByteArrayInputStream(new byte[0]);
        }

        @Override
        public OutputStream output() {
            return new ByteArrayOutputStream();
        }

        @Override
        public boolean isConnected() {
            return !this.closed;
        }

        @Override
        public int waitFor() {
            return 0;
        }

        @Override
        public String getName() {
            return "login-script-test";
        }

        @Override
        public Charset charset() {
            return StandardCharsets.UTF_8;
        }

        @Override
        public void close() {
            this.closed = true;
        }
    }
}
