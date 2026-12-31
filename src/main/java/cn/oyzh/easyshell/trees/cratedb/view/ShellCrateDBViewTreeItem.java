package cn.oyzh.easyshell.trees.cratedb.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.cratedb.ShellCrateDBClient;
import cn.oyzh.easyshell.cratedb.object.CrateDBColumn;
import cn.oyzh.easyshell.cratedb.object.CrateDBRecordPrimaryKey;
import cn.oyzh.easyshell.cratedb.object.CrateDBView;
import cn.oyzh.easyshell.cratedb.object.CrateDBViewUpdateMapping;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.trees.cratedb.schema.ShellCrateDBSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBViewTreeItemValue;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

import java.util.List;
import java.util.Map;

/**
 * CrateDB 视图节点。
 * <p>
 * 视图通过客户端读写 information_schema.views 与保存查询定义，支持设计、重命名、删除、克隆与导出；
 * CrateDB 视图本身不支持 INSERT/UPDATE/DELETE，简单单表字段投影视图按更新映射写回基表来编辑记录，
 * 聚合、连接、计算主键等不可映射视图保持只读。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellCrateDBViewTreeItem extends ShellDBViewTreeItem<ShellDBViewTreeItemValue, CrateDBView, ShellCrateDBClient, ShellDBViewsTreeItem<ShellCrateDBClient>> {

    /**
     * 构造视图节点
     *
     * @param view     视图对象
     * @param treeView 树视图
     */
    public ShellCrateDBViewTreeItem(CrateDBView view, RichTreeView treeView) {
        super(treeView, view);
        super.setFilterable(true);
        this.setValue(new ShellDBViewTreeItemValue(this));
    }

    @Override
    public ShellCrateDBSchemaTreeItem dbItem() {
        return this.scopeItem();
    }

    @Override
    public DBColumns<CrateDBColumn> columns() {
        return this.viewColumns();
    }

    @Override
    public DBColumns<CrateDBColumn> viewColumns() {
        DBColumns<CrateDBColumn> columns = DBColumns.of(super.columns());
        CrateDBViewUpdateMapping mapping = this.client().viewUpdateMapping(
                this.dbName(), this.schema(), this.viewName(), columns);
        this.value().setColumns(columns);
        this.value().setUpdateMapping(mapping);
        if (mapping != null) {
            mapping.applyTo(columns);
        }
        return columns;
    }

    @Override
    public boolean isUpdatable() {
        if (this.value().getUpdateMapping() == null) {
            this.viewColumns();
        }
        return super.isUpdatable();
    }

    @Override
    public DBRecord selectRecord(DBRecordPrimaryKey<?> primaryKey) {
        DBRecordSelectParam<DBColumn, DBRecordPrimaryKey<?>> param =
                new DBRecordSelectParam<>(this.dbName(), this.schema());
        // 查询视图记录保持使用视图主键列名，避免字段重命名后仍按基表列名过滤视图
        param.setPrimaryKey(primaryKey);
        param.setTableName(this.viewName());
        this.client().applyScope(param, this.dbName(), this.schema());
        return this.client().selectRecord(param);
    }

    @Override
    protected String writeTableName() {
        return this.requireUpdateMapping().getTableName();
    }

    @Override
    protected DBRecordPrimaryKey<?> mapPrimaryKey(DBRecordPrimaryKey<?> primaryKey) {
        if (primaryKey == null) {
            return null;
        }
        CrateDBViewUpdateMapping mapping = this.requireUpdateMapping();
        String sourceName = mapping.sourceColumn(primaryKey.getColumnName());
        if (StringUtil.isBlank(sourceName)) {
            return null;
        }
        CrateDBColumn sourceColumn = this.baseColumns(mapping).stream()
                .filter(column -> StringUtil.equalsIgnoreCase(column.getName(), sourceName))
                .findFirst()
                .orElse(null);
        CrateDBRecordPrimaryKey result = new CrateDBRecordPrimaryKey();
        result.setColumn(sourceColumn);
        result.setColumnName(sourceName);
        result.setData(primaryKey.getData());
        result.setOriginalData(primaryKey.getOriginalData());
        result.setReturnData(primaryKey.getReturnData());
        result.setAutoIncrement(sourceColumn != null && sourceColumn.isAutoIncrement());
        return result;
    }

    @Override
    protected DBRecordData mapRecordData(DBRecordData recordData) {
        if (recordData == null) {
            return null;
        }
        CrateDBViewUpdateMapping mapping = this.requireUpdateMapping();
        List<CrateDBColumn> sourceColumns = this.baseColumns(mapping);
        DBRecordData result = new DBRecordData();
        for (Map.Entry<DBColumn, Object> entry : recordData.entrySet()) {
            String sourceName = mapping.sourceColumn(entry.getKey().getName());
            if (StringUtil.isBlank(sourceName)) {
                continue;
            }
            CrateDBColumn sourceColumn = sourceColumns.stream()
                    .filter(column -> StringUtil.equalsIgnoreCase(column.getName(), sourceName))
                    .findFirst()
                    .orElse(null);
            if (sourceColumn != null) {
                result.put(sourceColumn, entry.getValue());
            }
        }
        return result;
    }

    private CrateDBViewUpdateMapping requireUpdateMapping() {
        CrateDBViewUpdateMapping mapping = this.value().getUpdateMapping();
        if (mapping == null) {
            this.viewColumns();
            mapping = this.value().getUpdateMapping();
        }
        if (mapping == null) {
            throw new IllegalStateException("CrateDB view is not updatable: " + this.viewName());
        }
        return mapping;
    }

    private List<CrateDBColumn> baseColumns(CrateDBViewUpdateMapping mapping) {
        return this.client().selectColumns(new DBColumnSelectParam(this.dbName(), this.schema(), mapping.getTableName()));
    }

    @Override
    protected boolean recordReadonly() {
        // 简单单表字段投影视图按基表映射编辑，聚合/连接/计算主键等不可映射查询保持只读
        return !this.isUpdatable();
    }

    @Override
    public void export() {
        ShellDataViewFactory.exportData(this.client(), this.dataScope(), this.viewName(), 0, null, true);
    }

    @Override
    protected ShellInfoDefinition loadViewInfo() {
        CrateDBView view = this.client().selectView(this.client().viewParam(this.dbName(), this.schema(), this.viewName()));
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
        CrateDBView view = new CrateDBView();
        view.setDbName(this.dbName());
        view.setSchema(this.schema());
        view.setName(this.viewName());
        this.client().dropView(view);
    }

    @Override
    protected void renameObject(String oldName, String newName) {
        this.client().renameView(new DBRenameParam(this.dbName(), this.schema(), oldName, newName));
    }

    @Override
    protected void onRenamed(String oldName, String newName) {
        super.onRenamed(oldName, newName);
        this.value().setColumns(null);
        this.parent().doSort();
    }
}
