package cn.oyzh.easyshell.trees.mariadb.table;

import cn.oyzh.fx.db.param.ShellRecordUpdateParam;
import cn.oyzh.fx.db.param.ShellRecordInsertParam;
import cn.oyzh.fx.db.param.ShellRecordDeleteParam;
import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.db.info.ShellInfoTable;
import cn.oyzh.easyshell.db.info.ShellInfoViewFactory;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.ShellColumnSelectParam;
import cn.oyzh.fx.db.param.ShellRecordSelectParam;
import cn.oyzh.fx.db.param.ShellTableSelectParam;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.mariadb.ShellMariadbEventUtil;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mariadb.check.MariadbCheck;
import cn.oyzh.easyshell.mariadb.column.MariadbColumn;
import cn.oyzh.easyshell.mariadb.foreignKey.MariadbForeignKey;
import cn.oyzh.easyshell.mariadb.index.MariadbIndex;
import cn.oyzh.easyshell.mariadb.record.MariadbRecord;
import cn.oyzh.easyshell.mariadb.record.MariadbRecordFilter;
import cn.oyzh.easyshell.mariadb.record.MariadbRecordPrimaryKey;
import cn.oyzh.easyshell.mariadb.table.MariadbTable;
import cn.oyzh.easyshell.mariadb.trigger.MariadbTrigger;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.mariadb.ShellMariadbViewFactory;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.gui.svg.glyph.database.TableSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;

import java.util.List;

