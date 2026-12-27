package cn.oyzh.easyshell.tabs.ipmi;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.ipmi.IpmiDiagnosis;
import cn.oyzh.easyshell.ipmi.ShellIpmiClient;
import cn.oyzh.easyshell.tabs.ShellParentTabController;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.beans.value.ChangeListener;
import javafx.event.Event;
import javafx.fxml.FXML;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * IPMI 标签页控制器：管理连接生命周期并承载终端、设备两个子标签页。
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class ShellIpmiTabController extends ShellParentTabController {

    /**
     * 终端子标签页控制器
     */
    @FXML
    private ShellIpmiTermTabController termTabController;

    /**
     * 设备子标签页控制器
     */
    @FXML
    private ShellIpmiDeviceTabController deviceTabController;

    /**
     * IPMI客户端
     */
    private volatile ShellIpmiClient client;

    /**
     * 客户端状态监听器
     */
    private ChangeListener<ShellConnState> stateListener;

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellIpmiClient getClient() {
        return this.client;
    }

    /**
     * 获取连接
     *
     * @return 连接
     */
    public ShellConnect shellConnect() {
        return this.client.getShellConnect();
    }

    /**
     * 初始化
     *
     * @param connect 连接
     */
    public void init(ShellConnect connect) {
        this.client = ShellClientUtil.newClient(connect);
        this.attachStateListener(this.client);
        StageManager.showMask(this.getWindow(), () -> {
            try {
                if (!this.client.isConnected()) {
                    this.client.start();
                }
                if (ThreadUtil.isInterrupted()) {
                    return;
                }
                if (!this.client.isConnected()) {
                    this.client.close();
                    MessageBox.warn(I18nHelper.connectFail()
                            + " errCode: " + this.client.getLastErrorCode()
                            + " errLocation: " + this.client.getLastErrorLocation()
                            + "\n" + IpmiDiagnosis.advice(this.client.getLastError()), this.getWindow());
                    this.closeTab();
                    return;
                }
                // 收起左侧
                this.hideLeft();
                // 初始化子标签页
                FXUtil.runWait(() -> {
                    // 与顶层标签顺序一致：先初始化服务器页，再初始化终端页
                    if (this.deviceTabController != null) {
                        this.deviceTabController.init(this.client);
                    }
                    if (this.termTabController != null) {
                        this.termTabController.init(this.client);
                    }
                });
            } catch (Throwable ex) {
                if (!ThreadUtil.isInterrupted()) {
                    // 取代说明：原直接弹出异常堆栈；现按 IPMI 诊断类别显示排查建议，保留日志便于定位
                    JulLog.error("Exception caught", ex);
                    Throwable cause = this.client != null && this.client.getLastError() != null
                            ? this.client.getLastError() : ex;
                    MessageBox.warn(I18nHelper.connectFail() + "\n" + IpmiDiagnosis.advice(cause), this.getWindow());
                }
                this.closeTab();
            }
        }, this::closeTab);
    }

    /**
     * 监听客户端状态
     *
     * @param client 客户端
     */
    private void attachStateListener(ShellIpmiClient client) {
        if (client == null) {
            return;
        }
        this.stateListener = (observableValue, oldState, newState) -> {
            if (newState == ShellConnState.INTERRUPTED) {
                MessageBox.warn(ShellI18nHelper.connectSuspended(client.connectName()), this.getWindow());
            }
        };
        client.addStateListener(this.stateListener);
    }

    /**
     * 替换客户端：终端刷新重连后同步给设备子标签页。
     *
     * @param oldClient 旧客户端
     * @param newClient 新客户端
     */
    public void replaceClient(ShellIpmiClient oldClient, ShellIpmiClient newClient) {
        if (oldClient != null && oldClient != newClient && this.stateListener != null) {
            oldClient.removeStateListener(this.stateListener);
        }
        this.client = newClient;
        this.attachStateListener(newClient);
        if (this.deviceTabController != null) {
            this.deviceTabController.replaceClient(newClient);
        }
    }

    /**
     * 执行会话片段
     *
     * @param content 片段内容
     * @throws IOException io异常
     */
    public void runSnippet(String content) throws IOException {
        if (this.termTabController != null) {
            this.termTabController.runSnippet(content);
        }
    }

    @Override
    public List<? extends RichTabController> getSubControllers() {
        List<RichTabController> controllers = new ArrayList<>();
        if (this.deviceTabController != null) {
            controllers.add(this.deviceTabController);
        }
        if (this.termTabController != null) {
            controllers.add(this.termTabController);
        }
        return controllers;
    }

    @Override
    public void onTabClosed(Event event) {
        try {
            super.onTabClosed(event);
        } finally {
            ShellIpmiClient current = this.client;
            if (current != null && this.stateListener != null) {
                current.removeStateListener(this.stateListener);
            }
            IOUtil.closeAsync(current);
        }
    }
}
