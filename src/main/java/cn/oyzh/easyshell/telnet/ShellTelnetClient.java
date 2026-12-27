package cn.oyzh.easyshell.telnet;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.system.SystemUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellClientChecker;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.util.ShellProxyUtil;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;
import org.apache.commons.net.telnet.InvalidTelnetOptionException;
import org.apache.commons.net.telnet.TelnetClient;
import org.apache.commons.net.telnet.TerminalTypeOptionHandler;
import org.apache.commons.net.telnet.WindowSizeOptionHandler;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * telnet客户端
 *
 * @author oyzh
 * @since 2025-04-24
 */
public class ShellTelnetClient implements ShellBaseClient {

    /**
     * 客户端
     */
    private TelnetClient client;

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
     * 构造telnet客户端
     *
     * @param shellConnect 连接
     */
    public ShellTelnetClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.addStateListener(this.stateListener);
    }

    /**
     * 初始化客户端
     */
    private void initClient() {
        this.client = new TelnetClient();
        this.client.setCharset(ShellBaseClient.super.getCharset());
        String termType = this.shellConnect.getTermType();
        if (StringUtil.isNotBlank(termType)) {
            try {
                this.client.addOptionHandler(new TerminalTypeOptionHandler(termType, true, false, true, false));
            } catch (InvalidTelnetOptionException | IOException ex) {
                JulLog.warn("Telnet terminal type handler error.", ex);
            }
        }
        // 代理处理
        if (this.shellConnect.isEnableProxy()) {
            this.client.setProxy(ShellProxyUtil.initProxy1(this.shellConnect.getProxyConfig()));
        }
    }

    @Override
    public void start(int timeout) throws IOException {
        this.initClient();
        this.client.setConnectTimeout(timeout);
        try {
            this.state.set(ShellConnState.CONNECTING);
            this.client.connect(this.shellConnect.hostIp(), this.shellConnect.hostPort());
            if (this.client.isConnected()) {
                this.state.set(ShellConnState.CONNECTED);
                // 添加到状态监听器队列
                ShellClientChecker.push(this);
            } else {
                this.state.set(ShellConnState.FAILED);
            }
        } catch (Throwable ex) {
            JulLog.error("Exception caught", ex);
            JulLog.warn("Telnet client start error.", ex);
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
            this.state.removeListener(this.stateListener);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            JulLog.warn("Telnet client close error.", ex);
        }
    }

    /**
     * telnet窗口大小处理器
     */
    private WindowSizeOptionHandler sizeHandler;

    /**
     * 设置终端大小
     *
     * @param cols 列
     * @param rows 行
     */
    public void setPtySize(int cols, int rows) {
        try {
            // 删除旧的
            if (this.sizeHandler != null) {
                this.client.deleteOptionHandler(this.sizeHandler.getOptionCode());
                this.sizeHandler = null;
            }
            this.sizeHandler = new WindowSizeOptionHandler(cols, rows, true, true, true, true);
            this.client.addOptionHandler(this.sizeHandler);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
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
