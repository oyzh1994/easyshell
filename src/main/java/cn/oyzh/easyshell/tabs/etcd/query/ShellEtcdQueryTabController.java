package cn.oyzh.easyshell.tabs.etcd.query;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.query.etcd.ShellEtcdQueryEditor;
import cn.oyzh.easyshell.query.etcd.ShellEtcdQueryResult;
import cn.oyzh.easyshell.store.ShellQueryStore;
import cn.oyzh.easyshell.terminal.etcd.EtcdCommandResult;
import cn.oyzh.easyshell.trees.etcd.query.ShellEtcdQueriesTreeItem;
import cn.oyzh.fx.plus.controls.pane.FXSplitPane;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.keyboard.KeyboardUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.scene.input.KeyEvent;

import java.util.List;

/**
 * etcd查询标签页内容组件
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdQueryTabController extends RichTabController {

    /**
     * 查询对象
     */
    private ShellQuery query;

    /**
     * 查询分类节点
     */
    private ShellEtcdQueriesTreeItem queriesItem;

    /**
     * etcd客户端
     */
    private ShellEtcdClient client;

    /**
     * 未保存标志位
     */
    private boolean unsaved;

    /**
     * 当前内容
     */
    @FXML
    private ShellEtcdQueryEditor content;

    /**
     * 分割面板
     */
    @FXML
    private FXSplitPane splitPane;

    /**
     * 结果面板
     */
    @FXML
    private FXTabPane resultTabPane;

    /**
     * 查询存储
     */
    private final ShellQueryStore queryStore = ShellQueryStore.INSTANCE;

    /**
     * 获取shell连接信息
     *
     * @return shell连接信息
     */
    public ShellConnect shellConnect() {
        return this.client.getShellConnect();
    }

    /**
     * 获取查询对象
     *
     * @return 查询对象
     */
    public ShellQuery getQuery() {
        return query;
    }

    /**
     * 是否未保存
     *
     * @return 结果
     */
    public boolean isUnsaved() {
        return unsaved;
    }

    /**
     * 初始化
     *
     * @param query       查询对象
     * @param queriesItem 查询分类节点
     */
    public void init(ShellQuery query, ShellEtcdQueriesTreeItem queriesItem) {
        this.query = query;
        this.queriesItem = queriesItem;
        this.client = queriesItem.client();
        this.content.setClient(this.client);
        this.content.text(query.getContent() == null ? "" : query.getContent());
        this.content.forgetHistory();
        // 监听内容变化
        this.content.addTextChangeListener((observable, oldValue, newValue) -> {
            if (StringUtil.notEquals(newValue, this.query.getContent())) {
                this.unsaved = true;
                this.flushTab();
            }
        });
        this.flushTab();
    }

    /**
     * 重命名查询
     *
     * @param name 查询名称
     */
    public void renameQuery(String name) {
        if (this.query != null) {
            this.query.setName(name);
            this.flushTab();
        }
    }

    /**
     * 保存查询
     */
    @FXML
    private void save() {
        try {
            String name = this.query.getName();
            if (StringUtil.isBlank(name)) {
                name = MessageBox.prompt(I18nHelper.pleaseInputName(), this.getWindow());
                if (StringUtil.isBlank(name)) {
                    return;
                }
                this.query.setName(name);
            }
            this.query.setContent(this.content.getText());
            this.query.setIid(this.client.iid());
            boolean result;
            if (this.query.isNew()) {// 新增查询
                result = this.queryStore.insert(this.query);
                if (result && this.queriesItem != null) {
                    this.queriesItem.addQuery(this.query);
                }
            } else {// 修改查询
                result = this.queryStore.update(this.query);
            }
            if (result) {
                this.unsaved = false;
                this.flushTab();
            } else {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 运行查询
     */
    @FXML
    private void run() {
        String script = this.content.getText();
        StageManager.showMask(this.getWindow(), () -> {
            try {
                ShellEtcdQueryResult result = ShellEtcdQueryResult.execute(this.client, script);
                FXUtil.runWait(() -> {
                    if (!this.splitPane.isShowDivider()) {
                        this.splitPane.setShowDivider(true);
                        this.splitPane.setDividerPositions(0.3, 0.7);
                    }
                    this.resultTabPane.setVisible(true);
                    this.resultTabPane.clearChild();
                    this.resultTabPane.addTab(ShellEtcdQueryMsgTab.of(result));
                    int pageCount = 0;
                    for (EtcdCommandResult commandResult : result.getCommands()) {
                        pageCount += this.addResultTabs(commandResult);
                    }
                    this.resultTabPane.select(pageCount > 0 ? 1 : 0);
                    this.content.parentAutosize();
                });
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 按命令结果添加对应的信息页签
     *
     * @param commandResult 命令结果
     * @return 添加的页签数量
     */
    private int addResultTabs(EtcdCommandResult commandResult) {
        int count = 0;
        // 单键查询：数据页 + 状态页
        ShellEtcdKV kv = commandResult.getKv();
        if (kv != null) {
            if (commandResult.isKeysOnly()) {
                this.resultTabPane.addTab(ShellEtcdQueryKeysTab.of(List.of(kv), false, kv.keyText()));
            } else {
                this.resultTabPane.addTab(ShellEtcdQueryDataTab.of(this.client, kv));
            }
            count++;
            this.resultTabPane.addTab(ShellEtcdQueryStatTab.of(kv, commandResult.getLeaseTtl()));
            count++;
        }
        // 前缀查询 / ls：键列表页
        if (commandResult.getKvs() != null) {
            this.resultTabPane.addTab(ShellEtcdQueryKeysTab.of(commandResult.getKvs(),
                    commandResult.isValuesLoaded(), commandResult.getTarget()));
            count++;
        }
        // status：端点信息页
        if (commandResult.getStatus() != null) {
            this.resultTabPane.addTab(ShellEtcdQueryInfoTab.ofStatus(commandResult.getTarget(), commandResult.getStatus()));
            count++;
        }
        // version：版本信息页
        if (commandResult.getVersion() != null) {
            this.resultTabPane.addTab(ShellEtcdQueryInfoTab.ofVersion(commandResult.getVersion()));
            count++;
        }
        // member：集群成员页
        if (commandResult.getMembers() != null) {
            this.resultTabPane.addTab(ShellEtcdQueryMemberTab.of(commandResult.getMembers()));
            count++;
        }
        // lease：租约页
        if (commandResult.getLease() != null) {
            this.resultTabPane.addTab(ShellEtcdQueryLeaseTab.of(commandResult.getLease()));
            count++;
        }
        // alarm：告警页
        if (commandResult.getAlarms() != null) {
            this.resultTabPane.addTab(ShellEtcdQueryAlarmTab.of(commandResult.getAlarms()));
            count++;
        }
        return count;
    }

    /**
     * 内容按键事件
     *
     * @param event 事件
     */
    @FXML
    private void onContentKeyPressed(KeyEvent event) {
        if (KeyboardUtil.isCtrlS(event)) {
            this.save();
        } else if (KeyboardUtil.isCtrlR(event)) {
            this.run();
        }
    }
}