package cn.oyzh.easyshell.tabs.mqttv5;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.easyshell.tabs.ShellBaseTabController;
import cn.oyzh.easyshell.trees.mqttv5.ShellMqttV5TreeView;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.pane.FXSplitPane;
import cn.oyzh.fx.plus.gui.text.field.FilterTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.keyboard.KeyHandler;
import cn.oyzh.fx.plus.keyboard.KeyListener;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

/**
 * MQTT v5标签页内容组件
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5TabController extends ShellBaseTabController {

    /**
     * 客户端
     */
    private ShellMqttV5Client client;

    /**
     * 根节点
     */
    @FXML
    private FXSplitPane root;

    /**
     * 标签页容器
     */
    @FXML
    private ShellMqttV5TabPane tabPane;

    /**
     * 客户端树
     */
    @FXML
    private ShellMqttV5TreeView treeView;

    /**
     * 过滤内容
     */
    @FXML
    private FilterTextField filterKW;

    /**
     * 初始化
     *
     * @param connect 连接
     */
    public void init(ShellConnect connect) {
        this.client = ShellClientUtil.newClient(connect);
        // 监听连接状态
        this.client.addStateListener((observableValue, shellConnState, t1) -> {
            if (t1 == ShellConnState.INTERRUPTED) {
                MessageBox.warn(ShellI18nHelper.connectSuspended(this.client.connectName()), this.getWindow());
            }
        });
        // 加载根节点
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
                this.tabPane.setClient(this.client);
                this.tabPane.setTreeView(this.treeView);
                this.treeView.setTabPane(this.tabPane);
                this.treeView.client(this.client);
                this.treeView.loadItems();
                this.treeView.root().expend();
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

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellMqttV5Client getClient() {
        return this.client;
    }

    @Override
    public void onTabClosed(Event event) {
        if (this.tabPane != null) {
            this.tabPane.closeAllTabs();
        }
        super.onTabClosed(event);
        IOUtil.closeAsync(this.client);
    }

    /**
     * 刷新数据
     */
    @FXML
    private void reloadData() {
        StageManager.showMask(this.getWindow(), () -> {
            try {
                this.treeView.reloadAll();
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 新增订阅
     */
    @FXML
    private void addSubscription() {
        this.treeView.addSubscription();
    }

    /**
     * 发布消息
     */
    @FXML
    private void publishMessage() {
        this.treeView.openPublish("");
    }

    /**
     * 打开服务器
     */
    @FXML
    private void openServer() {
        this.treeView.refreshServer();
    }

    /**
     * 执行过滤
     */
    private void doFilter() {
        if (this.treeView == null) {
            return;
        }
        String kw = this.filterKW.getTextTrim();
        boolean matchCase = this.filterKW.isMatchCase();
        boolean wholeWord = this.filterKW.isWholeWord();
        this.treeView.setHighlightMatchCase(matchCase);
        this.treeView.setHighlight(kw);
        this.treeView.getItemFilter().setKw(kw);
        this.treeView.getItemFilter().setMatchCase(matchCase);
        this.treeView.getItemFilter().setWholeWord(wholeWord);
        ThreadUtil.start(this.treeView::filter);
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        KeyHandler searchKeyHandler = new KeyHandler();
        searchKeyHandler.setHandler(e -> this.filterKW.requestFocus());
        searchKeyHandler.setKeyCode(KeyCode.F);
        searchKeyHandler.setMainModifierDown(true);
        searchKeyHandler.setKeyType(KeyEvent.KEY_RELEASED);
        KeyListener.addHandler(this.root, searchKeyHandler);
        this.filterKW.textProperty().addListener((observable, oldValue, newValue) -> this.doFilter());
        this.filterKW.wholeWordPropery().addListener((observable, oldValue, newValue) -> this.doFilter());
        this.filterKW.matchCasePropery().addListener((observable, oldValue, newValue) -> this.doFilter());
    }
}