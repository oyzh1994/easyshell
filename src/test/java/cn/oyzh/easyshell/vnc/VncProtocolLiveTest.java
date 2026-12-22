package cn.oyzh.easyshell.vnc;

import org.jfxvnc.net.rfb.VncConnection;
import org.jfxvnc.net.rfb.codec.ProtocolState;
import org.jfxvnc.net.rfb.codec.decoder.ServerDecoderEvent;
import org.jfxvnc.net.rfb.codec.encoder.InputEventListener;
import org.jfxvnc.net.rfb.render.ConnectInfoEvent;
import org.jfxvnc.net.rfb.render.DefaultProtocolConfiguration;
import org.jfxvnc.net.rfb.render.ProtocolConfiguration;
import org.jfxvnc.net.rfb.render.RenderCallback;
import org.jfxvnc.net.rfb.render.RenderProtocol;
import org.jfxvnc.net.rfb.render.rect.ImageRect;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Arrays;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * jfxvnc 2.0 协议连通回归测试（live）。
 *
 * <p>连接本地 Docker VNC 容器（easyshell-vnc，127.0.0.1:5900，密码 123456），
 * 走完整的 RFB 3.8 握手 + VNC Auth + 帧缓冲接收流程，验证复活后的 jfxvnc 2.0
 * 协议栈可用。容器未启动或端口不通时自动跳过，不导致构建失败。</p>
 *
 * <p>测试同时验证加载的是 fx-vnc 里的补丁类（而非 jfxvnc 原版 jar），
 * 确保代理钩子等修复在运行时真正生效。</p>
 *
 * @author oyzh
 * @since 2026-12-22
 */
public class VncProtocolLiveTest {

    /**
     * 测试容器地址
     */
    private static final String HOST = "127.0.0.1";

    /**
     * 测试容器 VNC 端口
     */
    private static final int PORT = 5900;

    /**
     * 测试容器密码
     */
    private static final String PASSWORD = "123456";

    /**
     * 容器可达性检查：不通则跳过整个类
     */
    @BeforeClass
    public static void requireContainer() {
        boolean reachable = false;
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(HOST, PORT), 1500);
            reachable = true;
        } catch (Exception ignored) {
            // 容器未启动，跳过
        }
        Assume.assumeTrue("VNC 测试容器未运行（" + HOST + ":" + PORT + "），跳过 live 测试", reachable);
    }

    /**
     * 无头渲染器：只统计帧与连接信息，不依赖 JavaFX 场景图
     */
    private static class HeadlessRender implements RenderProtocol {

        private final CountDownLatch connected = new CountDownLatch(1);

        private final AtomicReference<ConnectInfoEvent> info = new AtomicReference<>();

        private final AtomicInteger rectCount = new AtomicInteger();

        private final AtomicReference<Throwable> fault = new AtomicReference<>();

        @Override
        public void render(ImageRect rect) {
            this.rectCount.incrementAndGet();
            this.connected.countDown();
        }

        @Override
        public void renderComplete(RenderCallback callback) {
            // 首帧通过 render 计数即可
        }

        @Override
        public void eventReceived(ServerDecoderEvent event) {
            if (event instanceof ConnectInfoEvent infoEvent) {
                this.info.set(infoEvent);
            }
        }

        @Override
        public void exceptionCaught(Throwable t) {
            this.fault.set(t);
            this.connected.countDown();
        }

        @Override
        public void stateChanged(ProtocolState state) {
            // 不关心状态细节
        }

        @Override
        public void registerInputEventListener(InputEventListener listener) {
            // 无头测试不发送输入
        }
    }

    /**
     * 完整握手 + 认证 + 帧接收，并确认加载的是补丁类
     */
    @Test
    public void connectsAuthenticatesAndReceivesFramebuffer() throws Exception {
        ProtocolConfiguration config = new DefaultProtocolConfiguration();
        config.setHost(HOST);
        config.setPort(PORT);
        config.setPassword(PASSWORD);
        HeadlessRender render = new HeadlessRender();
        VncConnection connection = new VncConnection(r -> {
            Thread thread = new Thread(r);
            thread.setName("vnc-live-test");
            thread.setDaemon(true);
            return thread;
        }, config);
        connection.setRenderProtocol(render);
        try {
            connection.connect().get(15, TimeUnit.SECONDS);
            assertTrue("应收到首帧或渲染回调", render.connected.await(15, TimeUnit.SECONDS));
            assertTrue("渲染过程不应抛异常: " + render.fault.get(), render.fault.get() == null);

            ConnectInfoEvent info = render.info.get();
            assertNotNull("应收到 ConnectInfoEvent", info);
            assertTrue("帧宽应大于 0，实际 " + info.frameWidth(), info.frameWidth() > 0);
            assertTrue("帧高应大于 0，实际 " + info.frameHeight(), info.frameHeight() > 0);
            assertTrue("应收到画面矩形，实际 " + render.rectCount.get() + " 个", render.rectCount.get() > 0);
            assertEquals("RFB 主版本应为 3", 3, info.rfbProtocol().majorVersion());
            assertEquals("RFB 次版本应为 8", 8, info.rfbProtocol().minorVersion());

            // 关键：确认加载的是 fx-vnc 补丁类（具备 initHandler 钩子），而非 jfxvnc 原版 jar
            boolean hasInitHandler = Arrays.stream(VncConnection.class.getDeclaredMethods())
                    .anyMatch(m -> m.getName().equals("initHandler"));
            assertTrue("运行时应加载 fx-vnc 补丁类（含 initHandler 钩子）", hasInitHandler);
        } finally {
            connection.close();
        }
    }
}
