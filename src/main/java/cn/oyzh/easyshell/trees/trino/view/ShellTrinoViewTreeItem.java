package cn.oyzh.easyshell.trees.trino.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.trino.ShellTrinoClient;
import cn.oyzh.easyshell.trino.object.TrinoColumn;
import cn.oyzh.easyshell.trino.object.TrinoRecordPrimaryKey;
import cn.oyzh.easyshell.trino.object.TrinoView;
import cn.oyzh.easyshell.trino.object.TrinoViewUpdateMapping;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBViewTreeItemValue;
import cn.oyzh.easyshell.trees.trino.database.ShellTrinoDatabaseTreeItem;
import cn.oyzh.easyshell.trees.trino.schema.ShellTrinoSchemaTreeItem;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

import java.util.List;
import java.util.Map;

/**
 * Trino 视图节点。
 * <p>
 * 视图支持打开数据、设计、重命名、删除、导出、克隆与视图信息；Trino 视图本身不能直接写入，
 * 单表纯字段投影的简单视图按更新映射把记录追加写入基表，聚合、连接、子查询等不可映射视图保持只读。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTrinoViewTreeItem extends ShellDBViewTreeItem<ShellDBViewTreeItemValue, TrinoView, ShellTrinoClient, ShellDBViewsTreeItem<ShellTrinoClient>> {

    /**
     * 更新映射是否已解析
     */
    private boolean updateMappingResolved;

    /**
     * 构造视图节点
     *
     * @param view     视图对象
     * @param treeView 树视图
     */
    public ShellTrinoViewTreeItem(TrinoView view, RichTreeView treeView) {
        super(treeView, view);
        this.setValue(new ShellDBViewTreeItemValue(this));
    }

    @Override
    protected ShellTrinoSchemaTreeItem dbItem() {
        return this.scopeItem();
    }

    @Override
    public DBColumns<TrinoColumn> columns() {
        return this.viewColumns();
    }

    @Override
    public DBColumns<TrinoColumn> viewColumns() {
        DBColumns<TrinoColumn> columns = DBColumns.of(super.columns());
        TrinoViewUpdateMapping mapping = this.client().viewUpdateMapping(this.dbName(), this.schema(), this.viewName(), columns);
        this.value().setColumns(columns);
        this.value().setUpdateMapping(mapping);
        this.updateMappingResolved = true;
        return columns;
    }

    @Override
    public boolean isUpdatable() {
        if (!this.updateMappingResolved && this.value().getUpdateMapping() == null) {
            this.viewColumns();
        }
        return super.isUpdatable();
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
        TrinoViewUpdateMapping mapping = this.requireUpdateMapping();
        String sourceName = mapping.sourceColumn(primaryKey.getColumnName());
        if (StringUtil.isBlank(sourceName)) {
            return null;
        }
        TrinoColumn sourceColumn = this.baseColumns(mapping).stream()
                .filter(column -> StringUtil.equalsIgnoreCase(column.getName(), sourceName))
                .findFirst()
                .orElse(null);
        TrinoRecordPrimaryKey result = new TrinoRecordPrimaryKey();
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
        TrinoViewUpdateMapping mapping = this.requireUpdateMapping();
        List<TrinoColumn> sourceColumns = this.baseColumns(mapping);
        DBRecordData result = new DBRecordData();
        for (Map.Entry<DBColumn, Object> entry : recordData.entrySet()) {
            if (entry.getKey() == null) {
                continue;
            }
            String sourceName = mapping.sourceColumn(entry.getKey().getName());
            if (StringUtil.isBlank(sourceName)) {
                continue;
            }
            TrinoColumn sourceColumn = sourceColumns.stream()
                    .filter(column -> StringUtil.equalsIgnoreCase(column.getName(), sourceName))
                    .findFirst()
                    .orElse(null);
            if (sourceColumn != null) {
                result.put(sourceColumn, entry.getValue());
            }
        }
        return result;
    }

    private TrinoViewUpdateMapping requireUpdateMapping() {
        TrinoViewUpdateMapping mapping = this.value().getUpdateMapping();
        if (mapping == null && !this.updateMappingResolved) {
            this.viewColumns();
            mapping = this.value().getUpdateMapping();
        }
        if (mapping == null) {
            throw new IllegalStateException("Trino view is not updatable: " + this.viewName());
        }
        return mapping;
    }

    private List<TrinoColumn> baseColumns(TrinoViewUpdateMapping mapping) {
        return this.client().selectColumns(new DBColumnSelectParam(this.dbName(), this.schema(), mapping.getTableName()));
    }

    @Override
    protected boolean recordReadonly() {
        // 简单单表投影视图按基表映射追加记录，非简单视图保持只读
        return !this.isUpdatable();
    }

    @Override
    protected ShellInfoDefinition loadViewInfo() {
        DBViewSelectParam param = new DBViewSelectParam(this.dbName(), this.schema(), this.viewName());
        param.setFull(true);
        TrinoView view = this.client().selectView(param);
        if (view == null) {
            return null;
        }
        return ShellInfoDefinition.of(DBDialect.TRINO, view.getName())
                .comment(view.getComment())
                .definition(view.getDefinition())
                .createDefinition(this.client().showCreateView(view));
    }
}
