package cn.oyzh.easyshell.trees.mariadb.table;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.db.info.ShellInfoTable;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mariadb.object.MariadbColumn;
import cn.oyzh.easyshell.mariadb.object.MariadbRecord;
import cn.oyzh.easyshell.mariadb.object.MariadbRecordFilter;
import cn.oyzh.easyshell.mariadb.object.MariadbRecordPrimaryKey;
import cn.oyzh.easyshell.mariadb.object.MariadbTable;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTableTreeItemValue;
import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
import cn.oyzh.easyshell.util.mariadb.ShellMariadbViewFactory;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.gui.svg.glyph.database.TableSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;

import java.util.List;
import cn.oyzh.fx.db.param.DBColumnSelectParam;

/**
 * mariadb表节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMariadbTableTreeItem extends ShellDBTableTreeItem<ShellDBTableTreeItemValue, MariadbTable, ShellMariadbClient, ShellDBTablesTreeItem<ShellMariadbClient>> {

    // 旧实现：字段缓存与清空入口已由父类 ShellDBTableTreeItem 统一提供，原文注释保留待清理。
    //    /**
    //     * 表列信息缓存
    //     */
    //    private DBColumns<MariadbColumn> columns;

    /**
     * 构造表节点
     *
     * @param table    表对象
     * @param treeView 树视图
     */
    public ShellMariadbTableTreeItem(MariadbTable table, RichTreeView treeView) {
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

    /**
     * 获取所属数据库节点
     *
     * @return 数据库节点
     */
    @Override
    public ShellMariadbDatabaseTreeItem dbItem() {
        return (ShellMariadbDatabaseTreeItem) this.parent().parent();
    }

    // 旧实现：与 connect() 完全等价（仅别名），已统一为基类 connect()，原文注释保留待清理
    //    /**
    //     * 获取mariadb信息
    //     *
    //     * @return mariadb信息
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
        this.dbItem().dropTable(this.tableName());
    }

    // 已由父类 ShellDBTableTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
    //    protected void onDropped() {
    //        ShellMariadbEventUtil.tableDropped(this, this.dbItem());
    //    }

    @Override
    protected void renameObject(String oldName, String newName) {
        this.dbItem().renameTable(oldName, newName);
    }

    // 已由父类 ShellDBTableTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
    //    protected void onRenamed(String oldName, String newName) {
    //        ShellMariadbEventUtil.tableRenamed(oldName, newName, this.dbItem());
    //    }

    @Override
    public void dump() {
        ShellMariadbViewFactory.dumpData(this.client(), this.dataScope(), this.tableName(), 2);
    }

    @Override
    public void export() {
        ShellMariadbViewFactory.exportData(this.client(), this.dataScope(), this.tableName());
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
//             MariadbTable mariadbTable = this.dbItem().selectTable(cloneTable);
//             this.dbItem().getTableTypeChild().addTable(mariadbTable);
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
        MariadbTable table = this.dbItem().selectTable(this.tableName());
        if (table == null) {
            return null;
        }
        ShellInfoTable data = ShellInfoTable.of(DBDialect.MARIADB, table.getName())
                .comment(table.getComment())
                .engine(table.getEngine())
                .charset(table.getCharset())
                .collation(table.getCollation())
                .createDefinition(table.getCreateDefinition());
        if (table.isInnoDB()) {
            data.rowFormat(table.getRowFormat());
        }
        if (table.hasAutoIncrement()) {
            data.autoIncrement(String.valueOf(table.getAutoIncrement()));
        }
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
//             MariadbTable table = this.client().selectTable(param);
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
//     public Paging<MariadbRecord> recordPage(long pageNo, long limit, List<MariadbRecordFilter> filters, List<MariadbColumn> columns) {
//         DBRecordSelectParam<MariadbColumn, MariadbRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName(), null);
//         param.setLimit(limit);
//         param.setFilters(filters);
//         param.setColumns(columns);
//         param.setDbName(this.dbName());
//         param.setStart(pageNo * limit);
//         param.setTableName(this.tableName());
//         List<MariadbRecord> rows = this.client().selectRecords(param);
//         long count = this.client().selectRecordCount(param);
//         Paging<MariadbRecord> paging = new Paging<>(rows, limit, count);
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
    //    public List<MariadbColumn> columns() {
    //        return this.client().selectColumns(new DBColumnSelectParam(this.dbName(), this.schema(), this.tableName()));
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取表索引列表
    //     *
    //     * @return 表索引列表
    //     */
    //    public List<MariadbIndex> indexes() {
    //        return this.client().selectIndexes(this.dbName(), null, this.tableName());
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取表检查约束列表
    //     *
    //     * @return 表检查约束列表
    //     */
    //    public List<MariadbCheck> checks() {
    //        return this.client().selectChecks(this.dbName(), null, this.tableName());
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取表外键列表
    //     *
    //     * @return 表外键列表
    //     */
    //    public List<MariadbForeignKey> foreignKeys() {
    //        return this.client().selectForeignKeys(this.dbName(), null, this.tableName());
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取表触发器列表
    //     *
    //     * @return 表触发器列表
    //     */
    //    public List<MariadbTrigger> triggers() {
    //        return this.client().selectTriggers(DBTriggerSelectParam.of(this.dbName(), null, this.tableName()));
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取主键列，优先返回自动递增列
    //     *
    //     * @return 主键列
    //     */
    //    public MariadbColumn getPrimaryKey() {
    //        if (this.columns == null) {
    //            this.columns = new DBColumns<>(this.columns());
    //        }
    //        MariadbColumn dbColumn = null;
    //        for (MariadbColumn column : this.columns.primaryKeys()) {
    //            if (column.isAutoIncrement()) {
    //                dbColumn = column;
    //                break;
    //            }
    //        }
    //        if (dbColumn == null) {
    //            for (MariadbColumn column : this.columns.primaryKeys()) {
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
//     public long insertRecord(DBRecordData recordData, MariadbRecordPrimaryKey primaryKey) {
//         DBRecordInsertParam<MariadbRecordPrimaryKey> param = new DBRecordInsertParam<>(this.dbName(), null);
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
//         DBRecordDeleteParam<MariadbRecordPrimaryKey> param = new DBRecordDeleteParam<>(this.dbName(), null);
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
//     public long deleteRecord(MariadbRecordPrimaryKey primaryKey) {
//         DBRecordDeleteParam<MariadbRecordPrimaryKey> param = new DBRecordDeleteParam<>(this.dbName(), null);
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
//     public MariadbRecord selectRecord(MariadbRecordPrimaryKey primaryKey) {
//         DBRecordSelectParam<MariadbColumn, MariadbRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName(), null);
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
//     public long updateRecord(DBRecordData recordData, MariadbRecordPrimaryKey primaryKey) {
//         DBRecordUpdateParam<MariadbRecordPrimaryKey> param = new DBRecordUpdateParam<>(this.dbName(), null);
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
//         DBRecordUpdateParam<MariadbRecordPrimaryKey> param = new DBRecordUpdateParam<>(this.dbName(), null);
//         param.setDbName(this.dbName());
//         param.setTableName(this.tableName());
//         param.setUpdateRecord(recordData);
//         param.setRecord(originalRecordData);
//         return this.client().updateRecord(param);
//     }
}
