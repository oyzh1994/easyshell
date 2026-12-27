package cn.oyzh.easyshell.record;

import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.easyshell.dameng.object.DamengRecord;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.h2.object.H2Record;
import cn.oyzh.easyshell.mariadb.object.MariadbColumn;
import cn.oyzh.easyshell.mariadb.object.MariadbRecord;
import cn.oyzh.easyshell.mysql.object.MysqlColumn;
import cn.oyzh.easyshell.mysql.object.MysqlRecord;
import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.easyshell.oracle.object.OracleRecord;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecord;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.object.SQLiteRecord;
import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRecord;
import cn.oyzh.fx.db.record.DBRecordData;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * 手工主键记录数据测试。
 *
 * @author oyzh
 * @since 2026-11-30
 */
public class ManualPrimaryKeyRecordDataTest {

    /**
     * 执行includesManualPrimary键ForEverySQL记录模型处理
     */
    @Test
    public void includesManualPrimaryKeyForEverySqlRecordModel() {
        DamengColumn damengCode = column(new DamengColumn("CODE"));
        DamengRecord dameng = new DamengRecord(List.of(damengCode, column(new DamengColumn("LABEL"))));
        dameng.putValue("CODE", "C");
        dameng.putValue("LABEL", "aa");
        assertManualKey(dameng.getRecordData());

        MysqlColumn mysqlCode = column(new MysqlColumn("CODE"));
        MysqlRecord mysql = new MysqlRecord(List.of(mysqlCode, column(new MysqlColumn("LABEL"))));
        mysql.putValue("CODE", "C");
        mysql.putValue("LABEL", "aa");
        assertManualKey(mysql.getRecordData());

        MariadbColumn mariadbCode = column(new MariadbColumn("CODE"));
        MariadbRecord mariadb = new MariadbRecord(List.of(
                mariadbCode, column(new MariadbColumn("LABEL"))));
        mariadb.putValue("CODE", "C");
        mariadb.putValue("LABEL", "aa");
        assertManualKey(mariadb.getRecordData());

        OracleColumn oracleCode = column(new OracleColumn("CODE"));
        OracleRecord oracle = new OracleRecord(List.of(
                oracleCode, column(new OracleColumn("LABEL"))));
        oracle.putValue("CODE", "C");
        oracle.putValue("LABEL", "aa");
        assertManualKey(oracle.getRecordData());

        PostgresqlColumn postgresqlCode = column(new PostgresqlColumn("CODE"));
        PostgresqlRecord postgresql = new PostgresqlRecord(List.of(
                postgresqlCode, column(new PostgresqlColumn("LABEL"))));
        postgresql.putValue("CODE", "C");
        postgresql.putValue("LABEL", "aa");
        assertManualKey(postgresql.getRecordData());

        SqlServerColumn sqlServerCode = column(new SqlServerColumn("CODE"));
        SqlServerRecord sqlServer = new SqlServerRecord(DBColumns.of(List.of(
                sqlServerCode, column(new SqlServerColumn("LABEL")))));
        sqlServer.putValue("CODE", "C");
        sqlServer.putValue("LABEL", "aa");
        assertManualKey(sqlServer.getRecordData());

        H2Column h2Code = column(new H2Column("CODE"));
        H2Record h2 = new H2Record(List.of(h2Code, column(new H2Column("LABEL"))));
        h2.putValue("CODE", "C");
        h2.putValue("LABEL", "aa");
        assertManualKey(h2.getRecordData());

        SQLiteColumn sqliteCode = column(new SQLiteColumn("CODE"));
        SQLiteRecord sqlite = new SQLiteRecord(List.of(
                sqliteCode, column(new SQLiteColumn("LABEL"))));
        sqlite.putValue("CODE", "C");
        sqlite.putValue("LABEL", "aa");
        assertManualKey(sqlite.getRecordData());
    }

    /**
     * 断言Manual键
     *
     * @param data 数据
     */
    private static void assertManualKey(DBRecordData data) {
        assertEquals("C", data.value("CODE"));
        assertEquals("aa", data.value("LABEL"));
    }

    /**
     * 获取列
     *
     * @param column 列
     * @return 处理结果
     */
    private static DamengColumn column(DamengColumn column) {
        return column(column, "VARCHAR", 1);
    }

