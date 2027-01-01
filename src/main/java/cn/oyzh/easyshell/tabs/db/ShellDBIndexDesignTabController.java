package cn.oyzh.easyshell.tabs.db;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.event.db.index.ShellDBIndexEventUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.fx.db.ShellDBEditor;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeGroupUtil;
import cn.oyzh.fx.plus.node.NodeUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;

import java.util.List;

/**
 * 索引设计标签内容组件
 * <p>
 * 索引直接以“定义”（DDL语句）的形式编辑，保存时执行编辑器中的SQL，各数据库共用此实现。
 *
 * @author oyzh
 * @since 2026-11-28
 */
public class ShellDBIndexDesignTabController extends RichTabController {

    /**
     * 索引对象
     */
    private DBIndex index;

    /**
     * 索引设计目标
     */
    private ShellIndexTarget target;

    /**
     * 索引定义
     */
    @FXML
    private ShellDBEditor definition;

    /**
     * 未保存标志位
     */
    private boolean unsaved;

    /**
     * 新数据标志位
     */
    private boolean newData;

    /**
     * 初始化中标志位
     */
    private boolean initiating;

    /**
     * 组件监听是否已绑定
     */
    private boolean listenersBound;

    /**
     * 初始化
     *
     * @param index  索引对象
     * @param target 索引设计目标
     */
    public void init(DBIndex index, ShellIndexTarget target) {
        this.target = target;
        this.index = index;
        // 更新新数据标志位（名称为空视为新建索引）
        this.newData = index == null || StringUtil.isBlank(index.getName());
        StageManager.showMask(this.getWindow(), this::doInit);
    }

    /**
     * 重命名后原地重载：按新名称更新共享对象并重新加载定义。
     * <p>
     * 与 {@link #init} 不同，这里不走遮罩、不重复绑定监听（监听只在首次 init 绑定），
     * 仅重新执行信息加载，避免重命名时弹出遮罩，也便于无窗口环境验证。
     *
     * @param newName 重命名后的新名称
     */
    public void reloadRenamed(String newName) {
        if (this.index == null) {
            return;
        }
        this.index.setName(newName);
        this.newData = StringUtil.isBlank(this.index.getName());
        this.initInfo();
    }

    /**
     * 执行初始化
     */
    private void doInit() {
        // 初始化组件监听
        this.initListeners();
        // 初始化信息
        FXUtil.runWait(this::initInfo);
    }

    /**
     * 初始化组件监听
     */
    private void initListeners() {
        // 监听只绑定一次，刷新时复用
        if (this.listenersBound) {
            return;
        }
        this.listenersBound = true;
        this.definition.textProperty().addListener((observable, oldValue, newValue) -> {
            if (!this.initiating) {
                this.unsaved = true;
                this.flushTab();
            }
        });
    }

    /**
     * 初始化信息
     */
    protected void initInfo() {
        // 更新初始化标志位
        this.initiating = true;
        // 如果是新数据，则默认触发变更
        if (this.newData) {
            this.unsaved = true;
            this.definition.text(this.newDefinition());
            this.definition.forgetHistory();
            NodeGroupUtil.disappear(this.getTab(), "action3");
        } else {// 查询索引定义
            String definition = this.target.selectIndexDefinition(this.index);
            // 查询不到定义时保留编辑器内容，避免用户编辑的内容丢失
            if (StringUtil.isNotBlank(definition)) {
                this.definition.text(definition);
            }
            this.definition.forgetHistory();
            NodeGroupUtil.display(this.getTab(), "action3");
        }
        this.definition.setDialect(this.getDialect());
        // 标记为结束
        FXUtil.runPulse(() -> this.initiating = false);
    }

    /**
     * 新建索引的默认定义
     *
     * @return 定义
     */
    private String newDefinition() {
        String scope = this.target.indexScope();
        String prefix = StringUtil.isBlank(scope) ? "" : scope + ".";
        if (this.getDialect() == DBDialect.TDENGINE) {
            return "-- " + ShellI18nHelper.indexDefinitionTip() + "\n"
                    + "-- CREATE INDEX INDEX_NAME ON " + prefix + "STABLE_NAME (TAG_COLUMN)";
        }
        if (this.getDialect() == DBDialect.CLICKHOUSE) {
            return "-- " + ShellI18nHelper.indexDefinitionTip() + "\n"
                    + "-- ALTER TABLE " + prefix + "TABLE_NAME ADD INDEX INDEX_NAME COLUMN_NAME TYPE minmax GRANULARITY 1";
        }
        if (this.getDialect() == DBDialect.CRATEDB) {
            return "-- " + ShellI18nHelper.indexDefinitionTip() + "\n"
                    + "-- CREATE INDEX INDEX_NAME ON " + prefix + "TABLE_NAME USING FULLTEXT (COLUMN_NAME)";
        }
        return "-- " + ShellI18nHelper.indexDefinitionTip() + "\n"
                + "-- CREATE INDEX INDEX_NAME ON " + prefix + "TABLE_NAME (COLUMN_NAME)";
    }

