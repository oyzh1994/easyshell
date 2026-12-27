package cn.oyzh.easyshell.vnc;

import cn.oyzh.common.log.JulLog;
// 连接后强制 GC 已停用，详见 start() 末尾说明
// import cn.oyzh.common.system.SystemUtil;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.fx.vnc.EncodingType;
import cn.oyzh.fx.vnc.LocalMouseCursorShape;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;
import org.jfxvnc.net.rfb.VncConnection;
import org.jfxvnc.net.rfb.codec.ProtocolState;
import org.jfxvnc.net.rfb.render.ProtocolConfiguration;
import org.jfxvnc.net.rfb.render.RenderProtocol;
import org.jfxvnc.ui.service.VncRenderService;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * vnc客户端（基于org.jfxvnc:jfxvnc 2.x）
 *
 * @author oyzh
 * @since 2025-05-23
 */
public class ShellVNCClient implements ShellBaseClient {

    /**
     * 空渲染组件
     */
    public static final VncRenderService NO_OP = new ShellVNCRenderService();

    /**
     * vnc连接
     */
    private ShellVNCConnection connection;

    /**
     * 渲染组件
     */
    private RenderProtocol renderProtocol;

    /**
     * 连接
     */
    private final ShellConnect shellConnect;

    /**
     * 连接状态
     */
    private final SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>(ShellConnState.NOT_INITIALIZED);

    /**
     * 当前状态监听器
     */
    private final ChangeListener<ShellConnState> stateListener = (state1, state2, state3) -> ShellBaseClient.super.onStateChanged(state3);

    @Override
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

    public ShellVNCClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.addStateListener(this.stateListener);
    }

    /**
     * 初始化客户端
     */
    protected void initClient() {
        // 渲染组件，不能为null
        if (this.renderProtocol == null) {
            this.setRenderProtocol(NO_OP);
        }
        // 创建连接：2.x 中连接与渲染服务共用同一份配置，clientCursor 等属性改动才能生效
        if (this.renderProtocol instanceof VncRenderService service) {
            this.connection = new ShellVNCConnection(service.getConfiguration());
        } else {
            this.connection = new ShellVNCConnection();
        }
        // 处理代理（initHandler 钩子在 pipeline 前置代理处理器）
        if (this.shellConnect.isEnableProxy()) {
            this.connection.setProxyConfig(this.shellConnect.getProxyConfig());
        }
        // 设置渲染组件
        this.connection.setRenderProtocol(this.renderProtocol);
        // 错误处理
        this.connection.addFaultListener(ex -> JulLog.error("vnc connection error", ex));
        // 配置
        ProtocolConfiguration config = this.connection.getConfiguration();
        // 基础属性
        config.setShared(true);
        config.setDesktopSize(true);
        // 编码设置：按连接配置页选中的编码生效，Raw/CopyRect 始终开启作为兜底
        this.applyEncoding(config);
        // 光标设置：按连接配置页选中的光标形状决定本地/服务端光标
        this.applyCursor(config);
        // ssl模式
        if (this.shellConnect.isSSLMode()) {
            config.setSsl(true);
        }
        config.setHost(this.shellConnect.hostIp());
        config.setPort(this.shellConnect.hostPort());
        config.setPassword(this.shellConnect.getPassword());
    }

    /**
     * 应用编码设置：选中的编码开关置 true，其余常见编码关闭；Raw 与 CopyRect 始终开启兜底。
     * jfxvnc 2.x 没有 Tight 开关，降级为 ZRLE。
     *
     * @param config 协议配置
     */
    private void applyEncoding(ProtocolConfiguration config) {
        EncodingType encoding = EncodingType.ofName(this.shellConnect.getExtra("encoding"));
        config.setRawEnc(true);
        config.setCopyRectEnc(true);
        config.setZrleEnc(encoding == EncodingType.ZRLE || encoding == EncodingType.TIGHT);
        config.setZlibEnc(encoding == EncodingType.ZLIB);
        config.setHextileEnc(encoding == EncodingType.HEXTILE);
        config.setRreEnc(encoding == EncodingType.RRE);
    }

    /**
     * 应用光标设置：NO_CURSOR 走服务端光标，其余形状走客户端光标。
     *
     * @param config 协议配置
     */
    private void applyCursor(ProtocolConfiguration config) {
        LocalMouseCursorShape cursor = LocalMouseCursorShape.ofCursorName(this.shellConnect.getExtra("cursor"));
        config.setClientCursor(cursor != LocalMouseCursorShape.NO_CURSOR);
    }

    @Override
    public void start(int timeout) throws Exception {
        if (this.isConnected()) {
            return;
        }
        this.initClient();
        try {
            this.state.set(ShellConnState.CONNECTING);
            CompletableFuture<VncConnection> future = this.connection.connect();
            future.get(timeout, TimeUnit.MILLISECONDS);
            if (this.isConnected()) {
                this.state.set(ShellConnState.CONNECTED);
                // 添加到状态监听器队列
                ShellClientChecker.push(this);
            } else {
                this.state.set(ShellConnState.FAILED);
            }
        } catch (Throwable ex) {
            JulLog.error("vnc connect failed", ex);
            this.state.set(ShellConnState.FAILED);
            throw ex;
        }
        // 旧代码：连接后同步 Full GC（SystemUtil.gc()），会 stop-the-world 卡住 FX 线程，
        // 且 VNC 首帧大图刚分配，叠加造成连接后停顿数秒；交由 JVM 自动回收，不再强制 GC
    }

    @Override
    public void close() {
        try {
            if (this.connection != null) {
                this.connection.disconnect();
                this.connection = null;
            }
            this.renderProtocol = null;
            this.state.set(ShellConnState.CLOSED);
            this.removeStateListener(this.stateListener);
            this.stateProperty().unbind();
        } catch (Exception ex) {
            JulLog.error("vnc close failed", ex);
        }
    }

    @Override
    public ShellConnect getShellConnect() {
        return shellConnect;
    }

    @Override
    public boolean isConnected() {
        if (this.connection == null || !this.connection.isConnected()) {
            return false;
        }
        ProtocolState state1 = this.getProtocolState();
        if (state1 == null) {
            return false;
        }
        // 部分状态等待一段时间
        long start = System.currentTimeMillis();
        while (state1 == ProtocolState.CLOSED
                || state1 == ProtocolState.SECURITY_STARTED
                || state1 == ProtocolState.HANDSHAKE_STARTED) {
            JulLog.info("ProtocolState:{}", state1);
            // 超时
            long now = System.currentTimeMillis();
            if (now - start > 1500) {
                return false;
            }
            // 等待一段时间
            ThreadUtil.sleep(5);
            // 获取新状态
            state1 = this.getProtocolState();
        }
        JulLog.info("ProtocolState:{}", state1);
        return state1 != ProtocolState.SECURITY_FAILED;
    }

    /**
     * 获取Protocol状态。
     *
     * @return 处理结果。
     */
    public ProtocolState getProtocolState() {
        if (this.renderProtocol instanceof VncRenderService service) {
            // 2.x 移除了 getProtocolState()，改用只读属性
            return service.protocolStateProperty().get();
        }
        return null;
    }

    /**
     * 设置RenderProtocol。
     *
     * @param renderProtocol 参数 renderProtocol。
     */
    public void setRenderProtocol(RenderProtocol renderProtocol) {
        this.renderProtocol = renderProtocol;
    }
}
