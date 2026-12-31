package cn.oyzh.easyshell.trees.tdengine.table;

import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.db.info.ShellInfoTable;
import cn.oyzh.easyshell.tdengine.ShellTdengineClient;
import cn.oyzh.easyshell.tdengine.object.TdengineTable;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.tdengine.database.ShellTdengineDatabaseTreeItem;
import cn.oyzh.easyshell.util.tdengine.ShellTdengineViewFactory;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * tdengine表节点
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellTdengineTableTreeItem extends ShellDBTableTreeItem<ShellTdengineTableTreeItemValue, TdengineTable, ShellTdengineClient, ShellDBTablesTreeItem<ShellTdengineClient>> {

    // 旧实现：字段缓存与清空入口已由父类 ShellDBTableTreeItem 统一提供，原文注释保留待清理。
    //    /**
    //     * 表列信息缓存
    //     */
    //    private DBColumns<TdengineColumn> columns;

    /**
     * 构造表节点
     *
     * @param table    表对象
     * @param treeView 树视图
     */
    public ShellTdengineTableTreeItem(TdengineTable table, RichTreeView treeView) {
        super(treeView, table);
        this.setValue(new ShellTdengineTableTreeItemValue(this));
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

    @Override
    public ShellTdengineDatabaseTreeItem dbItem() {
        return (ShellTdengineDatabaseTreeItem) this.parent().parent();
    }

    // 旧实现：与 connect() 完全等价（仅别名），已统一为基类 connect()，原文注释保留待清理
    //    /**
    //     * 获取tdengine信息
    //     *
    //     * @return tdengine信息
    //     */
    //    public ShellConnect info() {
    //        return this.parent().info();
    //    }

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
    //        if (MessageBox.confirm(ShellI18nHelper.confirmClearTable(this.tableName()), this.getWindow())) {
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

    @Override
    protected void dropObject() {
        // 保留表的真实类型，确保超级表使用 DROP STABLE，普通表/子表使用 DROP TABLE
        this.dbItem().client().dropTable(this.value());
    }

    // 已由父类 ShellDBTableTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
    //    protected void onDropped() {
    //        ShellTdengineEventUtil.tableDropped(this, this.dbItem());
    //    }

    @Override
    protected void renameObject(String oldName, String newName) {
        this.dbItem().renameTable(oldName, newName);
    }

    // 已由父类 ShellDBTableTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
    //    protected void onRenamed(String oldName, String newName) {
    //        ShellTdengineEventUtil.tableRenamed(oldName, newName, this.dbItem());
    //    }

    @Override
    protected boolean clearSupported() {
        return false;
    }

    @Override
    protected boolean truncateSupported() {
        return false;
    }

    @Override
    public void dump() {
        ShellTdengineViewFactory.dumpData(this.client(), this.dataScope(), this.tableName(), 2);
    }

    @Override
    public void export() {
        ShellTdengineViewFactory.exportData(this.client(), this.dataScope(), this.tableName());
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
//             TdengineTable tdengineTable = this.dbItem().selectTable(cloneTable);
//             this.dbItem().getTableTypeChild().addTable(tdengineTable);
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }

    // 已由父类 ShellDBTableTreeItem 的统一实现取代，原文注释保留待清理。
    //    public void showInfo() {
    //        ShellInfoViewFactory.tableInfo(this::loadTableInfo);
    //    }

    @Override
    protected ShellInfoTable loadTableInfo() {
        TdengineTable table = this.dbItem().selectTable(this.tableName());
        if (table == null) {
            return null;
        }
        ShellInfoTable data = ShellInfoTable.of(DBDialect.TDENGINE, table.getName())
                .comment(table.getComment())
                .createDefinition(table.getCreateDefinition());
        return data;
    }

// @Override
    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     public void loadChild() {
//         try {
//             DBTableSelectParam param = new DBTableSelectParam(this.dbName(), null);
//             param.setFull(true);
//             param.setDbName(this.dbName());
//             param.setTableName(this.tableName());
//             TdengineTable table = this.client().selectTable(param);
//             if (table != null) {
//                 this.value().copy(table);
//             }
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 分页查询表记录
//      *
//      * @param pageNo  页码
//      * @param limit   每页大小
//      * @param filters 过滤条件
//      * @param columns 列信息
//      * @return 分页结果
//      */
//     public Paging<TdengineRecord> recordPage(long pageNo, long limit, List<TdengineRecordFilter> filters, List<TdengineColumn> columns) {
//         DBRecordSelectParam<TdengineColumn, TdengineRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName(), null);
//         param.setLimit(limit);
//         param.setFilters(filters);
//         param.setColumns(columns);
//         param.setDbName(this.dbName());
//         param.setStart(pageNo * limit);
//         param.setTableName(this.tableName());
//         List<TdengineRecord> rows = this.client().selectRecords(param);
//         long count = this.client().selectRecordCount(param);
//         Paging<TdengineRecord> paging = new Paging<>(rows, limit, count);
//         paging.currentPage(pageNo);
//         return paging;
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

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取表列列表
    //     *
    //     * @return 表列列表
    //     */
    //    public List<TdengineColumn> columns() {
    //        return this.client().selectColumns(new DBColumnSelectParam(this.dbName(), this.schema(), this.tableName()));
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取表索引列表
    //     *
    //     * @return 表索引列表
    //     */
    //    public List<TdengineIndex> indexes() {
    //        return this.client().selectIndexes(this.dbName(), null, this.tableName());
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取表检查约束列表
    //     *
    //     * @return 表检查约束列表
    //     */
    //    public List<TdengineCheck> checks() {
    //        return this.client().selectChecks(this.dbName(), null, this.tableName());
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取表外键列表
    //     *
    //     * @return 表外键列表
    //     */
    //    public List<TdengineForeignKey> foreignKeys() {
    //        return this.client().selectForeignKeys(this.dbName(), null, this.tableName());
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取表触发器列表
    //     *
    //     * @return 表触发器列表
    //     */
    //    public List<TdengineTrigger> triggers() {
    //        return this.client().selectTriggers(DBTriggerSelectParam.of(this.dbName(), null, this.tableName()));
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取主键列，优先返回自动递增列
    //     *
    //     * @return 主键列
    //     */
    //    public TdengineColumn getPrimaryKey() {
    //        if (this.columns == null) {
    //            this.columns = new DBColumns<>(this.columns());
    //        }
    //        TdengineColumn dbColumn = null;
    //        for (TdengineColumn column : this.columns.primaryKeys()) {
    //            if (column.isAutoIncrement()) {
    //                dbColumn = column;
    //                break;
    //            }
    //        }
    //        if (dbColumn == null) {
    //            for (TdengineColumn column : this.columns.primaryKeys()) {
    //                return column;
    //            }
    //        }
    //        return dbColumn;
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 是否没有主键
    //     *
    //     * @return 结果
    //     */
    //    public boolean hasPrimaryKey() {
    //        if (this.columns == null) {
    //            this.columns = new DBColumns<>(this.columns());
    //        }
    //        return !this.columns.primaryKeys().isEmpty();
    //    }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 新增表记录
//      *
//      * @param recordData 记录数据
//      * @return 受影响行数
//      */
//     public long insertRecord(DBRecordData recordData) {
//         return this.insertRecord(recordData, null);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 新增表记录
//      *
//      * @param recordData 记录数据
//      * @param primaryKey 主键
//      * @return 受影响行数
//      */
//     public long insertRecord(DBRecordData recordData, TdengineRecordPrimaryKey primaryKey) {
//         DBRecordInsertParam<TdengineRecordPrimaryKey> param = new DBRecordInsertParam<>(this.dbName(), null);
//         param.setRecord(recordData);
//         param.setDbName(this.dbName());
//         param.setPrimaryKey(primaryKey);
//         param.setTableName(this.tableName());
//         return this.client().insertRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 删除表记录
//      *
//      * @param recordData 记录数据
//      * @return 受影响行数
//      */
//     public long deleteRecord(DBRecordData recordData) {
//         DBRecordDeleteParam<TdengineRecordPrimaryKey> param = new DBRecordDeleteParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setTableName(this.tableName());
//         param.setRecord(recordData);
//         return this.client().deleteRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 删除表记录
//      *
//      * @param primaryKey 主键
//      * @return 受影响行数
//      */
//     public long deleteRecord(TdengineRecordPrimaryKey primaryKey) {
//         DBRecordDeleteParam<TdengineRecordPrimaryKey> param = new DBRecordDeleteParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setTableName(this.tableName());
//         param.setPrimaryKey(primaryKey);
//         return this.client().deleteRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 查询单条表记录
//      *
//      * @param primaryKey 主键
//      * @return 表记录
//      */
//     public TdengineRecord selectRecord(TdengineRecordPrimaryKey primaryKey) {
//         DBRecordSelectParam<TdengineColumn, TdengineRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setTableName(this.tableName());
//         param.setPrimaryKey(primaryKey);
//         return this.client().selectRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 更新表记录
//      *
//      * @param recordData 记录数据
//      * @param primaryKey 主键
//      * @return 受影响行数
//      */
//     public long updateRecord(DBRecordData recordData, TdengineRecordPrimaryKey primaryKey) {
//         DBRecordUpdateParam<TdengineRecordPrimaryKey> param = new DBRecordUpdateParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setTableName(this.tableName());
//         param.setPrimaryKey(primaryKey);
//         param.setUpdateRecord(recordData);
//         return this.client().updateRecord(param);
//     }

    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     /**
//      * 更新表记录
//      *
//      * @param recordData         记录数据
//      * @param originalRecordData 原始记录数据
//      * @return 受影响行数
//      */
//     public long updateRecord(DBRecordData recordData, DBRecordData originalRecordData) {
//         DBRecordUpdateParam<TdengineRecordPrimaryKey> param = new DBRecordUpdateParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setTableName(this.tableName());
//         param.setUpdateRecord(recordData);
//         param.setRecord(originalRecordData);
//         return this.client().updateRecord(param);
//     }
}
