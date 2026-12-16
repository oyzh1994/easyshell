package cn.oyzh.easyshell.db.trigger;

import cn.oyzh.easyshell.dameng.object.DamengTrigger;
import cn.oyzh.easyshell.h2.object.H2Trigger;
import cn.oyzh.easyshell.mysql.object.MysqlTrigger;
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
