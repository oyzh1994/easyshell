package cn.oyzh.easyshell.trees.questdb.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.questdb.ShellQuestdbClient;
import cn.oyzh.easyshell.questdb.object.QuestdbColumn;
import cn.oyzh.easyshell.questdb.object.QuestdbRecordPrimaryKey;
import cn.oyzh.easyshell.questdb.object.QuestdbView;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.trees.questdb.root.ShellQuestdbRootTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBViewTreeItemValue;
import cn.oyzh.easyshell.util.questdb.ShellQuestdbViewUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

import java.util.List;
import java.util.Map;

/**
 * QuestDB 视图节点。
 * <p>
 * 视图基于 SQL 定义（{@code CREATE VIEW ... AS SELECT ...}），支持设计、重命名、删除、克隆与导出；
 * QuestDB 不支持直接修改视图，简单单表查询视图的记录写入映射回基础表，聚合、连接、计算列等复杂查询保持只读。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellQuestdbViewTreeItem extends ShellDBViewTreeItem<ShellDBViewTreeItemValue, DBView, ShellQuestdbClient, ShellDBViewsTreeItem<ShellQuestdbClient>> {

    /**
     * 构造视图节点
     *
     * @param view     视图对象
     * @param treeView 树视图
     */
    public ShellQuestdbViewTreeItem(DBView view, RichTreeView treeView) {
        super(treeView, view);
        super.setFilterable(true);
        this.setValue(new ShellDBViewTreeItemValue(this));
    }

    @Override
    public ShellQuestdbRootTreeItem dbItem() {
        return this.scopeItem();
    }

    @Override
    public DBColumns<QuestdbColumn> columns() {
        return DBColumns.of(super.columns());
    }

    @Override
    protected boolean recordReadonly() {
        // 简单单表查询视图可更新，复杂查询（聚合/连接/计算列等）保持只读
        return !this.isUpdatable();
    }

    @Override
    protected String writeTableName() {
        return this.requireUpdatableTable();
    }

    @Override
    protected DBRecordPrimaryKey<?> mapPrimaryKey(DBRecordPrimaryKey<?> primaryKey) {
        if (primaryKey == null) {
            return null;
        }
        QuestdbColumn sourceColumn = this.sourceColumn(primaryKey.getColumnName());
        if (sourceColumn == null) {
            return null;
        }
        QuestdbRecordPrimaryKey result = new QuestdbRecordPrimaryKey();
        result.setColumn(sourceColumn);
        result.setColumnName(sourceColumn.getName());
        result.setData(primaryKey.getData());
        result.setOriginalData(primaryKey.getOriginalData());
        result.setReturnData(primaryKey.getReturnData());
        result.setAutoIncrement(sourceColumn.isAutoIncrement());
        return result;
    }

    @Override
    protected DBRecordData mapRecordData(DBRecordData recordData) {
        if (recordData == null) {
            return null;
        }
        List<QuestdbColumn> sourceColumns = this.sourceColumns();
        DBRecordData result = new DBRecordData();
        for (Map.Entry<DBColumn, Object> entry : recordData.entries()) {
            if (entry.getKey() == null) {
                continue;
            }
            QuestdbColumn sourceColumn = sourceColumns.stream()
                    .filter(column -> StringUtil.equalsIgnoreCase(column.getName(), entry.getKey().getName()))
                    .findFirst().orElse(null);
            if (sourceColumn != null) {
                result.put(sourceColumn, entry.getValue());
            }
        }
        return result;
    }

    /**
     * 获取可更新视图的基础表字段
     *
     * @return 基础表字段集合
     */
    private List<QuestdbColumn> sourceColumns() {
        return this.client().selectColumns(
                new DBColumnSelectParam(this.dbName(), this.schema(), this.requireUpdatableTable()));
    }

    /**
     * 获取可更新视图对应的基础表字段
     *
     * @param viewColumnName 视图字段名
     * @return 基础表字段
     */
    private QuestdbColumn sourceColumn(String viewColumnName) {
        if (StringUtil.isBlank(viewColumnName)) {
            return null;
        }
        return this.sourceColumns().stream()
                .filter(column -> StringUtil.equalsIgnoreCase(column.getName(), viewColumnName))
                .findFirst().orElse(null);
    }

    /**
     * 获取可更新视图的基础表名
     *
     * @return 基础表名
     */
    private String requireUpdatableTable() {
        String tableName = ShellQuestdbViewUtil.updatableTable(this.value().getDefinition());
        if (StringUtil.isBlank(tableName)) {
            throw new IllegalStateException("QuestDB view is not updatable: " + this.viewName());
        }
        return tableName;
    }

    @Override
    public void export() {
        ShellDataViewFactory.exportData(this.client(), this.dataScope(), this.viewName(), 0, null, true);
    }

    @Override
    protected ShellInfoDefinition loadViewInfo() {
        QuestdbView view = this.client().selectView(this.client().viewParam(this.dbName(), null, this.viewName()));
        if (view == null) {
            return null;
        }
        return ShellInfoDefinition.of(this.getDialect(), view.getName())
                .comment(view.getComment())
                .definition(view.getDefinition())
                .createDefinition(view.getCreateDefinition());
    }

    @Override
    protected void dropObject() {
        QuestdbView view = new QuestdbView();
        view.setDbName(this.dbName());
        view.setName(this.viewName());
        this.client().dropView(view);
    }

    @Override
    protected void renameObject(String oldName, String newName) {
        this.client().renameView(new DBRenameParam(this.dbName(), null, oldName, newName));
    }

    @Override
    protected void onRenamed(String oldName, String newName) {
        super.onRenamed(oldName, newName);
        this.value().setColumns(null);
        this.parent().doSort();
    }
}
