package cn.oyzh.easyshell.trees.clickhouse.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.clickhouse.ShellClickhouseClient;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseColumn;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseRecordPrimaryKey;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseView;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseViewUpdateMapping;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBViewTreeItemValue;
import cn.oyzh.easyshell.trees.clickhouse.database.ShellClickhouseDatabaseTreeItem;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

import java.util.List;
import java.util.Map;

/**
 * clickhouse视图节点
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ShellClickhouseViewTreeItem extends ShellDBViewTreeItem<ShellDBViewTreeItemValue, ClickhouseView, ShellClickhouseClient, ShellDBViewsTreeItem<ShellClickhouseClient>> {

    /**
     * 构造视图节点
     *
     * @param view     视图对象
     * @param treeView 树视图
     */
    public ShellClickhouseViewTreeItem(ClickhouseView view, RichTreeView treeView) {
        super(treeView, view);
        this.setValue(new ShellDBViewTreeItemValue(this));
    }

    @Override
    public DBColumns<ClickhouseColumn> columns() {
        return this.viewColumns();
    }

    @Override
    public DBColumns<ClickhouseColumn> viewColumns() {
        DBColumns<ClickhouseColumn> columns = DBColumns.of(super.columns());
        this.value().setColumns(columns);
        ClickhouseViewUpdateMapping mapping = this.client().viewUpdateMapping(
                this.dbName(), this.viewName(), columns);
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
    protected boolean recordReadonly() {
        return !this.isUpdatable();
    }

    @Override
    protected String writeTableName() {
        return this.requireUpdateMapping().getTableName();
    }

    @Override
    public DBRecord selectRecord(DBRecordPrimaryKey<?> primaryKey) {
        DBRecordSelectParam<DBColumn, DBRecordPrimaryKey<?>> param =
                new DBRecordSelectParam<>(this.dbName(), this.schema());
        param.setPrimaryKey(primaryKey);
        param.setTableName(this.viewName());
        this.client().applyScope(param, this.dbName(), this.schema());
        return this.client().selectRecord(param);
    }

    @Override
    protected DBRecordPrimaryKey<?> mapPrimaryKey(DBRecordPrimaryKey<?> primaryKey) {
        if (primaryKey == null) {
            return null;
        }
        ClickhouseViewUpdateMapping mapping = this.requireUpdateMapping();
        String sourceName = mapping.sourceColumn(primaryKey.getColumnName());
        if (StringUtil.isBlank(sourceName)) {
            return null;
        }
        ClickhouseColumn sourceColumn = this.client().<ClickhouseColumn>selectColumns(
                        new DBColumnSelectParam(this.dbName(), this.schema(), mapping.getTableName()))
                .stream()
                .filter(column -> StringUtil.equalsIgnoreCase(column.getName(), sourceName))
                .findFirst().orElse(null);
        ClickhouseRecordPrimaryKey result = new ClickhouseRecordPrimaryKey();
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
        ClickhouseViewUpdateMapping mapping = this.requireUpdateMapping();
        List<ClickhouseColumn> sourceColumns = this.client().<ClickhouseColumn>selectColumns(
                new DBColumnSelectParam(this.dbName(), this.schema(), mapping.getTableName()));
        DBRecordData result = new DBRecordData();
        for (Map.Entry<DBColumn, Object> entry : recordData.entries()) {
            String sourceName = mapping.sourceColumn(entry.getKey().getName());
            if (StringUtil.isBlank(sourceName)) {
                continue;
            }
            ClickhouseColumn sourceColumn = sourceColumns.stream()
                    .filter(column -> StringUtil.equalsIgnoreCase(column.getName(), sourceName))
                    .findFirst().orElse(null);
            if (sourceColumn != null && !sourceColumn.isGenerated()) {
                result.put(sourceColumn, entry.getValue());
            }
        }
        return result;
    }

    /**
     * 获取并校验更新映射
     *
     * @return 更新映射
     */
    private ClickhouseViewUpdateMapping requireUpdateMapping() {
        ClickhouseViewUpdateMapping mapping = this.value().getUpdateMapping();
        if (mapping == null) {
            this.viewColumns();
            mapping = this.value().getUpdateMapping();
        }
        if (mapping == null) {
            throw new IllegalStateException("ClickHouse view is not updatable: " + this.viewName());
        }
        return mapping;
    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取视图名称
    //     *
    //     * @return 视图名称
    //     */
    //    public String viewName() {
    //        return this.objectName();
    //    }

    @Override
    public ShellClickhouseDatabaseTreeItem dbItem() {
        return (ShellClickhouseDatabaseTreeItem) this.parent().parent();
    }

    // 旧实现：已由父类 ShellDBViewTreeItem#open/#design 统一为模板方法，原文注释保留待清理
    //    @Override
    //    public void open() {
    //        ShellDBViewEventUtil.viewOpen(this, this.dbItem());
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem#open/#design 统一为模板方法，原文注释保留待清理
    //    @Override
    //    public void design() {
    //        ShellDBViewEventUtil.designView(this.value(), this.dbItem());
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem#confirmDeleteMessage 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected String confirmDeleteMessage() {
    //        return ShellI18nHelper.confirmDeleteView(this.viewName());
    //    }

    @Override
    protected void dropObject() {
        this.dbItem().dropView(this.value());
    }

    // 已由父类 ShellDBViewTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
//    protected void onDropped() {
//        ShellClickhouseEventUtil.dropView(this);
//    }

    @Override
    protected void renameObject(String oldName, String newName) {
        this.dbItem().renameView(oldName, newName);
    }

    // 已由父类 ShellDBViewTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
//    protected void onRenamed(String oldName, String newName) {
//        ShellClickhouseEventUtil.viewRenamed(oldName, newName, this.dbItem());
//    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    @Override
    //    public void cloneObject() {
    //        StageManager.showMask(this.getWindow(), this::doCloneView);
    //    }

    // 已上移到基类：克隆流程（复制 → 重新查询 → 挂载到分组）由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 执行克隆视图
//      */
//     @Override
//     protected void doCloneView() {
//         try {
//             String cloneView = this.cloneName();
//             this.dbItem().cloneView(this.viewName(), cloneView);
//             ClickhouseView view = this.dbItem().selectView(cloneView);
//             this.dbItem().getViewTypeChild().addView(view);
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }

    // 已由父类 ShellDBViewTreeItem 的统一实现取代，原文注释保留待清理。
//    public void showInfo() {
//        ShellInfoViewFactory.viewInfo(this::loadViewInfo);
//    }

    @Override
    protected ShellInfoDefinition loadViewInfo() {
        ClickhouseView view = this.dbItem().selectView(this.viewName());
        if (view == null) {
            return null;
        }
        return ShellInfoDefinition.of(this.getDialect(), view.getName())
                .comment(view.getComment())
                .definition(view.getDefinition())
                .createDefinition(view.getCreateDefinition());
    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取视图列信息
    //     *
    //     * @return 视图列信息
    //     */
    //    public DBColumns<ClickhouseColumn> viewColumns() {
    //        this.value().setColumns(new DBColumns<>(this.columns()));
    //        return (DBColumns<ClickhouseColumn>) this.value().getColumns();
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取视图列列表
    //     *
    //     * @return 视图列列表
    //     */
    //    public DBColumns<ClickhouseColumn> columns() {
    //        return new DBColumns<>(this.client().viewColumns(new DBColumnSelectParam(this.dbName(), null, this.viewName())));
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取主键列
    //     *
    //     * @return 主键列
    //     */
    //    public ClickhouseColumn getPrimaryKey() {
    //        if (this.value().getColumns() == null) {
    //            this.viewColumns();
    //        }
    //        return (ClickhouseColumn) DBColumnUtil.getPrimaryKey(this.value().columns());
    //    }

    // 旧实现：已由父类 ShellDBViewTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 视图是否可更新
    //     *
    //     * @return 是否可更新
    //     */
    //    public boolean isUpdatable() {
    //        return this.value().isUpdatable();
    //    }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 分页查询视图记录
//      *
//      * @param pageNo  页码
//      * @param limit   每页大小
//      * @param filters 过滤条件
//      * @param columns 列信息
//      * @return 分页结果
//      */
//     public Paging<ClickhouseRecord> recordPage(long pageNo, long limit, List<ClickhouseRecordFilter> filters, List<ClickhouseColumn> columns) {
//         DBRecordSelectParam<ClickhouseColumn, ClickhouseRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName(), null);
//         param.setLimit(limit);
//         param.setFilters(filters);
//         param.setColumns(columns);
//         param.setStart(pageNo * limit);
//         param.setDbName(this.dbName());
//         param.setTableName(this.viewName());
//         List<ClickhouseRecord> records = this.client().viewRecords(param);
//         long count = this.client().selectRecordCount(param);
//         Paging<ClickhouseRecord> paging = new Paging<>(records, limit, count);
//         paging.currentPage(pageNo);
//         return paging;
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 新增视图记录
//      *
//      * @param recordData 记录数据
//      * @return 受影响行数
//      */
//     public long insertRecord(DBRecordData recordData) {
//         return this.insertRecord(recordData, null);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 新增视图记录
//      *
//      * @param recordData 记录数据
//      * @param primaryKey 主键
//      * @return 受影响行数
//      */
//     public long insertRecord(DBRecordData recordData, ClickhouseRecordPrimaryKey primaryKey) {
//         DBRecordInsertParam<ClickhouseRecordPrimaryKey> param = new DBRecordInsertParam<>(this.dbName(), null);
//         param.setRecord(recordData);
//         param.setDbName(this.dbName());
//         param.setPrimaryKey(primaryKey);
//         param.setTableName(this.viewName());
//         return this.client().insertRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 删除视图记录
//      *
//      * @param recordData 记录数据
//      * @return 受影响行数
//      */
//     public long deleteRecord(DBRecordData recordData) {
//         DBRecordDeleteParam<ClickhouseRecordPrimaryKey> param = new DBRecordDeleteParam<>(this.dbName(), null);
//         param.setRecord(recordData);
//         param.setDbName(this.dbName());
//         param.setTableName(this.viewName());
//         return this.client().deleteRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 删除视图记录
//      *
//      * @param primaryKey 主键
//      * @return 受影响行数
//      */
//     public long deleteRecord(ClickhouseRecordPrimaryKey primaryKey) {
//         DBRecordDeleteParam<ClickhouseRecordPrimaryKey> param = new DBRecordDeleteParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setTableName(this.viewName());
//         param.setPrimaryKey(primaryKey);
//         return this.client().deleteRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 查询单条视图记录
//      *
//      * @param primaryKey 主键
//      * @return 视图记录
//      */
//     public ClickhouseRecord selectRecord(ClickhouseRecordPrimaryKey primaryKey) {
//         DBRecordSelectParam<ClickhouseColumn, ClickhouseRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setTableName(this.viewName());
//         param.setPrimaryKey(primaryKey);
//         return this.client().selectRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 更新视图记录
//      *
//      * @param recordData 记录数据
//      * @param primaryKey 主键
//      * @return 受影响行数
//      */
//     public long updateRecord(DBRecordData recordData, ClickhouseRecordPrimaryKey primaryKey) {
//         DBRecordUpdateParam<ClickhouseRecordPrimaryKey> param = new DBRecordUpdateParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setTableName(this.viewName());
//         param.setPrimaryKey(primaryKey);
//         param.setUpdateRecord(recordData);
//         return this.client().updateRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 更新视图记录
//      *
//      * @param recordData         记录数据
//      * @param originalRecordData 原始记录数据
//      * @return 受影响行数
//      */
//     public long updateRecord(DBRecordData recordData, DBRecordData originalRecordData) {
//         DBRecordUpdateParam<ClickhouseRecordPrimaryKey> param = new DBRecordUpdateParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setTableName(this.viewName());
//         param.setUpdateRecord(recordData);
//         param.setRecord(originalRecordData);
//         return this.client().updateRecord(param);
//     }

    // 旧实现：与 connectName() 完全等价（仅别名），已统一为基类 connectName()，原文注释保留待清理
//    /**
//     * 获取连接名称
//     *
//     * @return 连接名称
//     */
//    public String infoName() {
//        return this.parent().infoName();
//    }
}
