package cn.oyzh.easyshell.mariadb.record;


import cn.oyzh.fx.db.record.DBRecordData;

/**
 * MariaDB更新记录参数
 *
 * @author oyzh
 * @since 2026-10-09
 */
public class MariadbUpdateRecordParam {

    /**
     * 库名称
     */
    private String dbName;

    // private String schema;

    /**
     * 表名称
     */
    private String tableName;

    /**
     * 原始记录数据
     */
    private DBRecordData record;

    /**
     * 待更新记录数据
     */
    private DBRecordData updateRecord;

    /**
     * 主键
     */
    private MariadbRecordPrimaryKey primaryKey;

    /**
     * 获取库名称
     *
     * @return 库名称
     */
    public String getDbName() {
        return dbName;
    }

    /**
     * 设置库名称
     *
     * @param dbName 库名称
     */
    public void setDbName(String dbName) {
        this.dbName = dbName;
    }

    // public String getSchema() {
    //     return schema;
    // }
    //
    // public void setSchema(String schema) {
    //     this.schema = schema;
    // }

    /**
     * 获取表名称
     *
     * @return 表名称
     */
    public String getTableName() {
        return tableName;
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
     * 获取原始记录数据
     *
     * @return 原始记录数据
     */
    public DBRecordData getRecord() {
        return record;
    }

    /**
     * 设置原始记录数据
     *
     * @param record 原始记录数据
     */
    public void setRecord(DBRecordData record) {
        this.record = record;
    }

    /**
     * 获取待更新记录数据
     *
     * @return 待更新记录数据
     */
    public DBRecordData getUpdateRecord() {
        return updateRecord;
    }

    /**
     * 设置待更新记录数据
     *
     * @param updateRecord 待更新记录数据
     */
    public void setUpdateRecord(DBRecordData updateRecord) {
        this.updateRecord = updateRecord;
    }

    /**
     * 获取主键
     *
     * @return 主键
     */
    public MariadbRecordPrimaryKey getPrimaryKey() {
        return primaryKey;
    }

    /**
     * 设置主键
     *
     * @param primaryKey 主键
     */
    public void setPrimaryKey(MariadbRecordPrimaryKey primaryKey) {
        this.primaryKey = primaryKey;
    }
}
