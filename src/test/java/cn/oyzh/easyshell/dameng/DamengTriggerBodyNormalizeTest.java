package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.generator.table.DamengTableAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.generator.table.DamengTableCreateSqlGenerator;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.dameng.object.DamengTrigger;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.trigger.DBTriggers;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBTableCreateSqlGenerator;

/**
 * 达梦触发器定义规范化回归测试。
 *
 * <p>缺陷复现：达梦 ALL_TRIGGERS.TRIGGER_BODY 回读的是完整
 * {@code CREATE OR REPLACE TRIGGER ...} DDL，克隆生成的触发器结尾为 {@code END}（无分号）。
 * 旧版 {@code fixTiggerDefinition} 用 {@code contains("END;")} 精确匹配截取主体，
 * 截取失败导致完整 DDL 被当成主体回显；表设计页保存时生成器再把这段完整 DDL
 * 包进 {@code FOR EACH ROW BEGIN ... END}，形成
 * {@code BEGIN CREATE OR REPLACE TRIGGER ... END} 双重嵌套，
 * 达梦报「第 1 行 TRIGGER 附近语法出错」。</p>
 *
 * <p>本测试锁定：①各种 DDL 形态都能提取出纯主体；②回读层与两个生成器
 * 都不会产出双重 CREATE OR REPLACE TRIGGER。可脱离真库运行。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class DamengTriggerBodyNormalizeTest {

    private static final String BODY = "insert into t_log(\"log\") values('a');";

    // ===== 一、主体提取：fixTiggerDefinition / normalizeTriggerBody =====

    /**
     * 正常触发器（END 带分号）：提取纯主体（截图中的常规回显）。
     */
    @Test
    public void normalDdlWithTerminator() {
        assertEquals(BODY, ShellDamengHelper.fixTiggerDefinition(
                "CREATE OR REPLACE TRIGGER \"trigger_21a06\" AFTER INSERT ON \"t1\" "
                        + "FOR EACH ROW BEGIN " + BODY + " END;"));
    }

    /**
     * 缺陷直接复现：克隆触发器 END 后无分号，旧实现截取失败会返回完整 DDL。
     */
    @Test
    public void cloneDdlWithoutTerminator() {
        String ddl = "CREATE OR REPLACE TRIGGER \"trigger_f979a_clone_f04\" AFTER UPDATE ON \"t1\" "
                + "FOR EACH ROW BEGIN " + BODY + " END";
        String body = ShellDamengHelper.fixTiggerDefinition(ddl);
        assertEquals("克隆触发器必须提取出纯主体而非完整 DDL", BODY, body);
        assertFalse("主体不得残留 CREATE OR REPLACE TRIGGER",
                body.toUpperCase().contains("CREATE OR REPLACE TRIGGER"));
    }

    /**
     * 换行、大小写、空白不固定时仍能提取（GET_DDL 可能格式化输出）。
     */
    @Test
    public void multilineAndCaseInsensitive() {
        assertEquals(BODY, ShellDamengHelper.normalizeTriggerBody(
                "create or replace trigger trg\n after update on t1\n for each row\n begin\n "
                        + BODY + "\n end;"));
    }

    /**
     * 已是纯主体（用户手工输入）时原样保留，仅去首尾空白。
     */
    @Test
    public void pureBodyKeptAsIs() {
        assertEquals(BODY, ShellDamengHelper.normalizeTriggerBody("  " + BODY + "  "));
    }

    /**
     * 嵌套 PL/SQL 块：贪婪取最外层 END，保留内层 END IF。
     */
    @Test
    public void nestedEndIfPreserved() {
        String inner = "IF 1=1 THEN " + BODY + " END IF;";
        String ddl = "CREATE OR REPLACE TRIGGER \"trg\" AFTER UPDATE ON \"t1\" "
                + "FOR EACH ROW BEGIN " + inner + " END;";
        assertEquals(inner, ShellDamengHelper.normalizeTriggerBody(ddl));
    }

    /**
     * SQL*Plus 结束符与 END 后带触发器名。
     */
    @Test
    public void terminatorSlashAndNamedEnd() {
        String body = ShellDamengHelper.normalizeTriggerBody(
                "CREATE OR REPLACE TRIGGER \"trg\" AFTER UPDATE ON \"t1\" "
                        + "FOR EACH ROW BEGIN " + BODY + " END trg; /");
        assertEquals(BODY, body);
    }

    /**
     * 空定义按原样返回（交给上层判无效），不抛异常。
     */
    @Test
    public void blankKeptAsIs() {
        assertEquals("", ShellDamengHelper.normalizeTriggerBody(""));
        org.junit.Assert.assertNull(ShellDamengHelper.normalizeTriggerBody(null));
    }

    // ===== 二、生成器：绝不产出双重 CREATE OR REPLACE TRIGGER =====

    /**
     * 改表生成器：definition 为完整 DDL 时只包装一次。
     */
    @Test
    public void alterGeneratorNoDoubleWrap() {
        String ddl = "CREATE OR REPLACE TRIGGER \"trigger_f979a_clone_f04\" AFTER UPDATE ON \"t1\" "
                + "FOR EACH ROW BEGIN " + BODY + " END";
        String sql = String.join("\n", alterSql(ddl));
        assertEquals("完整 DDL 应被提取后只包一层", 1,
                countIgnoreCase(sql, "CREATE OR REPLACE TRIGGER"));
        assertTrue("主体应保留且不带嵌套 CREATE", sql.contains(BODY));
        assertTrue("应含 FOR EACH ROW BEGIN 包裹",
                sql.toUpperCase().contains("FOR EACH ROW BEGIN"));
    }

    /**
     * 建表生成器：definition 为完整 DDL 时只包装一次。
     */
    @Test
    public void createGeneratorNoDoubleWrap() {
        String ddl = "CREATE OR REPLACE TRIGGER \"trigger_f979a_clone_f04\" AFTER UPDATE ON \"t1\" "
                + "FOR EACH ROW BEGIN " + BODY + " END;";
        String sql = String.join("\n", createSql(ddl));
        assertEquals("建表路径完整 DDL 应只包一层", 1,
                countIgnoreCase(sql, "CREATE OR REPLACE TRIGGER"));
        assertTrue(sql.contains(BODY));
    }

    /**
     * 正常纯主体（新建触发器）仍生成合法单层 DDL，无回归。
     */
    @Test
    public void pureBodyStillGeneratesSingleLayer() {
        String sql = String.join("\n", alterSql(BODY));
        assertEquals(1, countIgnoreCase(sql, "CREATE OR REPLACE TRIGGER"));
        assertTrue(sql.contains("FOR EACH ROW BEGIN " + BODY + " END;"));
    }

    // ===== helpers =====

    private static List<String> alterSql(String definition) {
        DamengTable table = new DamengTable();
        table.setSchema("DEMO");
        table.setName("t1");
        DamengTrigger trigger = trigger(definition);
        trigger.setCreated(true);
        DBTableAlertParam<DamengTable> param = new DBTableAlertParam<>(table);
        param.setTableName("t1");
        param.setTriggers(DBTriggers.of(List.of(trigger)));
        return DBTableAlertSqlGenerator.generateSql(param, DamengTableAlertSqlGenerator.class);
    }

    private static List<String> createSql(String definition) {
        DamengTable table = new DamengTable();
        table.setSchema("DEMO");
        table.setName("t1");
        DamengTrigger trigger = trigger(definition);
        DBTableCreateParam<DamengTable> param = new DBTableCreateParam<>(table);
        param.setTableName("t1");
        param.setColumns(DBColumns.of(List.of()));
        param.setTriggers(DBTriggers.of(List.of(trigger)));
        return DBTableCreateSqlGenerator.generateSql(param, DamengTableCreateSqlGenerator.class);
    }

    private static DamengTrigger trigger(String definition) {
        DamengTrigger trigger = new DamengTrigger("trigger_f979a_clone_f04");
        trigger.setSchema("DEMO");
        trigger.setTableName("t1");
        trigger.setPolicy("AFTER UPDATE");
        trigger.setDefinition(definition);
        return trigger;
    }

    private static int countIgnoreCase(String value, String token) {
        String upper = value.toUpperCase();
        String t = token.toUpperCase();
        int count = 0;
        int index = 0;
        while ((index = upper.indexOf(t, index)) >= 0) {
            count++;
            index += t.length();
        }
        return count;
    }
}
