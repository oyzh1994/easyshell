package cn.oyzh.easyshell.rlogin;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.system.SystemUtil;
import cn.oyzh.common.thread.DownLatch;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.util.ShellProxyUtil;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;
import org.apache.commons.net.bsd.RLoginClient;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.atomic.AtomicReference;

/**
 * rlogin客户端
 *
 * @author oyzh
 * @since 2025-05-27
 */
public class ShellRLoginClient implements ShellBaseClient {

    /**
     * 客户端
     */
    private RLoginClient client;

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

    /**
     * 构造rlogin客户端
     *
     * @param shellConnect 连接
     */
    public ShellRLoginClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.addStateListener(this.stateListener);
    }

    /**
     * 初始化客户端
     */
    private void initClient() {
        if (this.shellConnect.hostPort() >= 1024) {
            this.client = new PatchedRLoginClient();
        } else {
            this.client = new RLoginClient();
        }
        this.client.setCharset(ShellBaseClient.super.getCharset());
        // 代理处理
        if (this.shellConnect.isEnableProxy()) {
            this.client.setProxy(ShellProxyUtil.initProxy1(this.shellConnect.getProxyConfig()));
        }
    }

    @Override
    public void start(int timeout) throws Throwable {
        if (this.isConnected()) {
            return;
        }
        try {
            this.initClient();
            this.client.setConnectTimeout(timeout);
            this.state.set(ShellConnState.CONNECTING);
            int hostPort = this.shellConnect.hostPort();
            String hostIp = this.shellConnect.hostIp();
            DownLatch latch = DownLatch.of();
            AtomicReference<Throwable> ref = new AtomicReference<>();
            // 丢进线程执行，避免一直卡住
            ThreadUtil.start(() -> {
                try {
                    this.client.connect(hostIp, hostPort);
                } catch (Throwable e) {
                    ref.set(e);
                } finally {
                    latch.countDown();
                }
            });
            // 等待结束
            if (!latch.await(timeout)) {
                this.state.set(ShellConnState.FAILED);
                return;
            }
            // 异常
            if (ref.get() != null) {
                throw ref.get();
            }
            if (this.client.isConnected()) {
                // rlogin 协议协商：未填写用户名或终端类型时以空值协商，凭据认证由 ShellTtyAuthUtil 按是否配置独立处理
                String user = StringUtil.isBlank(this.shellConnect.getUser()) ? "" : this.shellConnect.getUser().trim();
                String termType = StringUtil.isBlank(this.shellConnect.getTermType()) ? "" : this.shellConnect.getTermType();
                this.client.rlogin(user, user, termType);
                this.state.set(ShellConnState.CONNECTED);
                // 添加到状态监听器队列
                ShellClientChecker.push(this);
            } else {
                this.state.set(ShellConnState.FAILED);
            }
        } catch (Throwable ex) {
            JulLog.error("Exception caught", ex);
            JulLog.warn("RLogin client start error", ex);
            this.state.set(ShellConnState.FAILED);
            throw ex;
        } finally {
            // 执行一次gc，快速回收内存
            SystemUtil.gc();
        }
    }

    @Override
    public void close() {
        try {
            if (this.client != null) {
                this.client.disconnect();
                this.client = null;
            }
            this.state.set(ShellConnState.CLOSED);
            this.removeStateListener(this.stateListener);
            //            this.shellConnect = null;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            JulLog.warn("RLogin client close error.", ex);
        }
    }

    @Override
    public boolean isConnected() {
        //        ShellConnState state = ShellBaseClient.super.getState();
        //        if (state != null && !state.isConnected()) {
        //            return false;
        //        }
        return this.client != null && this.client.isConnected();
    }

    @Override
    public ShellConnect getShellConnect() {
        return shellConnect;
    }

    /**
     * 获取输入流
     *
     * @return 输入流
     */
    public InputStream getInputStream() {
        if (this.client != null) {
            return this.client.getInputStream();
        }
        return null;
    }

    /**
     * 获取输出流
     *
     * @return 输出流
     */
    public OutputStream getOutputStream() {
        if (this.client != null) {
            return this.client.getOutputStream();
        }
        return null;
    }

}
