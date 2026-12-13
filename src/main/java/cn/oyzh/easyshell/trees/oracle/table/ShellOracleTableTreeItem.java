package cn.oyzh.easyshell.trees.oracle.table;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.db.info.ShellInfoTable;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.easyshell.oracle.object.OracleRecord;
import cn.oyzh.easyshell.oracle.object.OracleRecordFilter;
import cn.oyzh.easyshell.oracle.object.OracleRecordPrimaryKey;
import cn.oyzh.easyshell.oracle.object.OracleTable;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBTableTreeItemValue;
import cn.oyzh.easyshell.trees.oracle.schema.ShellOracleSchemaTreeItem;
import cn.oyzh.easyshell.util.oracle.ShellOracleViewFactory;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBRecordInsertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBRecordUpdateParam;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.gui.svg.glyph.database.TableSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;

import java.util.List;
import cn.oyzh.fx.db.param.DBColumnSelectParam;

/**
 * Oracle数据库树表节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellOracleTableTreeItem extends ShellDBTableTreeItem<ShellDBTableTreeItemValue, OracleTable, ShellOracleClient, ShellDBTablesTreeItem<ShellOracleClient>> {

    // 旧实现：字段缓存与清空入口已由父类 ShellDBTableTreeItem 统一提供，原文注释保留待清理。
    //    /**
    //     * 表列信息缓存
    //     */
    //    private DBColumns<OracleColumn> columns;

    /**
     * 构造Oracle数据库树表节点
     *
     * @param table    表
     * @param treeView 树视图
     */
    public ShellOracleTableTreeItem(OracleTable table, RichTreeView treeView) {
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

    /**
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    @Override
    public ShellOracleSchemaTreeItem dbItem() {
        return (ShellOracleSchemaTreeItem) this.parent().parent();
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
    //        ShellOracleEventUtil.tableDropped(this, this.dbItem());
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem#renameObject 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected void renameObject(String oldName, String newName) {
    //        this.dbItem().renameTable(oldName, newName);
    //    }

    // 已由父类 ShellDBTableTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
    //    protected void onRenamed(String oldName, String newName) {
    //        ShellOracleEventUtil.tableRenamed(oldName, newName, this.dbItem());
    //    }

    @Override
    public void dump() {
        // 旧实现：ShellOracleViewFactory.dumpData(this.client(), this.dbName(), this.tableName(), 2);
        // Oracle 数据工作流按模式名定位对象，库名对数据页面无效，统一改由 dataScope() 解析
        ShellOracleViewFactory.dumpData(this.client(), this.dataScope(), this.tableName(), 2);
    }

    @Override
    public void export() {
        // 旧实现：ShellOracleViewFactory.exportData(this.client(), this.dbName(), this.tableName());
        // 旧实现传空 scope 导致导出向导要求重新选择数据库，改用 dataScope() 预选所属模式
        ShellOracleViewFactory.exportData(this.client(), this.dataScope(), this.tableName());
    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    @Override
    //    public void cloneObject(boolean includeRecord) {
    //        StageManager.showMask(this.getWindow(), () -> this.doCloneTable(includeRecord));
    //    }

    /**
     * 执行克隆表
     *
     * @param includeRecord 是否包含记录
     */
    /**
     * 生成克隆表名称
     * <p>
     * Oracle 表名有长度限制，沿用客户端提供的命名规则。
     *
     * @return 克隆表名称
     */
    @Override
    protected String cloneName() {
        return this.client().cloneTableName(this.tableName());
    }

    // 已上移到基类：克隆流程（复制 → 重新查询 → 挂载到分组）由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     @Override
//     protected void doCloneTable(boolean includeRecord) {
//         try {
//             String cloneTable = this.cloneName();
//             this.dbItem().cloneTable(this.tableName(), cloneTable, includeRecord);
//             OracleTable table = this.dbItem().selectTable(cloneTable);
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
//         OracleTable table = this.dbItem().selectTable(this.tableName());
//         if (table == null) {
//             return null;
//         }
//         return ShellInfoTable.of(DBDialect.ORACLE, table.getName())
//                 .comment(table.getComment())
//                 .tableSpace(table.getTableSpace())
//                 .createDefinition(table.getCreateDefinition());
//     }

// @Override
    // 已上移到基类：记录操作（分页/增删改查）与完整信息加载由 ShellDBTableTreeItem / ShellDBViewTreeItem 统一实现，原文注释保留待清理。
//     public void loadChild() {
//         try {
//             OracleTable table = this.client().selectTable(null, this.dbName(), this.tableName());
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
//     public Paging<OracleRecord> recordPage(long pageNo, long limit, List<OracleRecordFilter> filters, List<OracleColumn> columns) {
//         DBRecordSelectParam<OracleColumn, OracleRecordPrimaryKey> param = new DBRecordSelectParam<>(null, this.dbName());
//         param.setLimit(limit);
//         param.setFilters(filters);
//         param.setColumns(columns);
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setStart(pageNo * limit);
//         param.setTableName(this.tableName());
//         List<OracleRecord> rows = this.client().selectRecords(param);
//         long count = this.client().selectRecordCount(param);
//         Paging<OracleRecord> paging = new Paging<>(rows, limit, count);
//         paging.currentPage(pageNo);
//         return paging;
//     }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 查询列
    //     *
    //     * @return 列列表
    //     */
    //    public List<OracleColumn> columns() {
    //        return this.client().selectColumns(new DBColumnSelectParam(this.dbName(), this.schema(), this.tableName()));
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 查询索引
    //     *
    //     * @return 索引列表
    //     */
    //    public List<OracleIndex> indexes() {
    //        return this.client().indexes(null, this.dbName(), this.tableName());
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 查询检查约束
    //     *
    //     * @return 检查约束列表
    //     */
    //    public List<OracleCheck> checks() {
    //        return this.client().selectChecks(null, this.dbName(), this.tableName());
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 查询外键
    //     *
    //     * @return 外键列表
    //     */
    //    public List<OracleForeignKey> foreignKeys() {
    //        return this.client().selectForeignKeys(null, this.dbName(), this.tableName());
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 查询触发器
    //     *
    //     * @return 触发器列表
    //     */
    //    public List<OracleTrigger> triggers() {
    //        return this.client().selectTriggers(DBTriggerSelectParam.of(null, this.dbName(), this.tableName()));
    //    }

    // 旧实现：已由父类 ShellDBTableTreeItem 统一实现（作用域由 DBClient#applyScope 折算），原文注释保留待清理。
    //    /**
    //     * 获取主键列，优先返回自动递增列
    //     *
    //     * @return 主键列
    //     */
    //    public OracleColumn getPrimaryKey() {
    //        if (this.columns == null) {
    //            this.columns = new DBColumns<>(this.columns());
    //        }
    //        OracleColumn dbColumn = null;
    //        for (OracleColumn column : this.columns.primaryKeys()) {
    //            if (column.isAutoIncrement()) {
    //                dbColumn = column;
    //                break;
    //            }
    //        }
    //        if (dbColumn == null) {
    //            for (OracleColumn column : this.columns.primaryKeys()) {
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
//     public long insertRecord(DBRecordData recordData, OracleRecordPrimaryKey primaryKey) {
//         DBRecordInsertParam<OracleRecordPrimaryKey> param = new DBRecordInsertParam<>(null, this.dbName());
//         param.setRecord(recordData);
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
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
//         DBRecordDeleteParam<OracleRecordPrimaryKey> param = new DBRecordDeleteParam<>(null, this.dbName());
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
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
//     public long deleteRecord(OracleRecordPrimaryKey primaryKey) {
//         DBRecordDeleteParam<OracleRecordPrimaryKey> param = new DBRecordDeleteParam<>(null, this.dbName());
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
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
//     public OracleRecord selectRecord(OracleRecordPrimaryKey primaryKey) {
//         DBRecordSelectParam<OracleColumn, OracleRecordPrimaryKey> param = new DBRecordSelectParam<>(null, this.dbName());
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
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
//     public long updateRecord(DBRecordData recordData, OracleRecordPrimaryKey primaryKey) {
//         DBRecordUpdateParam<OracleRecordPrimaryKey> param = new DBRecordUpdateParam<>(null, this.dbName());
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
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
//         DBRecordUpdateParam<OracleRecordPrimaryKey> param = new DBRecordUpdateParam<>(null, this.dbName());
//         param.setDbName(this.dbName());
//         param.setSchema(this.schema());
//         param.setTableName(this.tableName());
//         param.setUpdateRecord(recordData);
//         param.setRecord(originalRecordData);
//         return this.client().updateRecord(param);
//     }
}
