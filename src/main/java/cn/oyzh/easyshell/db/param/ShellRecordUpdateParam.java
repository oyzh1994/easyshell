package cn.oyzh.easyshell.db.param;

import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;

/**
 * 记录更新参数
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellRecordUpdateParam<K extends DBRecordPrimaryKey<?>> {

    /**
     * 库名称
     */
    private String dbName;

    /**
     * 模式名称
     */
    private String schema;

    /**
     * 表名称
     */
    private String tableName;

    /**
     * 记录数据
     */
    private DBRecordData record;

    /**
     * 更新的记录数据
     */
    private DBRecordData updateRecord;

    /**
     * 记录主键
     */
    private K primaryKey;

    /**
     * 获取库名称
     *
     * @return 库名称
     */
    public String getDbName() {
        return this.dbName;
    }

    /**
     * 设置库名称
     *
     * @param dbName 库名称
     */
    public void setDbName(String dbName) {
        this.dbName = dbName;
    }

    /**
     * 获取模式名称
     *
     * @return 模式名称
     */
    public String getSchema() {
        return this.schema;
    }

    /**
     * 设置模式名称
     *
     * @param schema 模式名称
     */
    public void setSchema(String schema) {
        this.schema = schema;
    }

    /**
     * 获取表名称
     *
     * @return 表名称
     */
    public String getTableName() {
        return this.tableName;
    }

    /**
     * 设置表名称
     *
     * @param tableName 表名称
     */
    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    /**
     * 获取记录数据
     *
     * @return 记录数据
     */
    public DBRecordData getRecord() {
        return this.record;
    }

    /**
     * 设置记录数据
     *
     * @param record 记录数据
     */
    public void setRecord(DBRecordData record) {
        this.record = record;
    }

    /**
     * 获取更新的记录数据
     *
     * @return 更新的记录数据
     */
    public DBRecordData getUpdateRecord() {
        return this.updateRecord;
    }

    /**
     * 设置更新的记录数据
     *
     * @param updateRecord 更新的记录数据
     */
    public void setUpdateRecord(DBRecordData updateRecord) {
        this.updateRecord = updateRecord;
    }

    /**
     * 获取记录主键
     *
     * @return 记录主键
     */
    public K getPrimaryKey() {
        return this.primaryKey;
    }

    /**
     * 设置记录主键
     *
     * @param primaryKey 记录主键
     */
    public void setPrimaryKey(K primaryKey) {
        this.primaryKey = primaryKey;
    }
}