    /**
     * 获取列
     *
     * @param column 列
     * @return 处理结果
     */
    private static MysqlColumn column(MysqlColumn column) {
        return column(column, "VARCHAR", 1);
    }

    /**
     * 获取列
     *
     * @param column 列
     * @return 处理结果
     */
    private static MariadbColumn column(MariadbColumn column) {
        return column(column, "VARCHAR", 1);
    }

    /**
     * 获取列
     *
     * @param column 列
     * @return 处理结果
     */
    private static OracleColumn column(OracleColumn column) {
        return column(column, "VARCHAR2", 1);
    }

    /**
     * 获取列
     *
     * @param column 列
     * @return 处理结果
     */
    private static PostgresqlColumn column(PostgresqlColumn column) {
        return column(column, "VARCHAR", 1);
    }

    /**
     * 获取列
     *
     * @param column 列
     * @return 处理结果
     */
    private static SqlServerColumn column(SqlServerColumn column) {
        return column(column, "VARCHAR", 1);
    }

    /**
     * 获取列
     *
     * @param column 列
     * @return 处理结果
     */
    private static H2Column column(H2Column column) {
        return column(column, "VARCHAR", 1);
    }

    /**
     * 获取列
     *
     * @param column 列
     * @return 处理结果
     */
    private static SQLiteColumn column(SQLiteColumn column) {
        return column(column, "TEXT", 1);
    }

    /**
     * 获取列
     *
     * @param column 列
     * @param type 类型
     * @param size 大小
     * @return 处理结果
     */
    private static DamengColumn column(DamengColumn column, String type, int size) {
        column.setType(type);
        column.setSize(size);
        column.setPrimaryKey(column.getName().equals("CODE"));
        return column;
    }

    /**
     * 获取列
     *
     * @param column 列
     * @param type 类型
     * @param size 大小
     * @return 处理结果
     */
    private static MysqlColumn column(MysqlColumn column, String type, int size) {
        column.setType(type);
        column.setSize(size);
        column.setPrimaryKey(column.getName().equals("CODE"));
        return column;
    }

    /**
     * 获取列
     *
     * @param column 列
     * @param type 类型
     * @param size 大小
     * @return 处理结果
     */
    private static MariadbColumn column(MariadbColumn column, String type, int size) {
        column.setType(type);
        column.setSize(size);
        column.setPrimaryKey(column.getName().equals("CODE"));
        return column;
    }

    /**
     * 获取列
     *
     * @param column 列
     * @param type 类型
     * @param size 大小
     * @return 处理结果
     */
    private static OracleColumn column(OracleColumn column, String type, int size) {
        column.setType(type);
        column.setSize(size);
        column.setPrimaryKey(column.getName().equals("CODE"));
        return column;
    }

    /**
     * 获取列
     *
     * @param column 列
     * @param type 类型
     * @param size 大小
     * @return 处理结果
     */
    private static PostgresqlColumn column(PostgresqlColumn column, String type, int size) {
        column.setType(type);
        column.setSize(size);
        column.setPrimaryKey(column.getName().equals("CODE"));
        return column;
    }

    /**
     * 获取列
     *
     * @param column 列
     * @param type 类型
     * @param size 大小
     * @return 处理结果
     */
    private static SqlServerColumn column(SqlServerColumn column, String type, int size) {
        column.setType(type);
        column.setSize(size);
        column.setPrimaryKey(column.getName().equals("CODE"));
        return column;
    }

    /**
     * 获取列
     *
     * @param column 列
     * @param type 类型
     * @param size 大小
     * @return 处理结果
     */
    private static H2Column column(H2Column column, String type, int size) {
        column.setType(type);
        column.setSize(size);
        column.setPrimaryKey(column.getName().equals("CODE"));
        return column;
    }

    /**
     * 获取列
     *
     * @param column 列
     * @param type 类型
     * @param size 大小
     * @return 处理结果
     */
    private static SQLiteColumn column(SQLiteColumn column, String type, int size) {
        column.setType(type);
        column.setSize(size);
        column.setPrimaryKey(column.getName().equals("CODE"));
        return column;
    }
}
