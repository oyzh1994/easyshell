package cn.oyzh.easyshell.trees.sqlserver.table;

import cn.oyzh.fx.db.param.ShellRecordUpdateParam;
import cn.oyzh.fx.db.param.ShellRecordInsertParam;
import cn.oyzh.fx.db.param.ShellRecordDeleteParam;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.db.data.adapter.SqlServerDataAdapter;
import cn.oyzh.easyshell.db.info.ShellInfoTable;
import cn.oyzh.easyshell.db.info.ShellInfoViewFactory;
import cn.oyzh.fx.db.param.ShellColumnSelectParam;
import cn.oyzh.fx.db.param.ShellRecordSelectParam;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.sqlserver.ShellSqlServerEventUtil;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.sqlserver.check.SqlServerCheck;
import cn.oyzh.easyshell.sqlserver.column.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.foreignKey.SqlServerForeignKey;
import cn.oyzh.easyshell.sqlserver.index.SqlServerIndex;
import cn.oyzh.easyshell.sqlserver.record.SqlServerRecord;
import cn.oyzh.easyshell.sqlserver.record.SqlServerRecordFilter;
import cn.oyzh.easyshell.sqlserver.record.SqlServerRecordPrimaryKey;
import cn.oyzh.easyshell.sqlserver.table.SqlServerTable;
import cn.oyzh.easyshell.sqlserver.trigger.SqlServerTrigger;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerViewFactory;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.gui.svg.glyph.database.TableSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;

import java.util.List;

