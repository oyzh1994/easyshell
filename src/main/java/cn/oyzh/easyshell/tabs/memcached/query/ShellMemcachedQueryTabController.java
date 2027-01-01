package cn.oyzh.easyshell.tabs.memcached.query;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedValue;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.easyshell.query.memcached.ShellMemcachedQueryEditor;
import cn.oyzh.easyshell.query.memcached.ShellMemcachedQueryResult;
import cn.oyzh.easyshell.store.ShellQueryStore;
import cn.oyzh.easyshell.terminal.memcached.MemcachedCommandResult;
import cn.oyzh.easyshell.trees.memcached.query.ShellMemcachedQueriesTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.pane.FXSplitPane;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.keyboard.KeyboardUtil;
import cn.oyzh.fx.plus.property.KeyValueProperty;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.scene.input.KeyEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * memcached查询标签页内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedQueryTabController extends RichTabController {

    /**
     * 查询对象
     */
    private ShellQuery query;

    /**
     * 查询分类节点
     */
    private ShellMemcachedQueriesTreeItem queriesItem;

    /**
     * memcached客户端
     */
    private ShellMemcachedClient client;

    /**
     * 未保存标志位
     */
    private boolean unsaved;

    /**
     * 当前内容
     */
    @FXML
    private ShellMemcachedQueryEditor content;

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
    public void init(ShellQuery query, ShellMemcachedQueriesTreeItem queriesItem) {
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
            ex.printStackTrace();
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
                ShellMemcachedQueryResult result = ShellMemcachedQueryResult.execute(this.client, script);
                FXUtil.runWait(() -> {
                    if (!this.splitPane.isShowDivider()) {
                        this.splitPane.setShowDivider(true);
                        this.splitPane.dividerPositions(0.3, 0.7);
                    }
                    this.resultTabPane.visible(true);
                    this.resultTabPane.clearChild();
                    this.resultTabPane.addTab(ShellMemcachedQueryMsgTab.of(result));
                    int pageCount = 0;
                    for (MemcachedCommandResult commandResult : result.getCommands()) {
                        pageCount += this.addResultTabs(commandResult);
                    }
                    this.resultTabPane.select(pageCount > 0 ? 1 : 0);
                    this.content.parentAutosize();
                });
            } catch (Exception ex) {
                ex.printStackTrace();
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
    private int addResultTabs(MemcachedCommandResult commandResult) {
        int count = 0;
        // 键值查询：数据页 + 状态页
        List<ShellMemcachedValue> values = commandResult.getValues();
        if (CollectionUtil.isNotEmpty(values)) {
            for (ShellMemcachedValue value : values) {
                this.resultTabPane.addTab(ShellMemcachedQueryDataTab.of(this.client, value));
                count++;
                this.resultTabPane.addTab(ShellMemcachedQueryStatTab.of(value));
                count++;
            }
        }
        // 统计命令：统计页
        if (CollectionUtil.isNotEmpty(commandResult.getStats())) {
            String title = commandResult.getTarget();
            if (StringUtil.isBlank(title)) {
                title = commandResult.getStatsType();
            }
            this.resultTabPane.addTab(ShellMemcachedQueryStatTab.of(title == null ? "" : title, commandResult.getStats()));
            count++;
        }
        // 版本信息：统计页
        if (StringUtil.isNotBlank(commandResult.getVersion())) {
            List<KeyValueProperty<String, Object>> rows = new ArrayList<>();
            rows.add(KeyValueProperty.of(I18nHelper.version(), commandResult.getVersion()));
            this.resultTabPane.addTab(ShellMemcachedQueryStatTab.of(I18nHelper.version(), rows));
            count++;
        }
        // keys：键列表页
        if (CollectionUtil.isNotEmpty(commandResult.getKeys())) {
            this.resultTabPane.addTab(ShellMemcachedQueryKeysTab.of(commandResult.getKeys(), commandResult.getTarget()));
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
