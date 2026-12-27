package cn.oyzh.easyshell.tabs.mosh;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.login.ShellLoginScriptManager;
import cn.oyzh.easyshell.mosh.ShellMoshClient;
import cn.oyzh.easyshell.mosh.ShellMoshTermWidget;
import cn.oyzh.easyshell.mosh.ShellMoshTtyConnector;
import cn.oyzh.easyshell.tabs.ShellBaseTabController;
import cn.oyzh.easyshell.tabs.ShellSnippetAdapter;
import cn.oyzh.easyshell.terminal.ShellTermWidgetUtil;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.text.FXText;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.input.MouseEvent;

import java.io.IOException;

/**
 * shell连接mosh内容组件
 *
 * @author oyzh
 * @since 2025-04-24
 */
public class ShellMoshTabController extends ShellBaseTabController implements ShellSnippetAdapter {

    /**
     * 终端组件
     */
    @FXML
    private ShellMoshTermWidget widget;

    /**
     * 终端大小
     */
    @FXML
    private FXText termSize;

    /**
     * mosh客户端
     */
    private ShellMoshClient client;

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellMoshClient getClient() {
        return client;
    }

    /**
     * 获取shell连接
     *
     * @return shell连接
     */
    public ShellConnect shellConnect() {
        return this.client.getShellConnect();
    }

    /**
     * 初始化组件
     *
     * @throws Exception 异常
     */
    private void initWidget() throws Exception {
        this.initWidget(this.widget, this.client);
    }

    /**
     * 初始化终端组件
     *
     * @param widget 终端组件
     * @param client 客户端
     * @throws Exception 异常
     */
    private void initWidget(ShellMoshTermWidget widget, ShellMoshClient client) throws Exception {
        ShellMoshTtyConnector connector = widget.createTtyConnector(client);
        // 监听窗口大小
        connector.terminalSizeProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null) {
                this.termSize.text(newValue.getRows() + "x" + newValue.getColumns());
            }
        });
        // 初始化退格码
        widget.initBackspaceCode(this.shellConnect().getBackspaceType());
        // 设置alt修饰
        widget.setAltSendsEscape(this.shellConnect().isAltSendsEscape());
        // 打开会话
        // 登录脚本
        ShellLoginScriptManager.getInstance().prepare(widget, this.shellConnect());
        widget.openSession(connector);
        // 初始化一次pty大小
        widget.initPtySize();
        // 聚焦
        widget.requestFocus();
    }

    //    /**
    //     * 初始化背景
    //     */
    //    private void initBackground() {
    //        FXTerminalPanel terminalPanel = this.widget.getTerminalPanel();
    //        // 处理背景
    ////        ShellConnectUtil.initBackground(connect, terminalPanel);
    //        ShellConnectUtil.initTermBackground(terminalPanel);
    //    }

    /**
     * 初始化
     *
     * @param connect 连接
     */
    public void init(ShellConnect connect) {
        this.client = ShellClientUtil.newClient(connect);
        this.initClientListener(this.client);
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
                    MessageBox.warn(I18nHelper.connectFail(), this.getWindow());
                    this.closeTab();
                    return;
                }
                this.hideLeft();
                // 初始化组件
                this.initWidget();
                //                // 异步加载背景
                //                ThreadUtil.start(this::initBackground);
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
        super.onTabClosed(event);
        if (this.widget != null) {
            this.widget.close();
        }
        IOUtil.closeAsync(this.client);
    }

    /**
     * 刷新
     *
     * @param event 事件
     */
    @FXML
    private void refresh(MouseEvent event) {
        StageManager.showMask(this.getWindow(), this::refreshWidget);
    }

    /**
     * 原位刷新终端，保留当前标签页。
     */
    private void refreshWidget() {
        ShellMoshClient oldClient = this.client;
        ShellMoshClient newClient = null;
        try {
            newClient = ShellClientUtil.newClient(this.shellConnect());
            this.initClientListener(newClient);
            if (!newClient.isConnected()) {
                newClient.start();
            }
            if (!newClient.isConnected()) {
                throw new IllegalStateException(I18nHelper.connectFail());
            }
            ShellMoshTermWidget oldWidget = this.widget;
            this.client = newClient;
            this.replaceWidget(oldWidget, newClient);
            ShellTermWidgetUtil.close(oldWidget);
            //            ThreadUtil.start(this::initBackground);
        } catch (Throwable ex) {
            IOUtil.close(newClient);
            this.client = oldClient;
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 监听客户端状态。
     *
     * @param client 客户端
     */
    private void initClientListener(ShellMoshClient client) {
        client.addStateListener((observableValue, shellConnState, t1) -> {
            if (t1 == ShellConnState.INTERRUPTED) {
                MessageBox.warn(ShellI18nHelper.connectSuspended(client.connectName()), this.getWindow());
            }
        });
    }

    /**
     * 在 JavaFX 线程创建并替换终端组件。
     *
     * @param oldWidget 旧终端组件
     * @param client    新客户端
     */
    private void replaceWidget(ShellMoshTermWidget oldWidget, ShellMoshClient client) {
        FXUtil.runWait(() -> {
            ShellMoshTermWidget replacement = new ShellMoshTermWidget();
            try {
                this.initWidget(replacement, client);
                ShellTermWidgetUtil.replace(oldWidget, replacement);
                this.widget = replacement;
            } catch (Throwable ex) {
                ShellTermWidgetUtil.close(replacement);
                throw new RuntimeException(ex);
            }
        });
    }

    /**
     * 片段列表
     *
     * @param event 事件
     */
    @FXML
    private void snippet(MouseEvent event) {
        ShellSnippetAdapter.super.snippetList((Node) event.getSource());
    }

    @Override
    public void runSnippet(String content) throws IOException {
        this.widget.getTtyConnector().write(content);
    }

    @Override
    public void destroy() {
        this.widget.destroy();
        super.destroy();
    }
}