/**
 * mariadb表节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMariadbTableTreeItem extends ShellDBTableTreeItem<ShellDBObjectTreeItemValue, MariadbTable, ShellMariadbClient, ShellMariadbTablesTreeItem> {

    /**
     * 表列信息缓存
     */
    private DBColumns<MariadbColumn> columns;

    /**
     * 构造表节点
     *
     * @param table    表对象
     * @param treeView 树视图
     */
    public ShellMariadbTableTreeItem(MariadbTable table, RichTreeView treeView) {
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
     * 获取所属数据库节点
     *
     * @return 数据库节点
     */
    public ShellMariadbDatabaseTreeItem dbItem() {
        return this.parent().parent();
    }

    /**
     * 获取mariadb信息
     *
     * @return mariadb信息
     */
    public ShellConnect info() {
        return this.parent().info();
    }

    @Override
    public void open() {
        ShellMariadbEventUtil.tableOpen(this, this.dbItem());
    }

    @Override
    public void design() {
        this.reloadChild();
        ShellMariadbEventUtil.designTable(this.value(), this.dbItem());
    }

    @Override
    public void clear() {
        try {
            if (MessageBox.confirm(ShellI18nHelper.confirmClearTable(this.tableName()), this.getWindow())) {
                this.dbItem().clearTable(this.tableName());
                ShellMariadbEventUtil.tableCleared(this, this.dbItem());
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
                ShellMariadbEventUtil.tableTruncated(this, this.dbItem());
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
        ShellMariadbEventUtil.tableDropped(this, this.dbItem());
    }

    @Override
    protected void renameObject(String oldName, String newName) {
        this.dbItem().renameTable(oldName, newName);
    }

    @Override
    protected void onRenamed(String oldName, String newName) {
        ShellMariadbEventUtil.tableRenamed(oldName, newName, this.dbItem());
    }

    @Override
    public void dump() {
        ShellMariadbViewFactory.dumpData(this.client(), this.dbName(), this.tableName(), 2);
    }

    @Override
    public void export() {
        ShellMariadbViewFactory.exportData(this.client(), this.dbName(), this.tableName());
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
            MariadbTable mariadbTable = this.dbItem().selectTable(cloneTable);
            this.dbItem().getTableTypeChild().addTable(mariadbTable);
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

    @Override
    public void loadChild() {
        try {
            ShellTableSelectParam param = new ShellTableSelectParam(this.dbName(), null);
            param.setFull(true);
            param.setDbName(this.dbName());
            param.setTableName(this.tableName());
            MariadbTable table = this.client().selectTable(param);
            if (table != null) {
                this.value().copy(table);
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 分页查询表记录
     *
     * @param pageNo  页码
     * @param limit   每页大小
     * @param filters 过滤条件
     * @param columns 列信息
     * @return 分页结果
     */
    public Paging<MariadbRecord> recordPage(long pageNo, long limit, List<MariadbRecordFilter> filters, List<MariadbColumn> columns) {
        ShellRecordSelectParam<MariadbColumn, MariadbRecordPrimaryKey> param = new ShellRecordSelectParam<>(this.dbName(), null);
        param.setLimit(limit);
        param.setFilters(filters);
        param.setColumns(columns);
        param.setDbName(this.dbName());
        param.setStart(pageNo * limit);
        param.setTableName(this.tableName());
        List<MariadbRecord> rows = this.client().selectRecords(param);
        long count = this.client().selectRecordCount(param);
        Paging<MariadbRecord> paging = new Paging<>(rows, limit, count);
        paging.currentPage(pageNo);
        return paging;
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
     * 获取表列列表
     *
     * @return 表列列表
     */
    public List<MariadbColumn> columns() {
        return this.client().selectColumns(new ShellColumnSelectParam(this.dbName(), this.dbName(), this.tableName()));
    }

    /**
     * 获取表索引列表
     *
     * @return 表索引列表
     */
    public List<MariadbIndex> indexes() {
        return this.client().selectIndexes(this.dbName(), null, this.tableName());
    }

    /**
     * 获取表检查约束列表
     *
     * @return 表检查约束列表
     */
    public List<MariadbCheck> checks() {
        return this.client().selectChecks(this.dbName(), null, this.tableName());
    }

    /**
     * 获取表外键列表
     *
     * @return 表外键列表
     */
    public List<MariadbForeignKey> foreignKeys() {
        return this.client().selectForeignKeys(this.dbName(), null, this.tableName());
    }

    /**
     * 获取表触发器列表
     *
     * @return 表触发器列表
     */
    public List<MariadbTrigger> triggers() {
        return this.client().selectTriggers(this.dbName(), null, this.tableName());
    }

    /**
     * 获取主键列，优先返回自动递增列
     *
     * @return 主键列
     */
    public MariadbColumn getPrimaryKey() {
        if (this.columns == null) {
            this.columns = new DBColumns<>(this.columns());
        }
        MariadbColumn dbColumn = null;
        for (MariadbColumn column : this.columns.primaryKeys()) {
            if (column.isAutoIncrement()) {
                dbColumn = column;
                break;
            }
        }
        if (dbColumn == null) {
            for (MariadbColumn column : this.columns.primaryKeys()) {
                return column;
            }
        }
        return dbColumn;
    }

    /**
     * 是否没有主键
     *
     * @return 结果
     */
    public boolean hasPrimaryKey() {
        if (this.columns == null) {
            this.columns = new DBColumns<>(this.columns());
        }
        return !this.columns.primaryKeys().isEmpty();
    }

    /**
     * 新增表记录
     *
     * @param recordData 记录数据
     * @return 受影响行数
     */
    public long insertRecord(DBRecordData recordData) {
        return this.insertRecord(recordData, null);
    }

    /**
     * 新增表记录
     *
     * @param recordData 记录数据
     * @param primaryKey 主键
     * @return 受影响行数
     */
    public long insertRecord(DBRecordData recordData, MariadbRecordPrimaryKey primaryKey) {
        ShellRecordInsertParam<MariadbRecordPrimaryKey> param = new ShellRecordInsertParam<>(this.dbName(), null);
        param.setRecord(recordData);
        param.setDbName(this.dbName());
        param.setPrimaryKey(primaryKey);
        param.setTableName(this.tableName());
        return this.client().insertRecord(param);
    }

    /**
     * 删除表记录
     *
     * @param recordData 记录数据
     * @return 受影响行数
     */
    public long deleteRecord(DBRecordData recordData) {
        ShellRecordDeleteParam<MariadbRecordPrimaryKey> param = new ShellRecordDeleteParam<>(this.dbName(), null);
        param.setDbName(this.dbName());
        param.setTableName(this.tableName());
        param.setRecord(recordData);
        return this.client().deleteRecord(param);
    }

    /**
     * 删除表记录
     *
     * @param primaryKey 主键
     * @return 受影响行数
     */
    public long deleteRecord(MariadbRecordPrimaryKey primaryKey) {
        ShellRecordDeleteParam<MariadbRecordPrimaryKey> param = new ShellRecordDeleteParam<>(this.dbName(), null);
        param.setDbName(this.dbName());
        param.setTableName(this.tableName());
        param.setPrimaryKey(primaryKey);
        return this.client().deleteRecord(param);
    }

    /**
     * 查询单条表记录
     *
     * @param primaryKey 主键
     * @return 表记录
     */
    public MariadbRecord selectRecord(MariadbRecordPrimaryKey primaryKey) {
        ShellRecordSelectParam<MariadbColumn, MariadbRecordPrimaryKey> param = new ShellRecordSelectParam<>(this.dbName(), null);
        param.setDbName(this.dbName());
        param.setTableName(this.tableName());
        param.setPrimaryKey(primaryKey);
        return this.client().selectRecord(param);
    }

    /**
     * 更新表记录
     *
     * @param recordData 记录数据
     * @param primaryKey 主键
     * @return 受影响行数
     */
    public long updateRecord(DBRecordData recordData, MariadbRecordPrimaryKey primaryKey) {
        ShellRecordUpdateParam<MariadbRecordPrimaryKey> param = new ShellRecordUpdateParam<>(this.dbName(), null);
        param.setDbName(this.dbName());
        param.setTableName(this.tableName());
        param.setPrimaryKey(primaryKey);
        param.setUpdateRecord(recordData);
        return this.client().updateRecord(param);
    }

    /**
     * 更新表记录
     *
     * @param recordData         记录数据
     * @param originalRecordData 原始记录数据
     * @return 受影响行数
     */
    public long updateRecord(DBRecordData recordData, DBRecordData originalRecordData) {
        ShellRecordUpdateParam<MariadbRecordPrimaryKey> param = new ShellRecordUpdateParam<>(this.dbName(), null);
        param.setDbName(this.dbName());
        param.setTableName(this.tableName());
        param.setUpdateRecord(recordData);
        param.setRecord(originalRecordData);
        return this.client().updateRecord(param);
    }
}