/**
 * SqlServer数据库树表节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellSqlServerTableTreeItem extends ShellDBTableTreeItem<ShellDBObjectTreeItemValue, SqlServerTable, ShellSqlServerClient, ShellSqlServerTablesTreeItem> {

    /**
     * 表列信息缓存
     */
    private DBColumns<SqlServerColumn> columns;

    /**
     * 构造SqlServer数据库树表节点
     *
     * @param table    表
     * @param treeView 树视图
     */
    public ShellSqlServerTableTreeItem(SqlServerTable table, RichTreeView treeView) {
        super(treeView, table);
        this.setValue(new ShellDBObjectTreeItemValue(this, this::tableName, TableSVGGlyph::new));
    }


    /**
     * 获取表名称
     *
     * @return 表名称
     */
    public String tableName() {
        return this.objectName();
    }

    /**
     * 获取模式名称
     *
     * @return 模式名称
     */
    public String schema() {
        return this.dbName();
    }

    /**
     * 获取所属数据库名称
     *
     * @return 数据库名称
     */
    public String databaseName() {
        ShellSqlServerSchemaTreeItem item = this.scopeItem();
        return item == null ? null : item.databaseName();
    }

    /**
     * 获取连接信息
     *
     * @return 连接信息
     */
    public ShellConnect info() {
        return this.parent().info();
    }

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    public String infoName() {
        return this.parent().infoName();
    }

    /**
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    public ShellSqlServerSchemaTreeItem dbItem() {
        return this.parent().parent();
    }

    @Override
    public void open() {
        ShellSqlServerEventUtil.tableOpen(this, this.dbItem());
    }

    @Override
    public void design() {
        this.reloadChild();
        ShellSqlServerEventUtil.designTable(this.value(), this.dbItem());
    }

    @Override
    public void clear() {
        try {
            if (MessageBox.confirm(ShellI18nHelper.confirmClearTableData(this.tableName()), this.getWindow())) {
                this.dbItem().clearTable(this.tableName());
                ShellSqlServerEventUtil.tableCleared(this, this.dbItem());
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public void truncate() {
        if (MessageBox.confirm(ShellI18nHelper.confirmTruncateTable(this.tableName()), this.getWindow())) {
            try {
                this.dbItem().truncateTable(this.tableName());
                ShellSqlServerEventUtil.tableTruncated(this, this.dbItem());
            } catch (Exception ex) {
                MessageBox.exception(ex, this.getWindow());
            }
        }
    }

    @Override
    protected String confirmDeleteMessage() {
        return ShellI18nHelper.confirmDeleteTable(this.tableName());
    }

    @Override
    protected void dropObject() {
        this.dbItem().dropTable(this.tableName());
    }

    @Override
    protected void onDropped() {
        ShellSqlServerEventUtil.tableDropped(this, this.dbItem());
    }

    @Override
    protected void renameObject(String oldName, String newName) {
        this.dbItem().renameTable(oldName, newName);
    }

    @Override
    protected void onRenamed(String oldName, String newName) {
        ShellSqlServerEventUtil.tableRenamed(oldName, newName, this.dbItem());
    }

    @Override
    public void dump() {
        ShellSqlServerViewFactory.dumpData(this.client(), SqlServerDataAdapter.scopeName(this.databaseName(), this.dbName()), this.tableName(), 2);
    }

    @Override
    public void export() {
        ShellSqlServerViewFactory.exportData(this.client(), SqlServerDataAdapter.scopeName(this.databaseName(), this.dbName()), this.tableName());
    }

    @Override
    public void cloneObject(boolean includeRecord) {
        StageManager.showMask(this.getWindow(), () -> this.doCloneTable(includeRecord));
    }

    /**
     * 执行克隆表
     *
     * @param includeRecord 是否包含记录
     */
    private void doCloneTable(boolean includeRecord) {
        try {
            String cloneTable = this.tableName() + DBUtil.genCloneName();
            this.dbItem().cloneTable(this.tableName(), cloneTable, includeRecord);
            SqlServerTable table = this.dbItem().selectTable(cloneTable);
            this.parent().addTable(table);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 查看表信息
     */
    @Override
    public void showInfo() {
        ShellInfoViewFactory.tableInfo(this::loadTableInfo);
    }

    /**
     * 加载表信息
     *
     * @return 表信息
     */
    private ShellInfoTable loadTableInfo() {
        SqlServerTable table = this.dbItem().selectTable(this.tableName());
        if (table == null) {
            return null;
        }
        return ShellInfoTable.of(DBDialect.SQLSERVER, table.getName())
                .comment(table.getComment())
                .tableSpace(table.getTableSpace())
                .createDefinition(table.getCreateDefinition());
    }

    @Override
    public void loadChild() {
        try {
            SqlServerTable table = this.client().selectTable(this.databaseName(), this.dbName(), this.tableName());
            if (table != null) {
                this.value().copy(table);
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 分页查询记录
     *
     * @param pageNo  页码
     * @param limit   每页数量
     * @param filters 过滤条件
     * @param columns 列
     * @return 分页数据
     */
    public Paging<SqlServerRecord> recordPage(long pageNo, long limit, List<SqlServerRecordFilter> filters, List<SqlServerColumn> columns) {
        ShellRecordSelectParam<SqlServerColumn, SqlServerRecordPrimaryKey> param = new ShellRecordSelectParam<>(this.databaseName(), this.dbName());
        param.setLimit(limit);
        param.setFilters(filters);
        param.setColumns(columns);
        param.setDbName(this.databaseName());
        param.setSchema(this.dbName());
        param.setStart(pageNo * limit);
        param.setTableName(this.tableName());
        List<SqlServerRecord> rows = this.client().selectRecords(param);
        long count = this.client().selectRecordCount(param);
        Paging<SqlServerRecord> paging = new Paging<>(rows, limit, count);
        paging.currentPage(pageNo);
        return paging;
    }

    /**
     * 查询列
     *
     * @return 列列表
     */
    public List<SqlServerColumn> columns() {
        return this.client().selectColumns(new ShellColumnSelectParam(this.databaseName(), this.dbName(), this.tableName()));
    }

    /**
     * 查询索引
     *
     * @return 索引列表
     */
    public List<SqlServerIndex> indexes() {
        return this.client().indexes(this.databaseName(), this.dbName(), this.tableName());
    }

    /**
     * 查询检查约束
     *
     * @return 检查约束列表
     */
    public List<SqlServerCheck> checks() {
        return this.client().selectChecks(this.databaseName(), this.dbName(), this.tableName());
    }

    /**
     * 查询外键
     *
     * @return 外键列表
     */
    public List<SqlServerForeignKey> foreignKeys() {
        return this.client().selectForeignKeys(this.databaseName(), this.dbName(), this.tableName());
    }

    /**
     * 查询触发器
     *
     * @return 触发器列表
     */
    public List<SqlServerTrigger> triggers() {
        return this.client().selectTriggers(this.databaseName(), this.dbName(), this.tableName());
    }

    /**
     * 获取主键列，优先返回自动递增列
     *
     * @return 主键列
     */
    public SqlServerColumn getPrimaryKey() {
        if (this.columns == null) {
            this.columns = new DBColumns<>(this.columns());
        }
        SqlServerColumn dbColumn = null;
        for (SqlServerColumn column : this.columns.primaryKeys()) {
            if (column.isAutoIncrement()) {
                dbColumn = column;
                break;
            }
        }
        if (dbColumn == null) {
            for (SqlServerColumn column : this.columns.primaryKeys()) {
                return column;
            }
        }
        return dbColumn;
    }

    /**
     * 判断是否存在主键
     *
     * @return 是否存在
     */
    public boolean hasPrimaryKey() {
        if (this.columns == null) {
            this.columns = new DBColumns<>(this.columns());
        }
        return !this.columns.primaryKeys().isEmpty();
    }

    /**
     * 新增记录
     *
     * @param recordData 记录数据
     * @return 影响行数
     */
    public long insertRecord(DBRecordData recordData) {
        return this.insertRecord(recordData, null);
    }

    /**
     * 新增记录
     *
     * @param recordData 记录数据
     * @param primaryKey 主键
     * @return 影响行数
     */
    public long insertRecord(DBRecordData recordData, SqlServerRecordPrimaryKey primaryKey) {
        ShellRecordInsertParam<SqlServerRecordPrimaryKey> param = new ShellRecordInsertParam<>(this.databaseName(), this.dbName());
        param.setRecord(recordData);
        param.setDbName(this.databaseName());
        param.setSchema(this.dbName());
        param.setPrimaryKey(primaryKey);
        param.setTableName(this.tableName());
        return this.client().insertRecord(param);
    }

    /**
     * 删除记录
     *
     * @param recordData 记录数据
     * @return 影响行数
     */
    public long deleteRecord(DBRecordData recordData) {
        ShellRecordDeleteParam<SqlServerRecordPrimaryKey> param = new ShellRecordDeleteParam<>(this.databaseName(), this.dbName());
        param.setDbName(this.databaseName());
        param.setSchema(this.dbName());
        param.setTableName(this.tableName());
        param.setRecord(recordData);
        return this.client().deleteRecord(param);
    }

    /**
     * 删除记录
     *
     * @param primaryKey 主键
     * @return 影响行数
     */
    public long deleteRecord(SqlServerRecordPrimaryKey primaryKey) {
        ShellRecordDeleteParam<SqlServerRecordPrimaryKey> param = new ShellRecordDeleteParam<>(this.databaseName(), this.dbName());
        param.setDbName(this.databaseName());
        param.setSchema(this.dbName());
        param.setTableName(this.tableName());
        param.setPrimaryKey(primaryKey);
        return this.client().deleteRecord(param);
    }

    /**
     * 查询记录
     *
     * @param primaryKey 主键
     * @return 记录
     */
    public SqlServerRecord selectRecord(SqlServerRecordPrimaryKey primaryKey) {
        ShellRecordSelectParam<SqlServerColumn, SqlServerRecordPrimaryKey> param = new ShellRecordSelectParam<>(this.databaseName(), this.dbName());
        param.setDbName(this.databaseName());
        param.setSchema(this.dbName());
        param.setTableName(this.tableName());
        param.setPrimaryKey(primaryKey);
        return this.client().selectRecord(param);
    }

    /**
     * 修改记录
     *
     * @param recordData 记录数据
     * @param primaryKey 主键
     * @return 影响行数
     */
    public long updateRecord(DBRecordData recordData, SqlServerRecordPrimaryKey primaryKey) {
        ShellRecordUpdateParam<SqlServerRecordPrimaryKey> param = new ShellRecordUpdateParam<>(this.databaseName(), this.dbName());
        param.setDbName(this.databaseName());
        param.setSchema(this.dbName());
        param.setTableName(this.tableName());
        param.setPrimaryKey(primaryKey);
        param.setUpdateRecord(recordData);
        return this.client().updateRecord(param);
    }

    /**
     * 修改记录
     *
     * @param recordData         记录数据
     * @param originalRecordData 原始记录数据
     * @return 影响行数
     */
    public long updateRecord(DBRecordData recordData, DBRecordData originalRecordData) {
        ShellRecordUpdateParam<SqlServerRecordPrimaryKey> param = new ShellRecordUpdateParam<>(this.databaseName(), this.dbName());
        param.setDbName(this.databaseName());
        param.setSchema(this.dbName());
        param.setTableName(this.tableName());
        param.setUpdateRecord(recordData);
        param.setRecord(originalRecordData);
        return this.client().updateRecord(param);
    }
}
