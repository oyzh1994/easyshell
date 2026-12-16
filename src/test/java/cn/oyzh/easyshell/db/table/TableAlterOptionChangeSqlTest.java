package cn.oyzh.easyshell.db.table;

import cn.oyzh.easyshell.dameng.generator.table.DamengTableAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.db2.generator.table.Db2TableAlertSqlGenerator;
import cn.oyzh.easyshell.db2.object.Db2Table;
import cn.oyzh.easyshell.mariadb.generator.table.MariadbTableAlertSqlGenerator;
import cn.oyzh.easyshell.mariadb.object.MariadbTable;
import cn.oyzh.easyshell.mysql.generator.table.MysqlTableAlertSqlGenerator;
import cn.oyzh.easyshell.mysql.object.MysqlTable;
import cn.oyzh.easyshell.oracle.generator.table.OracleTableAlertSqlGenerator;
import cn.oyzh.easyshell.oracle.object.OracleTable;
import cn.oyzh.easyshell.postgresql.generator.table.PostgresqlTableAlertSqlGenerator;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTable;
import cn.oyzh.easyshell.sqlserver.generator.table.SqlServerTableAlertSqlGenerator;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTable;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import org.junit.Test;
import cn.oyzh.fx.db.table.DBTable;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;

/**
 * 表设计页表级选项/注释变更判定回归测试。
 *
 * <p>统一表设计页会把数据库读回的表作为 temp 的原始快照，再将界面值写回当前值。
 * ALTER 生成器必须只对「相对原始快照发生变更」的项生成 DDL；若只判断值是否非空，
 * 则选项和注释都没改也会生成 MOVE TABLESPACE、COMMENT ON TABLE 等语句。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class TableAlterOptionChangeSqlTest {

    /**
     * 达梦：未变更不生成语句，变更后生成对应语句
     */
    @Test
    public void damengOnlyGeneratesChangedOptions() {
        String unchanged = sql(DBTableAlertSqlGenerator.generateSql(alertParam(dameng()), DamengTableAlertSqlGenerator.class));
        assertFalse("未变更的表空间与注释不应生成 DDL：" + unchanged, unchanged.contains("MOVE TABLESPACE"));
        assertFalse("未变更的表空间与注释不应生成 DDL：" + unchanged, unchanged.contains("COMMENT ON TABLE"));

        DamengTable spaceChanged = dameng();
        spaceChanged.setTableSpace("MAIN2");
        String spaceSql = sql(DBTableAlertSqlGenerator.generateSql(alertParam(spaceChanged), DamengTableAlertSqlGenerator.class));
        assertTrue(spaceSql, spaceSql.contains("MOVE TABLESPACE MAIN2"));
        assertFalse("仅表空间变更时不应生成注释语句：" + spaceSql, spaceSql.contains("COMMENT ON TABLE"));

        DamengTable commentChanged = dameng();
        commentChanged.setComment("新注释");
        String commentSql = sql(DBTableAlertSqlGenerator.generateSql(alertParam(commentChanged), DamengTableAlertSqlGenerator.class));
        assertTrue(commentSql, commentSql.contains("COMMENT ON TABLE"));
        assertTrue(commentSql, commentSql.contains("'新注释'"));
        assertFalse("仅注释变更时不应生成表空间语句：" + commentSql, commentSql.contains("MOVE TABLESPACE"));
    }

    /**
     * Oracle：未变更不生成语句，变更后生成对应语句
     */
    @Test
    public void oracleOnlyGeneratesChangedOptions() {
        String unchanged = sql(DBTableAlertSqlGenerator.generateSql(alertParam(oracle()), OracleTableAlertSqlGenerator.class));
        assertFalse("未变更的表空间与注释不应生成 DDL：" + unchanged, unchanged.contains("MOVE TABLESPACE"));
        assertFalse("未变更的表空间与注释不应生成 DDL：" + unchanged, unchanged.contains("COMMENT ON TABLE"));

        OracleTable changed = oracle();
        changed.setComment("新注释");
        String commentSql = sql(DBTableAlertSqlGenerator.generateSql(alertParam(changed), OracleTableAlertSqlGenerator.class));
        assertTrue(commentSql, commentSql.contains("COMMENT ON TABLE"));
        assertFalse("仅注释变更时不应生成表空间语句：" + commentSql, commentSql.contains("MOVE TABLESPACE"));
    }

    /**
     * PostgreSQL：未变更不生成语句，变更后生成对应语句
     */
    @Test
    public void postgresqlOnlyGeneratesChangedOptions() {
        String unchanged = sql(DBTableAlertSqlGenerator.generateSql(alertParam(postgresql()), PostgresqlTableAlertSqlGenerator.class));
        assertFalse("未变更的表空间与注释不应生成 DDL：" + unchanged, unchanged.contains("SET TABLESPACE"));
        assertFalse("未变更的表空间与注释不应生成 DDL：" + unchanged, unchanged.contains("COMMENT ON TABLE"));

        PostgresqlTable changed = postgresql();
        changed.setComment("新注释");
        String commentSql = sql(DBTableAlertSqlGenerator.generateSql(alertParam(changed), PostgresqlTableAlertSqlGenerator.class));
        assertTrue(commentSql, commentSql.contains("COMMENT ON TABLE"));
        assertFalse("仅注释变更时不应生成表空间语句：" + commentSql, commentSql.contains("SET TABLESPACE"));
    }

    /**
     * DB2：未变更不生成注释语句
     */
    @Test
    public void db2OnlyGeneratesChangedComment() {
        String unchanged = sql(DBTableAlertSqlGenerator.generateSql(alertParam(db2()), Db2TableAlertSqlGenerator.class));
        assertFalse("未变更的注释不应生成 DDL：" + unchanged, unchanged.contains("COMMENT ON TABLE"));

        Db2Table changed = db2();
        changed.setComment("新注释");
        String commentSql = sql(DBTableAlertSqlGenerator.generateSql(alertParam(changed), Db2TableAlertSqlGenerator.class));
        assertTrue(commentSql, commentSql.contains("COMMENT ON TABLE"));
    }

    /**
     * SQL Server：未变更不生成扩展属性语句
     */
    @Test
    public void sqlServerOnlyGeneratesChangedComment() {
        String unchanged = sql(DBTableAlertSqlGenerator.generateSql(alertParam(sqlServer()), SqlServerTableAlertSqlGenerator.class));
        assertFalse("未变更的注释不应生成 DDL：" + unchanged, unchanged.contains("MS_Description"));

        SqlServerTable changed = sqlServer();
        changed.setComment("新注释");
        String commentSql = sql(DBTableAlertSqlGenerator.generateSql(alertParam(changed), SqlServerTableAlertSqlGenerator.class));
        assertTrue(commentSql, commentSql.contains("MS_Description"));
    }

    /**
     * MySQL：六个表选项只在各自变更时生成对应子句
     */
    @Test
    public void mysqlOnlyGeneratesChangedOptions() {
        String unchanged = sql(DBTableAlertSqlGenerator.generateSql(alertParam(mysql()), MysqlTableAlertSqlGenerator.class));
        assertTrue("未变更的表选项不应生成 ALTER：" + unchanged, unchanged.isEmpty());

        assertTrue(sql(DBTableAlertSqlGenerator.generateSql(alertParam(mysqlWith(m -> m.setComment("新注释"))), MysqlTableAlertSqlGenerator.class))
                .contains("COMMENT = '新注释'"));
        assertTrue(sql(DBTableAlertSqlGenerator.generateSql(alertParam(mysqlWith(m -> m.setEngine("MyISAM"))), MysqlTableAlertSqlGenerator.class))
                .contains("ENGINE = MyISAM"));
        assertTrue(sql(DBTableAlertSqlGenerator.generateSql(alertParam(mysqlWith(m -> m.setCharset("gbk"))), MysqlTableAlertSqlGenerator.class))
                .contains("CHARACTER SET = gbk"));
        assertTrue(sql(DBTableAlertSqlGenerator.generateSql(alertParam(mysqlWith(m -> m.setCollation("gbk_chinese_ci"))), MysqlTableAlertSqlGenerator.class))
                .contains("COLLATE = gbk_chinese_ci"));
        assertTrue(sql(DBTableAlertSqlGenerator.generateSql(alertParam(mysqlWith(m -> m.setRowFormat("COMPACT"))), MysqlTableAlertSqlGenerator.class))
                .contains("ROW_FORMAT = COMPACT"));
        assertTrue(sql(DBTableAlertSqlGenerator.generateSql(alertParam(mysqlWith(m -> m.setAutoIncrement(100L))), MysqlTableAlertSqlGenerator.class))
                .contains("AUTO_INCREMENT = 100"));
    }

    /**
     * MariaDB：六个表选项只在各自变更时生成对应子句
     */
    @Test
    public void mariadbOnlyGeneratesChangedOptions() {
        String unchanged = sql(DBTableAlertSqlGenerator.generateSql(alertParam(mariadb()), MariadbTableAlertSqlGenerator.class));
        assertTrue("未变更的表选项不应生成 ALTER：" + unchanged, unchanged.isEmpty());

        assertTrue(sql(DBTableAlertSqlGenerator.generateSql(alertParam(mariadbWith(m -> m.setComment("新注释"))), MariadbTableAlertSqlGenerator.class))
                .contains("COMMENT = '新注释'"));
        assertTrue(sql(DBTableAlertSqlGenerator.generateSql(alertParam(mariadbWith(m -> m.setEngine("MyISAM"))), MariadbTableAlertSqlGenerator.class))
                .contains("ENGINE = MyISAM"));
        assertTrue(sql(DBTableAlertSqlGenerator.generateSql(alertParam(mariadbWith(m -> m.setCharset("gbk"))), MariadbTableAlertSqlGenerator.class))
                .contains("CHARACTER SET = gbk"));
        assertTrue(sql(DBTableAlertSqlGenerator.generateSql(alertParam(mariadbWith(m -> m.setCollation("gbk_chinese_ci"))), MariadbTableAlertSqlGenerator.class))
                .contains("COLLATE = gbk_chinese_ci"));
        assertTrue(sql(DBTableAlertSqlGenerator.generateSql(alertParam(mariadbWith(m -> m.setRowFormat("COMPACT"))), MariadbTableAlertSqlGenerator.class))
                .contains("ROW_FORMAT = COMPACT"));
        assertTrue(sql(DBTableAlertSqlGenerator.generateSql(alertParam(mariadbWith(m -> m.setAutoIncrement(100L))), MariadbTableAlertSqlGenerator.class))
                .contains("AUTO_INCREMENT = 100"));
    }

    /**
     * MySQL：清空表选项不得生成 {@code = null}，清空注释应生成空字符串
     */
    @Test
    public void mysqlClearedTableOptionsDoNotGenerateNull() {
        String sql = sql(DBTableAlertSqlGenerator.generateSql(alertParam(mysqlWith(table -> {
            table.setCharset(null);
            table.setCollation(null);
            table.setEngine(null);
            table.setRowFormat(null);
            table.setAutoIncrement(null);
            table.setComment(null);
        })), MysqlTableAlertSqlGenerator.class));
        assertFalse("清空表选项不应生成 null：" + sql, sql.contains("= null"));
        assertFalse("清空自增值不应生成 DDL：" + sql, sql.contains("AUTO_INCREMENT"));
        assertTrue("清空注释应生成空字符串：" + sql, sql.contains("COMMENT = ''"));
    }

    /**
     * MariaDB：清空表选项不得生成 {@code = null}，清空注释应生成空字符串
     */
    @Test
    public void mariadbClearedTableOptionsDoNotGenerateNull() {
        String sql = sql(DBTableAlertSqlGenerator.generateSql(alertParam(mariadbWith(table -> {
            table.setCharset(null);
            table.setCollation(null);
            table.setEngine(null);
            table.setRowFormat(null);
            table.setAutoIncrement(null);
            table.setComment(null);
        })), MariadbTableAlertSqlGenerator.class));
        assertFalse("清空表选项不应生成 null：" + sql, sql.contains("= null"));
        assertFalse("清空自增值不应生成 DDL：" + sql, sql.contains("AUTO_INCREMENT"));
        assertTrue("清空注释应生成空字符串：" + sql, sql.contains("COMMENT = ''"));
    }

    private static String sql(java.util.List<String> sqlList) {
        return String.join("\n", sqlList);
    }

    private static <T extends DBTable> DBTableAlertParam<T> alertParam(T table) {
        return new DBTableAlertParam<>(table);
    }

    /**
     * 模拟从数据库读回的表：先写入库中的表级值，再提交为原始快照
     */
    private static DamengTable dameng() {
        DamengTable table = new DamengTable();
        table.setSchema("DEMO");
        table.setName("object_test");
        table.setTableSpace("MAIN");
        table.setComment("对象测试表");
        table.commitCurrentData();
        return table;
    }

    private static OracleTable oracle() {
        OracleTable table = new OracleTable();
        table.setSchema("DEMO");
        table.setName("object_test");
        table.setTableSpace("USERS");
        table.setComment("对象测试表");
        table.commitCurrentData();
        return table;
    }

    private static PostgresqlTable postgresql() {
        PostgresqlTable table = new PostgresqlTable();
        table.setSchema("public");
        table.setName("object_test");
        table.setTableSpace("pg_default");
        table.setComment("对象测试表");
        table.commitCurrentData();
        return table;
    }

    private static Db2Table db2() {
        Db2Table table = new Db2Table();
        table.setSchema("DEMO");
        table.setName("object_test");
        table.setTableSpace("USERSPACE1");
        table.setComment("对象测试表");
        table.commitCurrentData();
        return table;
    }

    private static SqlServerTable sqlServer() {
        SqlServerTable table = new SqlServerTable();
        table.setSchema("dbo");
        table.setName("object_test");
        table.setComment("对象测试表");
        table.commitCurrentData();
        return table;
    }

    private static MysqlTable mysql() {
        return mysqlWith(table -> {
        });
    }

    private static MysqlTable mysqlWith(java.util.function.Consumer<MysqlTable> change) {
        MysqlTable table = new MysqlTable();
        table.setDbName("demo2");
        table.setName("t2");
        table.setEngine("InnoDB");
        table.setCharset("utf8mb4");
        table.setCollation("utf8mb4_general_ci");
        table.setRowFormat("DYNAMIC");
        table.setAutoIncrement(1L);
        table.setComment("对象测试表");
        table.commitCurrentData();
        change.accept(table);
        return table;
    }

    private static MariadbTable mariadb() {
        return mariadbWith(table -> {
        });
    }

    private static MariadbTable mariadbWith(java.util.function.Consumer<MariadbTable> change) {
        MariadbTable table = new MariadbTable();
        table.setDbName("demo2");
        table.setName("t2");
        table.setEngine("InnoDB");
        table.setCharset("utf8mb4");
        table.setCollation("utf8mb4_general_ci");
        table.setRowFormat("DYNAMIC");
        table.setAutoIncrement(1L);
        table.setComment("对象测试表");
        table.commitCurrentData();
        change.accept(table);
        return table;
    }
}
