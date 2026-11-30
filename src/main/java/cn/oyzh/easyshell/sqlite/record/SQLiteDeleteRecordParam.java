package cn.oyzh.easyshell.sqlite.record;

import cn.oyzh.fx.db.record.DBRecordData;

/**
 * SQLite删除记录参数
 *
 * @author oyzh
 * @since 2026-11-02
 */
public class SQLiteDeleteRecordParam {

    /**
     * 库名称
     */
    private String dbName = "main";

    /**
     * 表名称
     */
    private String tableName;

    /**
     * 记录数据
     */
    private DBRecordData record;

    /**
     * 主键
     */
    private SQLiteRecordPrimaryKey primaryKey;

    public String getDbName() {
        return dbName;
    }

    public void setDbName(String dbName) {
        this.dbName = dbName;
    }

    public String getTableName() {
        return tableName;
    }

    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    public DBRecordData getRecord() {
        return record;
    }

    public void setRecord(DBRecordData record) {
        this.record = record;
    }

    public SQLiteRecordPrimaryKey getPrimaryKey() {
        return primaryKey;
    }

    public void setPrimaryKey(SQLiteRecordPrimaryKey primaryKey) {
        this.primaryKey = primaryKey;
    }
}