    /**
     * 刷新
     */
    @FXML
    private void refresh() {
        if (!MessageBox.confirm(ShellI18nHelper.confirmRefreshData(), this.getWindow())) {
            return;
        }
        try {
            this.init(this.index, this.target);
            this.flushTab();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 保存
     */
    @FXML
    private void save() {
        StageManager.showMask(this.getWindow(), this::doSave);
    }

    /**
     * 执行保存
     */
    private void doSave() {
        try {
            // 记录保存前是否为新建与原名称，保存后标志位和对象名称都会被重置
            boolean newData = this.newData;
            String oldName = this.index.getName();
            String definition = this.definition.getTextTrim();
            // 解析为多条语句，注释内容不参与执行
            List<String> sqlList = DBSqlParser.getParser(definition, this.getDialect()).parseSql()
                    .stream().filter(StringUtil::isNotBlank).toList();
            if (CollectionUtil.isEmpty(sqlList)) {
                MessageBox.warn(I18nHelper.pleaseInputContent(), this.getWindow());
                return;
            }
            // 定义里改成新名称时按「新建对象」处理：只执行提交的语句，原索引保持不变，
            // 也不发布事件刷新列表；手动刷新后才能在树里看到新建的索引。
            String indexName = this.parseIndexName(sqlList);
            boolean nameChanged = StringUtil.isNotBlank(indexName)
                    && !StringUtil.equalsIgnoreCase(oldName, indexName);
            // 达梦聚集索引每表仅一个：改名（克隆）后以新名称再建会替换原聚集索引
            // 或被数据库拒绝。必须在执行任何 DDL 前明确提示，避免静默原地替换。
            // 新建（newData）不走此拦截：首次建立聚集索引是合法操作。
            if (!newData && nameChanged) {
                String definitionText = String.join("\n", sqlList);
                String clusterMessage = ShellIndexHelper.damengClusterCloneMessage(definitionText, this.getDialect());
                if (clusterMessage != null) {
                    throw new ShellException(clusterMessage);
                }
            }
            if (!newData && !nameChanged && this.needDropBeforeSave(sqlList)) {
                // 同名修改：多数数据库不支持直接改定义，仍由 DBClient 完成安全重建
                this.target.client().rebuildIndex(this.index, indexName, definition);
            } else if (!newData && nameChanged && (
                    this.getDialect() == DBDialect.DUCKDB
                            || this.getDialect() == DBDialect.CLICKHOUSE
                            || this.getDialect() == DBDialect.CRATEDB
                            || this.getDialect() == DBDialect.PHOENIX
                            || this.getDialect() == DBDialect.TDENGINE
                            || this.getDialect() == DBDialect.DERBY
            )) {
                // DuckDB 没有 ALTER INDEX RENAME，设计页修改索引名按重命名处理：
                // 重建新索引并删除旧索引，否则会残留旧索引且编辑器仍回显旧定义
                this.target.client().rebuildIndex(this.index, indexName, definition);
                ShellDBIndexEventUtil.renameIndex(this.target, this.index, indexName);
                this.index.setName(indexName);
                this.refreshIndexInfo(indexName);
            } else {
                // 新建，或在定义里改成新名称：直接执行提交的定义
                this.target.executeIndexSql(sqlList);
            }
            // 更新保存标志位
            this.unsaved = false;
            // 更新新数据标志位
            this.newData = false;
            // 仅在原对象本身被更新时同步本地信息；其它方言改名新建时保留原索引及其名称
            if ((newData || !nameChanged) && StringUtil.isNotBlank(indexName)) {
                this.refreshIndexInfo(indexName);
            }
            // 旧实现：直接刷新树节点，已改为由新增事件驱动（树视图统一订阅），原文注释保留待清理
//            this.target.reloadIndexes();
            // 仅新建发布新增事件；定义内改名按新对象处理，不自动刷新，等待手动刷新
            if (newData) {
                ShellDBIndexEventUtil.indexAdded(this.target, this.index);
            }
            // 重新读取索引定义
            FXUtil.runWait(this::initInfo);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        } finally {
            this.flushTab();
        }
    }

    /**
     * 更新索引名称与所属表
     *
     * @param indexName 索引名称
     */
    private void refreshIndexInfo(String indexName) {
        this.index.setName(indexName);
        try {
            for (DBIndex index : this.target.selectIndexes()) {
                if (StringUtil.equalsIgnoreCase(index.getName(), indexName)) {
                    this.index.setTableName(index.getTableName());
                    break;
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 解析索引名称
     *
     * @param sqlList SQL列表
     * @return 索引名称，未解析到返回null
     */
    private String parseIndexName(List<String> sqlList) {
        for (String sql : sqlList) {
            String indexName = ShellIndexHelper.parseIndexName(sql);
            if (StringUtil.isNotBlank(indexName)) {
                return indexName;
            }
        }
        return null;
    }

    /**
     * 保存前是否需要删除原索引
     *
     * @param sqlList SQL列表
     * @return 是否需要删除
     */
    private boolean needDropBeforeSave(List<String> sqlList) {
        // 索引名称不存在，或者未提交创建语句，无需删除
        if (StringUtil.isBlank(this.index.getName())
                || !ShellIndexHelper.requiresDropBeforeCreate(sqlList)) {
            return false;
        }
        return this.target.existIndex(this.index.getName());
    }

    /**
     * 获取数据库方言
     *
     * @return 数据库方言
     */
    private DBDialect getDialect() {
        return this.target.getDialect();
    }

    /**
     * 获取索引设计目标
     *
     * @return 索引设计目标
     */
    public ShellIndexTarget getTarget() {
        return target;
    }

    /**
     * 获取索引对象
     *
     * @return 索引对象
     */
    public DBIndex getIndex() {
        return index;
    }

    /**
     * 是否未保存
     *
     * @return 是否未保存
     */
    public boolean isUnsaved() {
        return unsaved;
    }

    /**
     * 是否新索引
     *
     * @return 是否新索引
     */
    public boolean isNew() {
        return newData;
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        // 监听事件
        NodeUtil.nodeOnCtrlS(this.getTab() == null ? null : this.getTab().getContent(), this::save);
        NodeUtil.nodeOnCtrlS(this.definition, this::save);
    }
}
