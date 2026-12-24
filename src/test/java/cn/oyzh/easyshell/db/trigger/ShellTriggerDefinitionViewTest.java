package cn.oyzh.easyshell.db.trigger;

import cn.oyzh.easyshell.dameng.object.DamengTrigger;
import cn.oyzh.easyshell.h2.object.H2Trigger;
import cn.oyzh.easyshell.mysql.object.MysqlTrigger;
import cn.oyzh.easyshell.opengauss.object.OpenGaussTrigger;
import cn.oyzh.easyshell.oceanbase.generator.table.OceanbaseTableAlertSqlGenerator;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseTable;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseTrigger;
import cn.oyzh.easyshell.oracle.object.OracleTrigger;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTrigger;
import cn.oyzh.easyshell.sqlite.object.SQLiteTrigger;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTrigger;
import cn.oyzh.fx.db.trigger.DBTrigger;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 触发器完整定义展示与回写测试。
 *
 * <p>验证设计页下方编辑器展示完整 CREATE TRIGGER 定义，编辑时只回写触发器主体，
 * 避免生成器二次拼接出嵌套 DDL。</p>
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellTriggerDefinitionViewTest {

    /**
     * 已加载触发器优先展示数据库回读的完整定义（如达梦 TRIGGER_BODY）
     */
    @Test
    public void loadedTriggerShowsFullCreateDefinition() {
        String full = "CREATE OR REPLACE TRIGGER trg_object_test_insert AFTER INSERT ON object_test "
                + "FOR EACH ROW BEGIN\n    INSERT INTO trigger_target (ref_id, action) "
                + "VALUES (NEW.id, 'INSERT');\nEND";
        DamengTrigger trigger = new DamengTrigger("trg_object_test_insert");
        trigger.setSchema("DEMO");
        trigger.setTableName("object_test");
        trigger.setDefinition("INSERT INTO trigger_target (ref_id, action) VALUES (NEW.id, 'INSERT');");
        trigger.setPolicy("AFTER INSERT");
        trigger.setCreateDefinition(full);
        trigger.commitCurrentData();

        assertEquals(full, ShellTriggerHelper.fullDefinition(trigger));

        String edited = full.replace("'INSERT'", "'UPDATE'");
        String body = ShellTriggerHelper.extractDefinition(trigger, edited);
        assertTrue(body, body.contains("'UPDATE'"));
        assertFalse("回写主体不应包含 CREATE TRIGGER 头部: " + body,
                body.toUpperCase().contains("CREATE OR REPLACE TRIGGER"));
        assertFalse("回写主体不应包含外层 BEGIN/END: " + body,
                body.toUpperCase().startsWith("BEGIN") || body.toUpperCase().endsWith("END;"));
    }

    /**
     * 未保存完整定义时按当前字段拼接完整定义，编辑完整定义可还原主体
     */
    @Test
    public void composedFullDefinitionRoundTripsBodyForDialects() {
        for (DBTrigger trigger : ListHolder.triggers()) {
            String body = trigger.getDefinition();
            String full = ShellTriggerHelper.fullDefinition(trigger);
            assertTrue(trigger.getDialect() + " 应生成完整定义: " + full,
                    full.contains("TRIGGER")
                            && full.replace(";", "").contains(body.replace(";", "").strip()));
            String extracted = ShellTriggerHelper.extractDefinition(trigger, full);
            assertTrue(trigger.getDialect() + " 完整定义应能还原主体: " + extracted,
                    extracted != null
                            && extracted.replace(";", "").contains(body.replace(";", "").strip()));
            assertFalse(trigger.getDialect() + " 还原主体不应带 CREATE 头部: " + extracted,
                    extracted.toUpperCase().startsWith("CREATE"));
        }
    }

    /**
     * OceanBase 部分版本的 ACTION_STATEMENT 带 TRIGGER 头部，加载和生成 DDL 时都应还原为主体。
     */
    @Test
    public void oceanbaseActionStatementHeaderIsNormalized() {
        OceanbaseTrigger trigger = new OceanbaseTrigger("trg_object_test_update");
        trigger.setTableName("object_test");
        trigger.setPolicy("AFTER UPDATE");
        String actionStatement = "TRIGGER trg_object_test_update\n"
                + "    AFTER UPDATE\n"
                + "    ON object_test\n"
                + "    FOR EACH ROW\n"
                + "    INSERT INTO trigger_target (ref_id, action) VALUES (NEW.id, 'UPDATE')";

        String body = ShellTriggerHelper.normalizeDefinition(trigger, actionStatement);

        assertEquals("INSERT INTO trigger_target (ref_id, action) VALUES (NEW.id, 'UPDATE')", body);
        assertFalse(body.toUpperCase().contains("TRIGGER trg_object_test_update"));
        assertFalse(body.toUpperCase().contains("FOR EACH ROW"));
    }

    /**
     * 表设计保存时，即使模型中残留 OceanBase 回读的完整头部，也不能拼出嵌套的 FOR EACH ROW TRIGGER。
     */
    @Test
    public void oceanbaseAlertGeneratorDoesNotNestTriggerHeader() {
        OceanbaseTrigger trigger = new OceanbaseTrigger("trg_object_test_update");
        trigger.setDbName("demo");
        trigger.setTableName("object_test");
        trigger.setPolicy("AFTER UPDATE");
        trigger.setCreated(true);
        trigger.setDefinition("TRIGGER trg_object_test_update AFTER UPDATE ON object_test "
                + "FOR EACH ROW INSERT INTO trigger_target (ref_id, action) VALUES (NEW.id, 'UPDATE')");

        OceanbaseTable table = new OceanbaseTable();
        table.setDbName("demo");
        table.setName("object_test");

        cn.oyzh.fx.db.param.DBTableAlertParam<OceanbaseTable> param =
                new cn.oyzh.fx.db.param.DBTableAlertParam<>(table);
        param.setTable(table);
        param.setDbName("demo");
        param.setTableName("object_test");
        param.setColumns(cn.oyzh.fx.db.column.DBColumns.of(java.util.List.of()));
        param.setIndexes(cn.oyzh.fx.db.index.DBIndexs.of(java.util.List.of()));
        param.setForeignKeys(cn.oyzh.fx.db.foreignKey.DBForeignKeys.of(java.util.List.of()));
        param.setChecks(cn.oyzh.fx.db.check.DBChecks.of(java.util.List.of()));
        param.setTriggers(cn.oyzh.fx.db.trigger.DBTriggers.of(java.util.List.of(trigger)));

        java.util.List<String> sqlList = cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator.generateSql(
                param, OceanbaseTableAlertSqlGenerator.class);
        String sql = String.join("\n", sqlList);

        assertTrue(sql, sql.contains("CREATE TRIGGER"));
        assertTrue(sql, sql.contains("FOR EACH ROW INSERT INTO trigger_target"));
        assertFalse("触发器头部被重复拼接: " + sql, sql.contains("FOR EACH ROW TRIGGER"));
    }

    /**
     * PostgreSQL 已加载触发器应使用数据库回读的真实函数定义（含真实函数名）与触发器定义
     */
    @Test
    public void postgresqlLoadedTriggerUsesActualFunctionDefinition() {
        String functionDefinition = "CREATE OR REPLACE FUNCTION \"demo\".\"custom_fn\"()\n"
                + "  RETURNS trigger\n  LANGUAGE plpgsql\n AS $function$BEGIN RETURN NEW; END;$function$";
        String triggerDefinition = "CREATE TRIGGER \"trg\" AFTER INSERT ON \"demo\".\"t1\" "
                + "FOR EACH ROW EXECUTE FUNCTION \"demo\".\"custom_fn\"()";
        PostgresqlTrigger trigger = new PostgresqlTrigger("trg");
        trigger.setSchema("demo");
        trigger.setTableName("t1");
        trigger.setPolicy("AFTER INSERT");
        trigger.setDefinition("BEGIN RETURN NEW; END;");
        trigger.setFunctionDefinition(functionDefinition);
        trigger.setCreateDefinition(triggerDefinition);
        trigger.commitCurrentData();

        String full = ShellTriggerHelper.fullDefinition(trigger);
        assertTrue("应保留真实函数名: " + full, full.contains("\"custom_fn\""));
        assertFalse("不应拼接不存在的约定函数名: " + full, full.contains("t1_trg_fn"));
        assertTrue("应包含触发器定义: " + full, full.contains("CREATE TRIGGER \"trg\""));
        assertTrue("两条语句均应以分号结尾: " + full, full.endsWith("();"));
    }

    /**
     * PostgreSQL 自定义函数名触发器在编辑/删除时按真实函数名清理旧函数
     */
    @Test
    public void postgresqlAlertDropsActualCustomFunction() {
        PostgresqlTrigger trigger = new PostgresqlTrigger("trg");
        trigger.setSchema("demo");
        trigger.setTableName("t1");
        trigger.setPolicy("AFTER INSERT");
        trigger.setDefinition("BEGIN RETURN NEW; END;");
        trigger.setFunctionDefinition("CREATE OR REPLACE FUNCTION \"demo\".\"custom_fn\"() "
                + "RETURNS trigger LANGUAGE plpgsql AS $function$BEGIN RETURN NEW; END;$function$");
        trigger.setCreateDefinition("CREATE TRIGGER \"trg\" AFTER INSERT ON \"demo\".\"t1\" "
                + "FOR EACH ROW EXECUTE FUNCTION \"demo\".\"custom_fn\"()");
        trigger.commitCurrentData();
        trigger.setDefinition("BEGIN RETURN OLD; END;");

        cn.oyzh.easyshell.postgresql.object.PostgresqlTable table =
                new cn.oyzh.easyshell.postgresql.object.PostgresqlTable();
        table.setSchema("demo");
        table.setName("t1");
        cn.oyzh.fx.db.param.DBTableAlertParam<cn.oyzh.easyshell.postgresql.object.PostgresqlTable> param =
                new cn.oyzh.fx.db.param.DBTableAlertParam<>(table);
        param.setTable(table);
        param.setDbName("postgres");
        param.setSchema("demo");
        param.setTableName("t1");
        param.setColumns(cn.oyzh.fx.db.column.DBColumns.of(java.util.List.of()));
        param.setIndexes(cn.oyzh.fx.db.index.DBIndexs.of(java.util.List.of()));
        param.setForeignKeys(cn.oyzh.fx.db.foreignKey.DBForeignKeys.of(java.util.List.of()));
        param.setChecks(cn.oyzh.fx.db.check.DBChecks.of(java.util.List.of()));
        param.setTriggers(cn.oyzh.fx.db.trigger.DBTriggers.of(java.util.List.of(trigger)));

        java.util.List<String> sqlList = cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator.generateSql(
                param, cn.oyzh.easyshell.postgresql.generator.table.PostgresqlTableAlertSqlGenerator.class);
        String sql = String.join("\n", sqlList);
        assertTrue("应删除真实自定义函数: " + sql,
                sql.contains("DROP FUNCTION IF EXISTS \"demo\".\"custom_fn\"();"));
        assertTrue("自定义函数应仅在无其他触发器依赖时删除: " + sql,
                sql.contains("to_regprocedure('\"demo\".\"custom_fn\"()')"));
        assertFalse("不应按约定名删除不存在的函数: " + sql,
                sql.contains("DROP FUNCTION IF EXISTS \"demo\".\"t1_trg_fn\"")
                        || sql.contains("to_regprocedure('\"demo\".\"t1_trg_fn\""));
    }

    /**
     * openGauss 自定义函数名触发器在编辑/删除时按真实函数名清理旧函数；
     * openGauss 不支持 to_regprocedure，条件判断需改为 pg_proc 关联查询
     */
    @Test
    public void opengaussAlertDropsActualCustomFunction() {
        OpenGaussTrigger trigger = new OpenGaussTrigger("trg");
        trigger.setSchema("demo");
        trigger.setTableName("t1");
        trigger.setPolicy("AFTER INSERT");
        trigger.setDefinition("BEGIN RETURN NEW; END;");
        trigger.setFunctionDefinition("CREATE OR REPLACE FUNCTION \"demo\".\"custom_fn\"() "
                + "RETURNS trigger LANGUAGE plpgsql AS $function$BEGIN RETURN NEW; END;$function$");
        trigger.setCreateDefinition("CREATE TRIGGER \"trg\" AFTER INSERT ON \"demo\".\"t1\" "
                + "FOR EACH ROW EXECUTE PROCEDURE \"demo\".\"custom_fn\"()");
        trigger.commitCurrentData();
        trigger.setDefinition("BEGIN RETURN OLD; END;");

        cn.oyzh.easyshell.opengauss.object.OpenGaussTable table =
                new cn.oyzh.easyshell.opengauss.object.OpenGaussTable();
        table.setSchema("demo");
        table.setName("t1");
        cn.oyzh.fx.db.param.DBTableAlertParam<cn.oyzh.easyshell.opengauss.object.OpenGaussTable> param =
                new cn.oyzh.fx.db.param.DBTableAlertParam<>(table);
        param.setTable(table);
        param.setDbName("gaussdb");
        param.setSchema("demo");
        param.setTableName("t1");
        param.setColumns(cn.oyzh.fx.db.column.DBColumns.of(java.util.List.of()));
        param.setIndexes(cn.oyzh.fx.db.index.DBIndexs.of(java.util.List.of()));
        param.setForeignKeys(cn.oyzh.fx.db.foreignKey.DBForeignKeys.of(java.util.List.of()));
        param.setChecks(cn.oyzh.fx.db.check.DBChecks.of(java.util.List.of()));
        param.setTriggers(cn.oyzh.fx.db.trigger.DBTriggers.of(java.util.List.of(trigger)));

        java.util.List<String> sqlList = cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator.generateSql(
                param, cn.oyzh.easyshell.opengauss.generator.table.OpenGaussTableAlertSqlGenerator.class);
        String sql = String.join("\n", sqlList);
        assertTrue("应删除真实自定义函数: " + sql,
                sql.contains("DROP FUNCTION IF EXISTS \"demo\".\"custom_fn\"();"));
        assertTrue("应按函数名与模式名判断触发器依赖: " + sql,
                sql.contains("p.proname = 'custom_fn'") && sql.contains("n.nspname = 'demo'")
                        && sql.contains("p.pronargs = 0"));
        assertFalse("openGauss 不支持 to_regprocedure: " + sql,
                sql.contains("to_regprocedure"));
        assertFalse("不应按约定名删除不存在的函数: " + sql,
                sql.contains("DROP FUNCTION IF EXISTS \"demo\".\"t1_trg_fn\"")
                        || sql.contains("p.proname = 't1_trg_fn'"));
    }

    /**
     * openGauss 函数名拆分：未加引号折叠为小写，引号内保留大小写与特殊字符，未限定模式时按可见性判断
     */
    @Test
    public void opengaussDropFunctionSqlHandlesQuotedName() {
        String quoted = cn.oyzh.easyshell.opengauss.ShellOpenGaussHelper
                .dropFunctionIfUnusedSql("\"My.Schema\".\"my.fn\"");
        assertTrue(quoted, quoted.contains("p.proname = 'my.fn'") && quoted.contains("n.nspname = 'My.Schema'"));
        assertTrue(quoted, quoted.contains("DROP FUNCTION IF EXISTS \"My.Schema\".\"my.fn\"();"));

        String plain = cn.oyzh.easyshell.opengauss.ShellOpenGaussHelper
                .dropFunctionIfUnusedSql("DEMO.Fn_X");
        assertTrue(plain, plain.contains("p.proname = 'fn_x'") && plain.contains("n.nspname = 'demo'"));

        String unqualified = cn.oyzh.easyshell.opengauss.ShellOpenGaussHelper
                .dropFunctionIfUnusedSql("fn_x");
        assertTrue(unqualified, unqualified.contains("p.proname = 'fn_x'")
                && unqualified.contains("pg_function_is_visible(p.oid)"));

        String escaped = cn.oyzh.easyshell.opengauss.ShellOpenGaussHelper
                .dropFunctionIfUnusedSql("demo.fn'x");
        assertTrue(escaped, escaped.contains("p.proname = 'fn''x'"));
    }

    /**
     * 提供各方言触发器样例
     */
    private static final class ListHolder {
        static java.util.List<DBTrigger> triggers() {
            OracleTrigger oracle = new OracleTrigger("trg");
            oracle.setSchema("DEMO");
            oracle.setTableName("t1");
            oracle.setPolicy("BEFORE INSERT");
            oracle.setDefinition("BEGIN NULL; END;");

            MysqlTrigger mysql = new MysqlTrigger("trg");
            mysql.setDbName("demo");
            mysql.setTableName("t1");
            mysql.setPolicy("AFTER INSERT");
            mysql.setDefinition("BEGIN SET @a = 1; END");

            PostgresqlTrigger postgresql = new PostgresqlTrigger("trg");
            postgresql.setSchema("demo");
            postgresql.setTableName("t1");
            postgresql.setPolicy("AFTER INSERT");
            postgresql.setDefinition("BEGIN RETURN NEW; END;");

            SqlServerTrigger sqlServer = new SqlServerTrigger("trg");
            sqlServer.setSchema("demo");
            sqlServer.setTableName("t1");
            sqlServer.setPolicy("AFTER INSERT");
            sqlServer.setDefinition("BEGIN RETURN; END");

            H2Trigger h2 = new H2Trigger("trg");
            h2.setSchema("PUBLIC");
            h2.setTableName("t1");
            h2.setPolicy("AFTER INSERT");
            h2.setDefinition("DELETE FROM t1;");

            SQLiteTrigger sqlite = new SQLiteTrigger("trg");
            sqlite.setTableName("t1");
            sqlite.setPolicy("AFTER INSERT");
            sqlite.setDefinition("DELETE FROM t1;");
            return java.util.List.of(oracle, mysql, postgresql, sqlServer, h2, sqlite);
        }
    }
}
