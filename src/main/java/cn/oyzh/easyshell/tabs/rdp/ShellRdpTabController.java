package cn.oyzh.easyshell.tabs.rdp;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.system.OSUtil;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.rdp.ShellRDPClient;
import cn.oyzh.easyshell.tabs.ShellBaseTabController;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.fx.rdp.RdpView;
import cn.oyzh.i18n.I18nHelper;
import javafx.beans.value.ChangeListener;
import javafx.event.Event;
import javafx.fxml.FXML;

/**
 * rdp组件
 *
 * @author oyzh
 * @since 2025-03-05
 */
public class ShellRdpTabController extends ShellBaseTabController {

    /**
     * rdp视图
     */
    @FXML
    private RdpView rdpView;

    /**
     * rdp客户端
     */
    private ShellRDPClient client;

    /**
     * 标签页选中状态监听
     */
    private ChangeListener<Boolean> keyboardCaptureListener;

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellRDPClient client() {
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
     * @param shellConnect 连接
     */
    public void init(ShellConnect shellConnect) {
        this.client = ShellClientUtil.newClient(shellConnect);
        // 监听连接状态
        this.client.addStateListener((observableValue, shellConnState, t1) -> {
            if (t1 == ShellConnState.INTERRUPTED) {
                MessageBox.warn(ShellI18nHelper.connectSuspended(this.client.connectName()), this.getWindow());
            }
        });
        // 执行连接
        StageManager.showMask(this.getWindow(), () -> {
            try {
                this.client.initRdpView(this.rdpView);
                if (!this.client.isConnected()) {
                    this.client.start();
                }
                if (ThreadUtil.isInterrupted()) {
                    return;
                }
                if (!this.client.isConnected()) {
                    this.client.close();
                    MessageBox.warn(I18nHelper.connectFail(), this.getWindow());
                    this.closeTab();
                    return;
                }
                this.rdpView.setScaleToFit(true);
                if (OSUtil.isWindows()) {
                    this.keyboardCaptureListener = (observable, oldValue, selected) -> {
                        if (this.client != null) {
                            this.client.setKeyboardCaptureActive(selected);
                        }
                    };
                    this.getTab().selectedProperty().addListener(this.keyboardCaptureListener);
                    this.client.setKeyboardCaptureActive(this.getTab().isSelected());
                }
                this.hideLeft();
            } catch (Throwable ex) {
                if (!ThreadUtil.isInterrupted()) {
                    JulLog.error("Exception caught", ex);
                    MessageBox.exception(ex, this.getWindow());
                }
                this.closeTab();
            }
        }, this::closeTab);
    }

    @Override
    public void onTabClosed(Event event) {
        if (this.getTab() != null && this.keyboardCaptureListener != null) {
            this.getTab().selectedProperty().removeListener(this.keyboardCaptureListener);
        }
        super.onTabClosed(event);
        IOUtil.closeAsync(this.client);
    }
}
