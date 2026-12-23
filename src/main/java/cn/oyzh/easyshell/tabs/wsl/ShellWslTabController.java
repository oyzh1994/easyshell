package cn.oyzh.easyshell.tabs.wsl;

import cn.oyzh.common.util.IOUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.login.ShellLoginScriptManager;
import cn.oyzh.easyshell.tabs.ShellBaseTabController;
import cn.oyzh.easyshell.tabs.ShellSnippetAdapter;
import cn.oyzh.easyshell.terminal.ShellTermWidgetUtil;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.easyshell.wsl.ShellWslClient;
import cn.oyzh.easyshell.wsl.ShellWslTermWidget;
import cn.oyzh.easyshell.wsl.ShellWslTtyConnector;
import cn.oyzh.fx.plus.controls.text.FXText;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.input.MouseEvent;

import java.io.IOException;

/**
 * WSL 终端tab内容组件
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellWslTabController extends ShellBaseTabController implements ShellSnippetAdapter {

    /**
     * 根节点
     */
    @FXML
    private ShellWslTermWidget widget;

    /**
     * 终端大小
     */
    @FXML
    private FXText termSize;

    /**
     * 当前客户端
     */
    private ShellWslClient client;

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellWslClient getClient() {
        return this.client;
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
     * 初始化终端组件
     *
     * @param widget 终端组件
     * @param client 客户端
     * @throws IOException 抛出异常
     */
    private void initWidget(ShellWslTermWidget widget, ShellWslClient client) throws IOException {
        ShellWslTtyConnector connector = widget.createTtyConnector(client);
        connector.terminalSizeProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null) {
                this.termSize.text(newValue.getRows() + "x" + newValue.getColumns());
            }
        });
        widget.initBackspaceCode(this.shellConnect().getBackspaceType());
        widget.setAltSendsEscape(this.shellConnect().isAltSendsEscape());
        // 登录脚本
        ShellLoginScriptManager.getInstance().prepare(widget, this.shellConnect());
        widget.openSession(connector);
        widget.requestFocus();
    }

    /**
     * 初始化
     *
     * @param shellConnect shell连接
     * @throws IOException 抛出异常
     */
    public void init(ShellConnect shellConnect) throws IOException {
        this.client = ShellClientUtil.newClient(shellConnect);
        this.client.start(this.client.connectTimeout());
        this.hideLeft();
        this.initWidget(this.widget, this.client);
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
        ShellWslClient oldClient = this.client;
        ShellWslClient newClient = null;
        try {
            newClient = ShellClientUtil.newClient(this.shellConnect());
            newClient.start();
            ShellWslTermWidget oldWidget = this.widget;
            this.client = newClient;
            this.replaceWidget(oldWidget, newClient);
            ShellTermWidgetUtil.close(oldWidget);
        } catch (Throwable ex) {
            IOUtil.close(newClient);
            this.client = oldClient;
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 在 JavaFX 线程创建并替换终端组件。
     *
     * @param oldWidget 旧终端组件
     * @param client    新客户端
     */
    private void replaceWidget(ShellWslTermWidget oldWidget, ShellWslClient client) {
        FXUtil.runWait(() -> {
            ShellWslTermWidget replacement = new ShellWslTermWidget();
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
}
