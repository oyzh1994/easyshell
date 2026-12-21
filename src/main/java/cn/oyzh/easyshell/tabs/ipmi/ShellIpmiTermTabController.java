package cn.oyzh.easyshell.tabs.ipmi;

import cn.oyzh.common.file.FileUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.common.util.ResourceUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.ipmi.ShellIpmiClient;
import cn.oyzh.easyshell.ipmi.ShellIpmiTermWidget;
import cn.oyzh.easyshell.ipmi.ShellIpmiTtyConnector;
import cn.oyzh.easyshell.login.ShellLoginScriptManager;
import cn.oyzh.easyshell.tabs.ShellSnippetAdapter;
import cn.oyzh.easyshell.terminal.ShellTermWidgetUtil;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FixedTab;
import cn.oyzh.fx.plus.controls.text.FXText;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.input.MouseEvent;

import java.io.File;
import java.io.IOException;
import java.net.URL;

/**
 * IPMI 终端子标签页控制器：SOL 终端、刷新与会话片段。
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class ShellIpmiTermTabController extends SubTabController implements ShellSnippetAdapter {

    /**
     * 标签页根节点
     */
    @FXML
    private FixedTab root;

    /**
     * 终端组件
     */
    @FXML
    private ShellIpmiTermWidget widget;

    /**
     * 终端大小
     */
    @FXML
    private FXText termSize;

    /**
     * 终端区域提示
     */
    @FXML
    private FXLabel solTip;

    /**
     * IPMI客户端
     */
    private volatile ShellIpmiClient client;

    /**
     * 获取IPMI客户端
     *
     * @return IPMI客户端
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
     * 初始化终端子标签页（须在 JavaFX 线程调用）
     *
     * @param client IPMI客户端
     */
    public void init(ShellIpmiClient client) {
        this.client = client;
        this.applyStyle();
        try {
            this.initWidget();
        } catch (IOException ex) {
            throw new RuntimeException(ex);
        }
        this.updateSolTip();
    }

    /**
     * 加载样式
     */
    private void applyStyle() {
        if (this.root == null) {
            return;
        }
        Node content = this.root.getContent();
        if (!(content instanceof Parent parent)) {
            return;
        }
        URL css = ResourceUtil.getResource("/css/ipmi/ipmi.css");
        if (css != null && !parent.getStylesheets().contains(css.toExternalForm())) {
            parent.getStylesheets().add(css.toExternalForm());
        }
    }

    /**
     * 初始化组件
     *
     * @throws IOException io异常
     */
    private void initWidget() throws IOException {
        this.initWidget(this.widget, this.client);
    }

    /**
     * 初始化终端组件
     *
     * @param widget 终端组件
     * @param client 客户端
     * @throws IOException io异常
     */
    private void initWidget(ShellIpmiTermWidget widget, ShellIpmiClient client) throws IOException {
        ShellIpmiTtyConnector connector = widget.createTtyConnector(client);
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
        // 取代说明：原无条件 widget.openSession(connector) 并聚焦；SOL 控制台不可用（BMC 不支持 SOL、
        // 负载被其它会话占用且无法回收）时，JediTerm emulator 线程随后读 connector.ready() 会抛
        // IOException("IPMI SOL console is not available")，被记录为 "Exception running terminal"。
        // 现仅在 SOL 可用时打开会话，否则只由 updateSolTip() 显示提示并保留刷新按钮手动重试，
        // 不启动注定崩溃的终端线程。原代码如下：
        // widget.openSession(connector);
        // widget.requestFocus();
        if (client.isSolAvailable()) {
            // 登录脚本
            ShellLoginScriptManager.getInstance().prepare(widget, this.shellConnect());
            widget.openSession(connector);
            widget.requestFocus();
        }
    }

    /**
     * 更新 SOL 可用性提示
     */
    private void updateSolTip() {
        if (this.solTip == null) {
            return;
        }
        if (this.client != null && !this.client.isSolAvailable()) {
            this.solTip.setText(ShellI18nHelper.ipmiSolUnavailable(this.solErrorMessage()));
            this.solTip.setVisible(true);
            this.solTip.setManaged(true);
        } else {
            this.solTip.setVisible(false);
            this.solTip.setManaged(false);
        }
    }

    /**
     * 获取 SOL 打开失败信息
     *
     * @return 错误信息
     */
    private String solErrorMessage() {
        Throwable error = this.client == null ? null : this.client.getSolError();
        if (error == null) {
            return "-";
        }
        return error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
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
        ShellIpmiClient oldClient = this.client;
        ShellIpmiClient newClient = null;
        try {
            ShellConnect connect = this.shellConnect();
            ShellIpmiTermWidget oldWidget = this.widget;
            if (oldWidget != null) {
                ShellIpmiTtyConnector oldConnector = oldWidget.getTtyConnector();
                if (oldConnector != null) {
                    oldConnector.close();
                }
                ShellTermWidgetUtil.close(oldWidget);
            }
            // 旧终端/旧客户端必须先完整关闭（停用 SOL 并关闭会话），再创建新客户端，
            // 否则 SOL 负载仍被旧会话占用，新客户端激活 SOL 会报 in use by another session
            IOUtil.close(oldClient);
            newClient = ShellClientUtil.newClient(connect);
            if (!newClient.isConnected()) {
                newClient.start();
            }
            if (!newClient.isConnected()) {
                throw new IllegalStateException(I18nHelper.connectFail()
                        + " errCode: " + newClient.getLastErrorCode()
                        + " errLocation: " + newClient.getLastErrorLocation());
            }
            this.client = newClient;
            if (this.parent() instanceof ShellIpmiTabController parent) {
                parent.replaceClient(oldClient, newClient);
            }
            this.replaceWidget(oldWidget, newClient);
            FXUtil.runWait(this::updateSolTip);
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
    private void replaceWidget(ShellIpmiTermWidget oldWidget, ShellIpmiClient client) {
        FXUtil.runWait(() -> {
            ShellIpmiTermWidget replacement = new ShellIpmiTermWidget();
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
     * 清屏
     *
     * @param event 事件
     */
    @FXML
    private void clearScreen(MouseEvent event) {
        if (this.widget != null) {
            this.widget.getTerminalPanel().clearBuffer();
        }
    }

    /**
     * 导出 SOL 会话输出日志
     *
     * @param event 事件
     */
    @FXML
    private void exportLog(MouseEvent event) {
        try {
            ShellIpmiTermWidget current = this.widget;
            ShellIpmiTtyConnector connector = current == null ? null : current.getTtyConnector();
            String log = connector == null ? "" : connector.getSessionLog();
            File file = FXChooserHelper.save(I18nHelper.saveFile(), "ipmi-sol-session.txt",
                    FXChooserHelper.txtExtensionFilter(), this.getWindow());
            if (file == null) {
                return;
            }
            FileUtil.writeUtf8String(log, file);
            MessageBox.okToast(ShellI18nHelper.ipmiTerminalExported(), this.getWindow());
        } catch (Throwable ex) {
            MessageBox.exception(ex, this.getWindow());
        }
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
        // 取代说明：原直接 widget.getTtyConnector().write(content)；SOL 不可用时未打开会话，
        // getTtyConnector() 为 null，直接写会 NPE。现先判空，无会话时静默跳过。
        ShellIpmiTtyConnector connector = this.widget == null ? null : this.widget.getTtyConnector();
        if (connector != null) {
            connector.write(content);
        }
    }

    @Override
    public void onTabClosed(Event event) {
        super.onTabClosed(event);
        if (this.widget != null) {
            this.widget.close();
        }
    }
}
