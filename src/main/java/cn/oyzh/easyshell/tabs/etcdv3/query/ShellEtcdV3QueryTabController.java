package cn.oyzh.easyshell.tabs.etcdv3.query;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3KV;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.query.etcdv3.ShellEtcdV3QueryEditor;
import cn.oyzh.easyshell.query.etcdv3.ShellEtcdV3QueryResult;
import cn.oyzh.easyshell.store.ShellQueryStore;
import cn.oyzh.easyshell.terminal.etcdv3.EtcdV3CommandResult;
import cn.oyzh.easyshell.trees.etcdv3.query.ShellEtcdV3QueriesTreeItem;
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
 * etcdv3查询标签页内容组件
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryTabController extends RichTabController {

    /**
     * 查询对象
     */
    private ShellQuery query;

    /**
     * 查询分类节点
     */
    private ShellEtcdV3QueriesTreeItem queriesItem;

    /**
     * etcdv3客户端
     */
    private ShellEtcdV3Client client;

    /**
     * 未保存标志位
     */
    private boolean unsaved;

    /**
     * 当前内容
     */
    @FXML
    private ShellEtcdV3QueryEditor content;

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
    public void init(ShellQuery query, ShellEtcdV3QueriesTreeItem queriesItem) {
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
                ShellEtcdV3QueryResult result = ShellEtcdV3QueryResult.execute(this.client, script);
                FXUtil.runWait(() -> {
                    if (!this.splitPane.isShowDivider()) {
                        this.splitPane.setShowDivider(true);
                        this.splitPane.setDividerPositions(0.3, 0.7);
                    }
                    this.resultTabPane.setVisible(true);
                    this.resultTabPane.clearChild();
                    this.resultTabPane.addTab(ShellEtcdV3QueryMsgTab.of(result));
                    int pageCount = 0;
                    for (EtcdV3CommandResult commandResult : result.getCommands()) {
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
    private int addResultTabs(EtcdV3CommandResult commandResult) {
        int count = 0;
        // 单键查询：数据页 + 状态页
        ShellEtcdV3KV kv = commandResult.getKv();
        if (kv != null) {
            if (commandResult.isKeysOnly()) {
                this.resultTabPane.addTab(ShellEtcdV3QueryKeysTab.of(List.of(kv), false, kv.keyText()));
            } else {
                this.resultTabPane.addTab(ShellEtcdV3QueryDataTab.of(this.client, kv));
            }
            count++;
            this.resultTabPane.addTab(ShellEtcdV3QueryStatTab.of(kv, commandResult.getLeaseTtl()));
            count++;
        }
        // 前缀查询 / ls：键列表页
        if (commandResult.getKvs() != null) {
            this.resultTabPane.addTab(ShellEtcdV3QueryKeysTab.of(commandResult.getKvs(),
                    commandResult.isValuesLoaded(), commandResult.getTarget()));
            count++;
        }
        // status：端点信息页
        if (commandResult.getStatus() != null) {
            this.resultTabPane.addTab(ShellEtcdV3QueryInfoTab.ofStatus(commandResult.getTarget(), commandResult.getStatus()));
            count++;
        }
        // version：版本信息页
        if (commandResult.getVersion() != null) {
            this.resultTabPane.addTab(ShellEtcdV3QueryInfoTab.ofVersion(commandResult.getVersion()));
            count++;
        }
        // member：集群成员页
        if (commandResult.getMembers() != null) {
            this.resultTabPane.addTab(ShellEtcdV3QueryMemberTab.of(commandResult.getMembers()));
            count++;
        }
        // lease：租约页
        if (commandResult.getLease() != null) {
            this.resultTabPane.addTab(ShellEtcdV3QueryLeaseTab.of(commandResult.getLease()));
            count++;
        }
        // alarm：告警页
        if (commandResult.getAlarms() != null) {
            this.resultTabPane.addTab(ShellEtcdV3QueryAlarmTab.of(commandResult.getAlarms()));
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