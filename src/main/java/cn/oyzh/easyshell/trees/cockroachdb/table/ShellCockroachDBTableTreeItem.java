package cn.oyzh.easyshell.trees.cockroachdb.table;

import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBTable;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTableTreeItemValue;
import cn.oyzh.easyshell.trees.cockroachdb.schema.ShellCockroachDBSchemaTreeItem;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBViewFactory;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * CockroachDB数据库树表节点
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellCockroachDBTableTreeItem extends ShellDBTableTreeItem<ShellDBTableTreeItemValue, CockroachDBTable, ShellCockroachDBClient, ShellDBTablesTreeItem<ShellCockroachDBClient>> {

    /**
     * 获取所属库名称
     *
     * @return 库名称
     */
    private String ownerDbName() {
        ShellCockroachDBSchemaTreeItem schemaItem = this.scopeItem();
        return schemaItem == null ? null : schemaItem.dbName();
    }

    // 旧实现：字段缓存与清空入口已由父类 ShellDBTableTreeItem 统一提供，原文注释保留待清理。
    //    /**
    //     * 表列信息缓存
    //     */
    //    private DBColumns<CockroachDBColumn> columns;

    /**
     * 构造CockroachDB数据库树表节点
     *
     * @param table    表
     * @param treeView 树视图
     */
    public ShellCockroachDBTableTreeItem(CockroachDBTable table, RichTreeView treeView) {
        super(treeView, table);
        this.setValue(new ShellDBTableTreeItemValue(this));
    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取表名称
    //     *
    //     * @return 表名称
    //     */
    //    public String tableName() {
    //        return this.objectName();
    //    }

    // 旧实现：把库名当模式名（分层方言错、Oracle/达梦直接 null），
    // 模式名已由 ShellDBSchemaTreeItem#schema() 沿父链提供，原文注释保留待清理
    //    /**
    //     * 获取模式名称
    //     *
    //     * @return 模式名称
    //     */
    //    public String schema() {
    //        return this.dbName();
    //    }

    // 旧实现：与 connect() 完全等价（仅别名），已统一为基类 connect()，原文注释保留待清理
    //    /**
    //     * 获取连接信息
    //     *
    //     * @return 连接信息
    //     */
    //    public ShellConnect info() {
    //        return this.parent().info();
    //    }

    // 旧实现：与 connectName() 完全等价（仅别名），已统一为基类 connectName()，原文注释保留待清理
    //    /**
    //     * 获取连接名称
    //     *
    //     * @return 连接名称
    //     */
    //    public String infoName() {
    //        return this.parent().infoName();
    //    }

    @Override
    public ShellCockroachDBSchemaTreeItem dbItem() {
        return (ShellCockroachDBSchemaTreeItem) this.parent().parent();
    }

    // 旧实现：已由父类 ShellDBTableTreeItem#open/#design 统一为模板方法，原文注释保留待清理
    //    @Override
    //    public void open() {
    //        ShellDBTableEventUtil.tableOpen(this, this.dbItem());
    //    }
    //
    //    @Override
    //    public void design() {
    //        this.reloadChild();
    //        ShellDBTableEventUtil.designTable(this.value(), this.dbItem());
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    @Override
    //    public void clear() {
    //        if (MessageBox.confirm(ShellI18nHelper.confirmClearTableData(this.tableName()), this.getWindow())) {
    //            try {
    //                this.dbItem().clearTable(this.tableName());
    //                ShellDBTableEventUtil.tableCleared(this, this.dbItem());
    //            } catch (Exception ex) {
    //                MessageBox.exception(ex, this.getWindow());
    //            }
    //        }
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    @Override
    //    public void truncate() {
    //        if (MessageBox.confirm(ShellI18nHelper.confirmTruncateTable(this.tableName()), this.getWindow())) {
    //            try {
    //                this.dbItem().truncateTable(this.tableName());
    //                ShellDBTableEventUtil.tableTruncated(this, this.dbItem());
    //            } catch (Exception ex) {
    //                MessageBox.exception(ex, this.getWindow());
    //            }
    //        }
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem#confirmDeleteMessage 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected String confirmDeleteMessage() {
    //        return ShellI18nHelper.confirmDeleteTable(this.tableName());
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem#dropObject 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected void dropObject() {
    //        this.dbItem().dropTable(this.tableName());
    //    }

    // 已由父类 ShellDBTableTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
    //    protected void onDropped() {
    //        ShellCockroachDBEventUtil.tableDropped(this, this.dbItem());
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem#renameObject 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected void renameObject(String oldName, String newName) {
    //        this.dbItem().renameTable(oldName, newName);
    //    }

    // 已由父类 ShellDBTableTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
    //    protected void onRenamed(String oldName, String newName) {
    //        ShellCockroachDBEventUtil.tableRenamed(oldName, newName, this.dbItem());
    //    }

    @Override
    public void dump() {
        // 旧实现：CockroachDBDataAdapter.scopeName(this.ownerDbName(), this.dbName())
        // 旧实现第二个参数取到的是库名而非模式名，拼装成「库.库」（如 postgres.postgres），导出/转储查不到所属模式的对象
        ShellCockroachDBViewFactory.dumpData(this.client(), this.dataScope(), this.tableName(), 2);
    }

    @Override
    public void export() {
        // 旧实现：CockroachDBDataAdapter.scopeName(this.ownerDbName(), this.dbName())
        // 旧实现第二个参数取到的是库名而非模式名，拼装成「库.库」（如 postgres.postgres），导出页表列表为空
        ShellCockroachDBViewFactory.exportData(this.client(), this.dataScope(), this.tableName());
    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    @Override
    //    public void cloneObject(boolean includeRecord) {
    //        StageManager.showMask(this.getWindow(), () -> this.doCloneTable(includeRecord));
    //    }

    // 已上移到基类：克隆流程（复制 → 重新查询 → 挂载到分组）由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 执行克隆表
//      *
//      * @param includeRecord 是否包含记录
//      */
//     @Override
//     protected void doCloneTable(boolean includeRecord) {
//         try {
//             String cloneTable = this.cloneName();
//             this.dbItem().cloneTable(this.tableName(), cloneTable, includeRecord);
//             CockroachDBTable table = this.dbItem().selectTable(cloneTable);
//             this.parent().addTable(table);
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }

    // 已由父类 ShellDBTableTreeItem 的统一实现取代，原文注释保留待清理。
    //    public void showInfo() {
    //        ShellInfoViewFactory.tableInfo(this::loadTableInfo);
    //    }

// @Override
    // 已上移到基类：表信息（注释/表空间/建表语句）由 ShellDBTableTreeItem#loadTableInfo 统一实现，原文注释保留待清理。
//     @Override
//     protected ShellInfoTable loadTableInfo() {
//         CockroachDBTable table = this.dbItem().selectTable(this.tableName());
//         if (table == null) {
//             return null;
//         }
//         return ShellInfoTable.of(DBDialect.COCKROACHDB, table.getName())
//                 .comment(table.getComment())
//                 .tableSpace(table.getTableSpace())
//                 .createDefinition(table.getCreateDefinition());
//     }

// @Override
    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     public void loadChild() {
//         try {
//             CockroachDBTable table = this.client().selectTable(this.ownerDbName(), this.dbName(), this.tableName());
//             if (table != null) {
//                 this.value().copy(table);
//             }
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 分页查询记录
//      *
//      * @param pageNo  页码
//      * @param limit   每页数量
//      * @param filters 过滤条件
//      * @param columns 列
//      * @return 分页数据
//      */
//     public Paging<CockroachDBRecord> recordPage(long pageNo, long limit, List<CockroachDBRecordFilter> filters, List<CockroachDBColumn> columns) {
//         DBRecordSelectParam<CockroachDBColumn, CockroachDBRecordPrimaryKey> param = new DBRecordSelectParam<>(this.ownerDbName(), this.dbName());
//         param.setLimit(limit);
//         param.setFilters(filters);
//         param.setColumns(columns);
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setDbName(this.ownerDbName());
//         param.setStart(pageNo * limit);
//         param.setTableName(this.tableName());
//         List<CockroachDBRecord> rows = this.client().selectRecords(param);
//         long count = this.client().selectRecordCount(param);
//         Paging<CockroachDBRecord> paging = new Paging<>(rows, limit, count);
//         paging.currentPage(pageNo);
//         return paging;
//     }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 查询列
    //     *
    //     * @return 列列表
    //     */
    //    public List<CockroachDBColumn> columns() {
    //        return this.client().selectColumns(new DBColumnSelectParam(this.ownerDbName(), this.dbName(), this.tableName()));
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 查询索引
    //     *
    //     * @return 索引列表
    //     */
    //    public List<CockroachDBIndex> indexes() {
    //        return this.client().selectIndexes(this.ownerDbName(), this.dbName(), this.tableName());
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 查询检查约束
    //     *
    //     * @return 检查约束列表
    //     */
    //    public List<CockroachDBCheck> checks() {
    //        return this.client().selectChecks(this.ownerDbName(), this.dbName(), this.tableName());
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 查询外键
    //     *
    //     * @return 外键列表
    //     */
    //    public List<CockroachDBForeignKey> foreignKeys() {
    //        return this.client().selectForeignKeys(this.ownerDbName(), this.dbName(), this.tableName());
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 查询触发器
    //     *
    //     * @return 触发器列表
    //     */
    //    public List<CockroachDBTrigger> triggers() {
    //        return this.client().selectTriggers(DBTriggerSelectParam.of(this.ownerDbName(), this.dbName(), this.tableName()));
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取主键列，优先返回自动递增列
    //     *
    //     * @return 主键列
    //     */
    //    public CockroachDBColumn getPrimaryKey() {
    //        if (this.columns == null) {
    //            this.columns = new DBColumns<>(this.columns());
    //        }
    //        CockroachDBColumn dbColumn = null;
    //        for (CockroachDBColumn column : this.columns.primaryKeys()) {
    //            if (column.isAutoIncrement()) {
    //                dbColumn = column;
    //                break;
    //            }
    //        }
    //        if (dbColumn == null) {
    //            for (CockroachDBColumn column : this.columns.primaryKeys()) {
    //                return column;
    //            }
    //        }
    //        return dbColumn;
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 判断是否存在主键
    //     *
    //     * @return 是否存在
    //     */
    //    public boolean hasPrimaryKey() {
    //        if (this.columns == null) {
    //            this.columns = new DBColumns<>(this.columns());
    //        }
    //        return !this.columns.primaryKeys().isEmpty();
    //    }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 新增记录
//      *
//      * @param recordData 记录数据
//      * @return 影响行数
//      */
//     public long insertRecord(DBRecordData recordData) {
//         return this.insertRecord(recordData, null);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 新增记录
//      *
//      * @param recordData 记录数据
//      * @param primaryKey 主键
//      * @return 影响行数
//      */
//     public long insertRecord(DBRecordData recordData, CockroachDBRecordPrimaryKey primaryKey) {
//         DBRecordInsertParam<CockroachDBRecordPrimaryKey> param = new DBRecordInsertParam<>(this.ownerDbName(), this.dbName());
//         param.setRecord(recordData);
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setDbName(this.ownerDbName());
//         param.setPrimaryKey(primaryKey);
//         param.setTableName(this.tableName());
//         return this.client().insertRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 删除记录
//      *
//      * @param recordData 记录数据
//      * @return 影响行数
//      */
//     public long deleteRecord(DBRecordData recordData) {
//         DBRecordDeleteParam<CockroachDBRecordPrimaryKey> param = new DBRecordDeleteParam<>(this.ownerDbName(), this.dbName());
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setDbName(this.ownerDbName());
//         param.setTableName(this.tableName());
//         param.setRecord(recordData);
//         return this.client().deleteRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 删除记录
//      *
//      * @param primaryKey 主键
//      * @return 影响行数
//      */
//     public long deleteRecord(CockroachDBRecordPrimaryKey primaryKey) {
//         DBRecordDeleteParam<CockroachDBRecordPrimaryKey> param = new DBRecordDeleteParam<>(this.ownerDbName(), this.dbName());
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setDbName(this.ownerDbName());
//         param.setTableName(this.tableName());
//         param.setPrimaryKey(primaryKey);
//         return this.client().deleteRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 查询记录
//      *
//      * @param primaryKey 主键
//      * @return 记录
//      */
//     public CockroachDBRecord selectRecord(CockroachDBRecordPrimaryKey primaryKey) {
//         DBRecordSelectParam<CockroachDBColumn, CockroachDBRecordPrimaryKey> param = new DBRecordSelectParam<>(this.ownerDbName(), this.dbName());
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setDbName(this.ownerDbName());
//         param.setTableName(this.tableName());
//         param.setPrimaryKey(primaryKey);
//         return this.client().selectRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 修改记录
//      *
//      * @param recordData 记录数据
//      * @param primaryKey 主键
//      * @return 影响行数
//      */
//     public long updateRecord(DBRecordData recordData, CockroachDBRecordPrimaryKey primaryKey) {
//         DBRecordUpdateParam<CockroachDBRecordPrimaryKey> param = new DBRecordUpdateParam<>(this.ownerDbName(), this.dbName());
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setDbName(this.ownerDbName());
//         param.setTableName(this.tableName());
//         param.setPrimaryKey(primaryKey);
//         param.setUpdateRecord(recordData);
//         return this.client().updateRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 修改记录
//      *
//      * @param recordData         记录数据
//      * @param originalRecordData 原始记录数据
//      * @return 影响行数
//      */
//     public long updateRecord(DBRecordData recordData, DBRecordData originalRecordData) {
//         DBRecordUpdateParam<CockroachDBRecordPrimaryKey> param = new DBRecordUpdateParam<>(this.ownerDbName(), this.dbName());
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setDbName(this.ownerDbName());
//         param.setTableName(this.tableName());
//         param.setUpdateRecord(recordData);
//         param.setRecord(originalRecordData);
//         return this.client().updateRecord(param);
//     }
}
