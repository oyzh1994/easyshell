package cn.oyzh.easyshell.db.trigger;

import cn.oyzh.easyshell.dameng.generator.table.DamengTableAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.table.DamengTableCreateSqlGenerator;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.dameng.object.DamengTrigger;
import cn.oyzh.easyshell.db.base.ShellDBTriggerBase;
import cn.oyzh.easyshell.db2.generator.table.Db2TableAlertSqlGenerator;
import cn.oyzh.easyshell.db2.object.Db2Table;
import cn.oyzh.easyshell.db2.object.Db2Trigger;
import cn.oyzh.easyshell.h2.generator.table.H2TableAlertSqlGenerator;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.easyshell.h2.object.H2Trigger;
import cn.oyzh.easyshell.mariadb.generator.table.MariadbTableAlertSqlGenerator;
import cn.oyzh.easyshell.mariadb.object.MariadbTable;
import cn.oyzh.easyshell.mariadb.object.MariadbTrigger;
import cn.oyzh.easyshell.mysql.generator.table.MysqlTableAlertSqlGenerator;
import cn.oyzh.easyshell.mysql.object.MysqlTable;
import cn.oyzh.easyshell.mysql.object.MysqlTrigger;
import cn.oyzh.easyshell.oracle.generator.table.OracleTableAlertSqlGenerator;
import cn.oyzh.easyshell.oracle.generator.table.OracleTableCreateSqlGenerator;
import cn.oyzh.easyshell.oracle.object.OracleTable;
import cn.oyzh.easyshell.oracle.object.OracleTrigger;
import cn.oyzh.easyshell.postgresql.generator.table.PostgresqlTableAlertSqlGenerator;
import cn.oyzh.easyshell.postgresql.generator.table.PostgresqlTableCreateSqlGenerator;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTable;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTrigger;
import cn.oyzh.easyshell.sqlite.generator.table.SQLiteTableAlertSqlGenerator;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.sqlite.object.SQLiteTrigger;
import cn.oyzh.easyshell.sqlserver.generator.table.SqlServerTableAlertSqlGenerator;
import cn.oyzh.easyshell.sqlserver.generator.table.SqlServerTableCreateSqlGenerator;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTable;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTrigger;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggers;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 触发器启用/禁用能力测试。
 *
 * <p>验证模型启用状态与原始状态分离、仅切换启用状态不会触发删除重建，
 * 以及各方言按能力生成或不生成启用/禁用 DDL。</p>
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellTriggerEnabledTest {

    /**
     * 启用状态与原始状态分离，复制时同步状态
     */
    @Test
    public void enabledStateTracksOriginalAndCopies() {
        OracleTrigger source = new OracleTrigger("trg");
        source.initEnabled(false);
        assertFalse(source.isEnabled());
        assertFalse(source.originalEnabled());
        assertFalse(source.isEnabledChanged());

        source.setEnabled(true);
        assertTrue(source.isEnabled());
        assertFalse(source.originalEnabled());
        assertTrue(source.isEnabledChanged());

        source.setEnabled(false);
        assertFalse(source.isEnabledChanged());

        OracleTrigger target = new OracleTrigger();
        target.copy(source);
        assertFalse(target.isEnabled());
        assertFalse(target.originalEnabled());
        assertFalse(target.isEnabledChanged());
    }

    /**
     * 仅启用状态变化不算定义变化，不需要删除或重建触发器
     */
    @Test
    public void enabledOnlyChangeDoesNotRequireRebuild() {
        OracleTrigger trigger = loaded(new OracleTrigger("trg"), "BEGIN NULL; END;");
        trigger.setEnabled(false);
        trigger.setChangedFlag("enabled", true);

        assertTrue("模型应处于已变更状态", trigger.isChanged());
        assertFalse("仅切换启用状态不应视为定义变化", ShellTriggerHelper.isDefinitionChanged(trigger));
        assertFalse(ShellTriggerHelper.isDropRequired(trigger));
        assertFalse(ShellTriggerHelper.isCreateRequired(trigger));
        assertTrue(ShellTriggerHelper.shouldApplyEnabledSql(trigger));
    }

    /**
     * 新建触发器保持禁用时，创建后需要追加禁用语句
     */
    @Test
    public void createdDisabledTriggerRequiresDisableSql() {
        OracleTrigger trigger = loaded(new OracleTrigger("trg"), "BEGIN NULL; END;");
        trigger.setCreated(true);
        trigger.initEnabled(false);

        assertTrue(ShellTriggerHelper.isCreateRequired(trigger));
        assertFalse(ShellTriggerHelper.isDropRequired(trigger));
        assertTrue(ShellTriggerHelper.shouldApplyEnabledSql(trigger));
        assertFalse(ShellTriggerHelper.isEnabled(trigger));

        // 删除场景不应再生成启用/禁用语句
        trigger.setCreated(false);
        trigger.setDeleted(true);
        assertFalse(ShellTriggerHelper.shouldApplyEnabledSql(trigger));
    }

    /**
     * 按方言生成启用/禁用语句，不支持的方言返回 null
     */
    @Test
    public void enabledSqlFollowsDialectCapability() {
        assertEquals("ALTER TRIGGER \"DEMO\".\"trg\" DISABLE;",
                ShellTriggerHelper.enabledSql(DBDialect.ORACLE, "DEMO", "t1", "trg", false));
        assertEquals("ALTER TRIGGER \"DEMO\".\"trg\" ENABLE;",
                ShellTriggerHelper.enabledSql(DBDialect.ORACLE, "DEMO", "t1", "trg", true));
        assertEquals("ALTER TRIGGER \"DEMO\".\"trg\" DISABLE;",
                ShellTriggerHelper.enabledSql(DBDialect.DAMENG, "DEMO", "t1", "trg", false));
        assertEquals("ALTER TABLE \"DEMO\".\"t1\" DISABLE TRIGGER \"trg\";",
                ShellTriggerHelper.enabledSql(DBDialect.POSTGRESQL, "DEMO", "t1", "trg", false));
        assertEquals("ALTER TABLE \"DEMO\".\"t1\" ENABLE TRIGGER \"trg\";",
                ShellTriggerHelper.enabledSql(DBDialect.POSTGRESQL, "DEMO", "t1", "trg", true));
        assertEquals("DISABLE TRIGGER [DEMO].[trg] ON [DEMO].[t1];",
                ShellTriggerHelper.enabledSql(DBDialect.SQLSERVER, "DEMO", "t1", "trg", false));
        assertEquals("ENABLE TRIGGER [DEMO].[trg] ON [DEMO].[t1];",
                ShellTriggerHelper.enabledSql(DBDialect.SQLSERVER, "DEMO", "t1", "trg", true));

        for (DBDialect dialect : List.of(DBDialect.MYSQL, DBDialect.MARIADB, DBDialect.DB2,
                DBDialect.H2, DBDialect.SQLITE)) {
            assertNull(dialect.name() + " 不支持原生启停触发器，应返回 null",
                    ShellTriggerHelper.enabledSql(dialect, "DEMO", "t1", "trg", false));
        }
        assertNull("触发器名为空不生成语句",
                ShellTriggerHelper.enabledSql(DBDialect.ORACLE, "DEMO", "t1", " ", false));
    }

    /**
     * 修改表：支持方言仅切换启用状态时只输出启停语句；不支持方言不输出任何触发器 SQL
     */
    @Test
    public void alertGeneratorEmitsEnabledSqlOnlyForSupportedDialects() {
        for (DBDialect dialect : allDialects()) {
            DBTrigger trigger = trigger(dialect);
            loaded((ShellDBTriggerBase) trigger, "BEGIN NULL; END;");
            ((ShellDBTrigger) trigger).setEnabled(false);
            trigger.setChangedFlag("enabled", true);
            List<String> sqlList = alertSql(dialect, trigger);
            String sql = String.join("\n", sqlList);

            if (supportsEnabledDdl(dialect)) {
                assertFalse(dialect + " 仅切换启用状态不应重建触发器: " + sql,
                        sql.contains("CREATE ") || sql.contains("DROP "));
                assertTrue(dialect + " 应输出禁用语句: " + sql,
                        sql.contains(expectedDisableSql(dialect)));
            } else {
                String upper = sql.toUpperCase();
                assertFalse(dialect + " 不支持启用/禁用 DDL，不应输出启停语句: " + sql,
                        upper.contains("ENABLE TRIGGER") || upper.contains("DISABLE TRIGGER")
                                || upper.contains("ALTER TRIGGER"));
                if (dialect != DBDialect.SQLITE) {
                    // SQLite 的修改表走整表重建，会原样重建已有触发器，这是既有的表重建行为
                    assertFalse(dialect + " 不支持启用/禁用 DDL，不应输出触发器语句: " + sql,
                            upper.contains("TRIGGER"));
                }
            }
        }
    }

    /**
     * 修改表：支持方言将禁用恢复为启用，只输出启用语句
     */
    @Test
    public void alertGeneratorEmitsEnableSqlWhenReenabled() {
        OracleTrigger trigger = loaded(new OracleTrigger("trg"), "BEGIN NULL; END;");
        trigger.initEnabled(false);
        trigger.setEnabled(true);
        trigger.setChangedFlag("enabled", true);

        List<String> sqlList = DBTableAlertSqlGenerator.generateSql(
                alertParam(new OracleTable(), trigger), OracleTableAlertSqlGenerator.class);
        String sql = String.join("\n", sqlList);
        assertTrue(sql.contains("ALTER TRIGGER \"DEMO\".\"trg\" ENABLE;"));
        assertFalse(sql.contains("DISABLE"));
        assertFalse(sql.contains("CREATE ") || sql.contains("DROP "));
    }

    /**
     * 建表：初始禁用的触发器在创建后追加禁用语句
     */
    @Test
    public void createGeneratorDisablesTriggerAfterCreate() {
        OracleTrigger oracle = loaded(new OracleTrigger("trg"), "BEGIN NULL; END;");
        oracle.initEnabled(false);
        String oracleSql = String.join("\n", DBTableCreateSqlGenerator.generateSql(
                createParam(new OracleTable(), oracle), OracleTableCreateSqlGenerator.class));
        assertTrue(oracleSql, oracleSql.contains("CREATE OR REPLACE TRIGGER"));
        assertTrue(oracleSql, oracleSql.contains("ALTER TRIGGER \"DEMO\".\"trg\" DISABLE;"));
        assertTrue("禁用语句应在创建之后: " + oracleSql,
                oracleSql.indexOf("ALTER TRIGGER") > oracleSql.indexOf("CREATE OR REPLACE TRIGGER"));

        DamengTrigger dameng = loaded(new DamengTrigger("trg"), "BEGIN NULL; END;");
        dameng.initEnabled(false);
        String damengSql = String.join("\n", DBTableCreateSqlGenerator.generateSql(
                createParam(new DamengTable(), dameng), DamengTableCreateSqlGenerator.class));
        assertTrue(damengSql, damengSql.contains("CREATE OR REPLACE TRIGGER"));
        assertTrue(damengSql, damengSql.contains("ALTER TRIGGER \"DEMO\".\"trg\" DISABLE;"));

        PostgresqlTrigger postgresql = loaded(new PostgresqlTrigger("trg"), "BEGIN RETURN NEW; END;");
        postgresql.initEnabled(false);
        String pgSql = String.join("\n", DBTableCreateSqlGenerator.generateSql(
                createParam(new PostgresqlTable(), postgresql), PostgresqlTableCreateSqlGenerator.class));
        assertTrue(pgSql, pgSql.contains("CREATE TRIGGER"));
        assertTrue(pgSql, pgSql.contains("ALTER TABLE \"DEMO\".\"t1\" DISABLE TRIGGER \"trg\";"));

        SqlServerTrigger sqlServer = loaded(new SqlServerTrigger("trg"), "BEGIN RETURN; END;");
        sqlServer.initEnabled(false);
        String msSql = String.join("\n", DBTableCreateSqlGenerator.generateSql(
                createParam(new SqlServerTable(), sqlServer), SqlServerTableCreateSqlGenerator.class));
        assertTrue(msSql, msSql.contains("CREATE OR ALTER TRIGGER"));
        assertTrue(msSql, msSql.contains("DISABLE TRIGGER [DEMO].[trg] ON [DEMO].[t1];"));
    }

    // ===== helpers =====

    private static List<DBDialect> allDialects() {
        return List.of(DBDialect.ORACLE, DBDialect.DAMENG, DBDialect.POSTGRESQL, DBDialect.SQLSERVER,
                DBDialect.MYSQL, DBDialect.MARIADB, DBDialect.DB2, DBDialect.H2, DBDialect.SQLITE);
    }

    private static boolean supportsEnabledDdl(DBDialect dialect) {
        return dialect == DBDialect.ORACLE || dialect == DBDialect.DAMENG
                || dialect == DBDialect.POSTGRESQL || dialect == DBDialect.SQLSERVER;
    }

    private static String expectedDisableSql(DBDialect dialect) {
        return switch (dialect) {
            case ORACLE, DAMENG -> "ALTER TRIGGER \"DEMO\".\"trg\" DISABLE;";
            case POSTGRESQL -> "ALTER TABLE \"DEMO\".\"t1\" DISABLE TRIGGER \"trg\";";
            case SQLSERVER -> "DISABLE TRIGGER [DEMO].[trg] ON [DEMO].[t1];";
            default -> throw new IllegalArgumentException(dialect.name());
        };
    }

    private static DBTrigger trigger(DBDialect dialect) {
        return switch (dialect) {
            case ORACLE -> new OracleTrigger("trg");
            case DAMENG -> new DamengTrigger("trg");
            case POSTGRESQL -> new PostgresqlTrigger("trg");
            case SQLSERVER -> new SqlServerTrigger("trg");
            case MYSQL -> new MysqlTrigger("trg");
            case MARIADB -> new MariadbTrigger("trg");
            case DB2 -> new Db2Trigger("trg");
            case H2 -> new H2Trigger("trg");
            case SQLITE -> new SQLiteTrigger("trg");
            default -> throw new IllegalArgumentException(dialect.name());
        };
    }

    private static <T extends ShellDBTriggerBase> T loaded(T trigger, String definition) {
        trigger.setSchema("DEMO");
        trigger.setTableName("t1");
        trigger.setPolicy("BEFORE INSERT");
        trigger.setDefinition(definition);
        trigger.initStatus();
        trigger.initEnabled(true);
        return trigger;
    }

    private static <T extends DBTable> DBTableAlertParam<T> alertParam(T table, DBTrigger trigger) {
        table.setSchema("DEMO");
        table.setName("t1");
        DBTableAlertParam<T> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setTableName("t1");
        param.setColumns(DBColumns.of(List.of()));
        param.setIndexes(DBIndexs.of(List.of()));
        param.setForeignKeys(DBForeignKeys.of(List.of()));
        param.setChecks(DBChecks.of(List.of()));
        param.setTriggers(DBTriggers.of(List.of(trigger)));
        return param;
    }

    private static <T extends DBTable> DBTableCreateParam<T> createParam(T table, DBTrigger trigger) {
        table.setSchema("DEMO");
        table.setName("t1");
        DBTableCreateParam<T> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setTableName("t1");
        param.setColumns(DBColumns.of(List.of()));
        param.setIndexes(DBIndexs.of(List.of()));
        param.setForeignKeys(DBForeignKeys.of(List.of()));
        param.setChecks(DBChecks.of(List.of()));
        param.setTriggers(DBTriggers.of(List.of(trigger)));
        return param;
    }

    private static List<String> alertSql(DBDialect dialect, DBTrigger trigger) {
        return switch (dialect) {
            case ORACLE -> DBTableAlertSqlGenerator.generateSql(
                    alertParam(new OracleTable(), trigger), OracleTableAlertSqlGenerator.class);
            case DAMENG -> DBTableAlertSqlGenerator.generateSql(
                    alertParam(new DamengTable(), trigger), DamengTableAlertSqlGenerator.class);
            case POSTGRESQL -> DBTableAlertSqlGenerator.generateSql(
                    alertParam(new PostgresqlTable(), trigger), PostgresqlTableAlertSqlGenerator.class);
            case SQLSERVER -> DBTableAlertSqlGenerator.generateSql(
                    alertParam(new SqlServerTable(), trigger), SqlServerTableAlertSqlGenerator.class);
            case MYSQL -> DBTableAlertSqlGenerator.generateSql(
                    alertParam(new MysqlTable(), trigger), MysqlTableAlertSqlGenerator.class);
            case MARIADB -> DBTableAlertSqlGenerator.generateSql(
                    alertParam(new MariadbTable(), trigger), MariadbTableAlertSqlGenerator.class);
            case DB2 -> DBTableAlertSqlGenerator.generateSql(
                    alertParam(new Db2Table(), trigger), Db2TableAlertSqlGenerator.class);
            case H2 -> DBTableAlertSqlGenerator.generateSql(
                    alertParam(new H2Table(), trigger), H2TableAlertSqlGenerator.class);
            case SQLITE -> {
                SQLiteTable table = new SQLiteTable();
                SQLiteColumn keep = new SQLiteColumn("keep_id");
                keep.setType("INTEGER");
                keep.setOriginalName("keep_id");
                DBTableAlertParam<SQLiteTable> param = alertParam(table, trigger);
                param.setColumns(DBColumns.of(List.of(keep)));
                yield DBTableAlertSqlGenerator.generateSql(param, SQLiteTableAlertSqlGenerator.class);
            }
            default -> throw new IllegalArgumentException(dialect.name());
        };
    }
}
