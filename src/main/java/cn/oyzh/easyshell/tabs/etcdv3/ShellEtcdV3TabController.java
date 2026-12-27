package cn.oyzh.easyshell.tabs.etcdv3;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.tabs.ShellBaseTabController;
import cn.oyzh.easyshell.tabs.etcdv3.node.ShellEtcdV3KeyTab;
import cn.oyzh.easyshell.tabs.etcdv3.query.ShellEtcdV3QueryTab;
import cn.oyzh.easyshell.trees.etcdv3.ShellEtcdV3TreeView;
import cn.oyzh.easyshell.trees.etcdv3.folder.ShellEtcdV3FolderTreeItem;
import cn.oyzh.easyshell.trees.etcdv3.key.ShellEtcdV3KeyTreeItem;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.pane.FXSplitPane;
import cn.oyzh.fx.plus.gui.text.field.FilterTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.keyboard.KeyHandler;
import cn.oyzh.fx.plus.keyboard.KeyListener;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.scene.control.Tab;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

/**
 * etcdv3标签页内容组件
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdV3TabController extends ShellBaseTabController {

    /**
     * 客户端
     */
    private ShellEtcdV3Client client;

    /**
     * 根节点
     */
    @FXML
    private FXSplitPane root;

    /**
     * 标签页容器
     */
    @FXML
    private ShellEtcdV3TabPane tabPane;

    /**
     * 键树
     */
    @FXML
    private ShellEtcdV3TreeView treeView;

    /**
     * 过滤内容
     */
    @FXML
    private FilterTextField filterKW;

    /**
     * 获取shell连接信息
     *
     * @return shell连接信息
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
    public ShellEtcdV3Client getClient() {
        return client;
    }

    @Override
    public void onTabCloseRequest(Event event) {
        boolean unsaved = false;
        for (Tab tab : this.tabPane.getTabs()) {
            if (tab instanceof ShellEtcdV3KeyTab keyTab && keyTab.hasUnsavedData()) {
                unsaved = true;
                break;
            }
            if (tab instanceof ShellEtcdV3QueryTab queryTab && queryTab.isUnsaved()) {
                unsaved = true;
                break;
            }
        }
        if (unsaved && !MessageBox.confirm(I18nHelper.unsavedAndContinue(), this.getWindow())) {
            event.consume();
        }
    }

    @Override
    public void onTabClosed(Event event) {
        // 关闭全部子标签页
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
     * 获取当前选中的前缀（用于新增键）
     *
     * @return 前缀
     */
    private String currentPrefix() {
        if (this.treeView.getSelectedItem() instanceof ShellEtcdV3FolderTreeItem folder) {
            return folder.prefix();
        }
        if (this.treeView.getSelectedItem() instanceof ShellEtcdV3KeyTreeItem keyItem) {
            String key = keyItem.key();
            int index = key.lastIndexOf('/');
            return index < 0 ? "" : key.substring(0, index + 1);
        }
        return "";
    }

    /**
     * 新增键
     */
    @FXML
    private void addKey() {
        this.treeView.addKey(this.currentPrefix());
    }

    /**
     * 删除选中的键或目录
     */
    @FXML
    private void deleteSelected() {
        if (this.treeView.getSelectedItem() instanceof ShellEtcdV3KeyTreeItem item) {
            item.deleteKey();
        } else if (this.treeView.getSelectedItem() instanceof ShellEtcdV3FolderTreeItem item) {
            item.deletePrefix();
        }
    }

    /**
     * 复制选中键名或目录前缀
     */
    @FXML
    private void copyKey() {
        if (this.treeView.getSelectedItem() instanceof ShellEtcdV3KeyTreeItem item) {
            ClipboardUtil.setStringAndTip(item.key());
        } else if (this.treeView.getSelectedItem() instanceof ShellEtcdV3FolderTreeItem item) {
            ClipboardUtil.setStringAndTip(item.prefix());
        }
    }

    /**
     * 定位节点
     */
    @FXML
    private void positionNode() {
        this.treeView.positionItem();
    }

    /**
     * 执行过滤
     */
    private void doFilter() {
        if (this.treeView == null) {
            return;
        }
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
        ThreadUtil.start(this.treeView::filter);
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        // 过滤
        KeyHandler searchKeyHandler = new KeyHandler();
        searchKeyHandler.setHandler(e -> this.filterKW.requestFocus());
        searchKeyHandler.setKeyCode(KeyCode.F);
        searchKeyHandler.setMainModifierDown(true);
        searchKeyHandler.setKeyType(KeyEvent.KEY_RELEASED);
        KeyListener.addHandler(this.root, searchKeyHandler);
        // 内容过滤
        this.filterKW.textProperty().addListener((observable, oldValue, newValue) -> this.doFilter());
        this.filterKW.wholeWordPropery().addListener((observable, oldValue, newValue) -> this.doFilter());
        this.filterKW.matchCasePropery().addListener((observable, oldValue, newValue) -> this.doFilter());
    }
}