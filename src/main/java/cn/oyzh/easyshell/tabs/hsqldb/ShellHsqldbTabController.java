package cn.oyzh.easyshell.tabs.hsqldb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.tabs.ShellBaseTabController;
import cn.oyzh.easyshell.trees.hsqldb.ShellHsqldbTreeView;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.easyshell.util.driver.ShellDriverExceptionUtil;
import cn.oyzh.easyshell.util.hsqldb.ShellHsqldbViewFactory;
import cn.oyzh.fx.plus.gui.text.field.FilterTextField;
import cn.oyzh.fx.plus.controls.pane.FXSplitPane;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.keyboard.KeyHandler;
import cn.oyzh.fx.plus.keyboard.KeyListener;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.i18n.I18nHelper;
import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

/**
 * Hsqldb 连接标签页控制器
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellHsqldbTabController extends ShellBaseTabController {

    /**
     * 客户端
     */
    private ShellHsqldbClient client;

    /**
     * 根节点
     */
    @FXML
    private FXSplitPane root;

    /**
     * 标签页容器
     */
    @FXML
    private ShellHsqldbTabPane tabPane;

    /**
     * 数据库树
     */
    @FXML
    private ShellHsqldbTreeView treeView;

    /**
     * 过滤参数
     */
    @FXML
    private FilterTextField filterKW;

    /**
     * 获取shell连接
     *
     * @return shell连接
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
        // 监听连接状态
        this.client.addStateListener((observable, oldValue, newValue) -> {
            if (newValue == ShellConnState.INTERRUPTED) {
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
                this.tabPane.setTableAddedHandler(
                        (schema, name) -> this.treeView.root().addTable(schema, name));
                this.tabPane.setTableCountChangedHandler(
                        schema -> this.treeView.root().refreshTableCount(schema));
                this.tabPane.setViewAddedHandler(
                        (schema, name) -> this.treeView.root().addView(schema, name));
                this.tabPane.setViewCountChangedHandler(
                        schema -> this.treeView.root().refreshViewCount(schema));
                this.tabPane.setQueryChangedHandler(query -> this.treeView.root().upsertQuery(query));
                this.tabPane.setQueryDeletedHandler(query -> this.treeView.root().removeQuery(query));
                this.treeView.setClient(this.client);
                this.treeView.setTabPane(this.tabPane);
                this.tabPane.setTreeView(this.treeView);
                this.treeView.root().loadChild();
                this.treeView.root().expend();
                // 更新数据索引
                // 补全索引改为按需加载（首次补全时激活作用域），连接打开时不再预加载
                // ShellHsqldbQueryUtil.updateIndex(this.client);
                this.hideLeft();
            } catch (Throwable ex) {
                if (ShellDriverExceptionUtil.isMissingDriver(ex)) {
                    return;
                }
                if (!ThreadUtil.isInterrupted()) {
                    JulLog.error("Hsqldb tab controller error", ex);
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
    public ShellHsqldbClient getClient() {
        return client;
    }

    @Override
    public void onTabClosed(Event event) {
        super.onTabClosed(event);
        IOUtil.closeAsync(this.client);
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

    /**
     * 执行过滤
     */
    private void doFilter() {
        String kw = this.filterKW.getTextTrim();
        // 匹配大小写
        boolean matchCase = this.filterKW.isMatchCase();
        // 全字模式
        boolean wholeWord = this.filterKW.isWholeWord();
        // 设置高亮是否匹配大小写
        this.treeView.setHighlightMatchCase(matchCase);
        this.treeView.setHighlight(kw);
        this.treeView.getItemFilter().setKw(kw);
        this.treeView.getItemFilter().setMatchCase(matchCase);
        this.treeView.getItemFilter().setWholeWord(wholeWord);
        ThreadUtil.start(() -> this.treeView.filter());
    }

    /**
     * 导入数据
     */
    @FXML
    private void importData() {
        ShellHsqldbViewFactory.importData(this.client);
    }

    /**
     * 导出数据
     */
    @FXML
    private void exportData() {
        ShellHsqldbViewFactory.exportData(this.client, null);
    }

    /**
     * 运行SQL文件
     */
    @FXML
    private void runSqlFile() {
        ShellHsqldbViewFactory.runSqlFile(this.client);
    }

    /**
     * 传输数据
     */
    @FXML
    private void transportData() {
        ShellHsqldbViewFactory.transportData(this.client.getShellConnect());
    }

    /**
     * 定位节点
     */
    @FXML
    private void positionNode() {
        this.treeView.positionItem();
    }
}
