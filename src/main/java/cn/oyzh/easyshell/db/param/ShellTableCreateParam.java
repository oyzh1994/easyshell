package cn.oyzh.easyshell.db.param;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.fx.db.DBCheck;
import cn.oyzh.fx.db.DBForeignKey;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.DBTable;
import cn.oyzh.fx.db.DBTrigger;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.object.DBObjectList;

import java.util.List;

/**
 * 表创建参数
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellTableCreateParam<
        T extends DBTable,
        C extends DBColumn, CS extends DBColumns<C>,
        K extends   DBCheck, KS extends DBObjectList<K>,
        I extends   DBIndex, IS extends DBObjectList<I>,
        G extends   DBTrigger, GS extends DBObjectList<G>,
        F extends   DBForeignKey, FS extends DBObjectList<F>> {

    /**
     * 表
     */
    private T table;

    /**
     * 检查约束集合
     */
    private KS checks;

    /**
     * 字段集合
     */
    private CS columns;

    /**
     * 索引集合
     */
    private IS indexes;

    /**
     * 触发器集合
     */
    private GS triggers;

    /**
     * 外键集合
     */
    private FS foreignKeys;

    /**
     * 获取库名称
     *
     * @return 库名称
     */
    public String dbName() {
        return this.table.getDbName();
    }

    /**
     * 获取模式名称
     *
     * @return 模式名称
     */
    public String getSchema() {
        return this.table.getSchema();
    }

    /**
     * 获取模式名称
     *
     * @return 模式名称
     */
    public String schema() {
        return this.table.getSchema();
    }

    /**
     * 获取表名称
     *
     * @return 表名称
     */
    public String tableName() {
        return this.table.getName();
    }

    /**
     * 设置表名称
     *
     * @param tableName 表名称
     */
    public void setTableName(String tableName) {
        this.table.setName(tableName);
    }

    /**
     * 是否包含字段
     *
     * @return 结果
     */
    public boolean hasColumns() {
        return CollectionUtil.isNotEmpty(this.columns);
    }

    /**
     * 获取主键字段列表
     *
     * @return 主键字段列表
     */
    public List<C> primaryKeys() {
        return this.columns.primaryKeys();
    }

    /**
     * 是否包含索引
     *
     * @return 结果
     */
    public boolean hasIndex() {
        return CollectionUtil.isNotEmpty(this.indexes);
    }

    /**
     * 是否包含外键
     *
     * @return 结果
     */
    public boolean hasForeignKey() {
        return CollectionUtil.isNotEmpty(this.foreignKeys);
    }

    /**
     * 是否包含检查约束
     *
     * @return 结果
     */
    public boolean hasCheck() {
        return CollectionUtil.isNotEmpty(this.checks);
    }

    /**
     * 是否包含触发器
     *
     * @return 结果
     */
    public boolean hasTrigger() {
        return CollectionUtil.isNotEmpty(this.triggers);
    }

    /**
     * 获取表
     *
     * @return 表
     */
    public T getTable() {
        return this.table;
    }

    /**
     * 设置表
     *
     * @param table 表
     */
    public void setTable(T table) {
        this.table = table;
    }

    /**
     * 获取检查约束集合
     *
     * @return 检查约束集合
     */
    public KS getChecks() {
        return this.checks;
    }

    /**
     * 设置检查约束集合
     *
     * @param checks 检查约束集合
     */
    public void setChecks(KS checks) {
        this.checks = checks;
    }

    /**
     * 获取字段集合
     *
     * @return 字段集合
     */
    public CS getColumns() {
        return this.columns;
    }

    /**
     * 设置字段集合
     *
     * @param columns 字段集合
     */
    public void setColumns(CS columns) {
        this.columns = columns;
    }

    /**
     * 获取索引集合
     *
     * @return 索引集合
     */
    public IS getIndexes() {
        return this.indexes;
    }

    /**
     * 设置索引集合
     *
     * @param indexes 索引集合
     */
    public void setIndexes(IS indexes) {
        this.indexes = indexes;
    }

    /**
     * 获取触发器集合
     *
     * @return 触发器集合
     */
    public GS getTriggers() {
        return this.triggers;
    }

    /**
     * 设置触发器集合
     *
     * @param triggers 触发器集合
     */
    public void setTriggers(GS triggers) {
        this.triggers = triggers;
    }

    /**
     * 获取外键集合
     *
     * @return 外键集合
     */
    public FS getForeignKeys() {
        return this.foreignKeys;
    }

    /**
     * 设置外键集合
     *
     * @param foreignKeys 外键集合
     */
    public void setForeignKeys(FS foreignKeys) {
        this.foreignKeys = foreignKeys;
    }
}
