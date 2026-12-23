package cn.oyzh.easyshell.wsl;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.system.SystemUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellConnState;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ChangeListener;

import java.io.IOException;
import java.util.List;

/**
 * WSL 客户端，负责校验 WSL 环境并维护连接状态。
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellWslClient implements ShellBaseClient {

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
    private final ChangeListener<ShellConnState> stateListener = (observable, oldValue, newValue) -> ShellBaseClient.super.onStateChanged(newValue);

    @Override
    public ObjectProperty<ShellConnState> stateProperty() {
        return this.state;
    }

    /**
     * 构造 WSL 客户端
     *
     * @param shellConnect 连接
     */
    public ShellWslClient(ShellConnect shellConnect) {
        this.shellConnect = shellConnect;
        this.addStateListener(this.stateListener);
    }

    @Override
    public void start(int timeout) throws IOException {
        if (this.isConnected()) {
            return;
        }
        try {
            this.state.set(ShellConnState.CONNECTING);
            List<String> distributions = ShellWslCommand.listDistributions();
            if (distributions.isEmpty()) {
                throw new IOException("No WSL distribution is installed; run wsl --install first");
            }
            String distribution = this.shellConnect.getHost();
            if (StringUtil.isNotBlank(distribution)) {
                String wanted = distribution.trim();
                boolean exists = distributions.stream().anyMatch(name -> name.equalsIgnoreCase(wanted));
                if (!exists) {
                    throw new IOException("WSL distribution not found: " + wanted);
                }
            }
            this.state.set(ShellConnState.CONNECTED);
        } catch (Throwable ex) {
            this.state.set(ShellConnState.FAILED);
            throw ex;
        } finally {
            SystemUtil.gc();
        }
    }

    @Override
    public void close() {
        try {
            this.state.set(ShellConnState.CLOSED);
            this.removeStateListener(this.stateListener);
        } catch (Exception ex) {
            JulLog.warn("close WSL client failed", ex);
        }
    }

    @Override
    public ShellConnect getShellConnect() {
        return this.shellConnect;
    }

    @Override
    public boolean isConnected() {
        ShellConnState current = this.state.get();
        return current == ShellConnState.CONNECTING || current == ShellConnState.CONNECTED;
    }
}
