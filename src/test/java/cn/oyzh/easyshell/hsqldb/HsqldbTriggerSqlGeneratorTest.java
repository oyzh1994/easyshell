package cn.oyzh.easyshell.hsqldb;

import cn.oyzh.easyshell.hsqldb.generator.trigger.HsqldbTriggerCreateSqlGenerator;
import cn.oyzh.easyshell.hsqldb.object.HsqldbTrigger;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import org.junit.Assert;
import org.junit.Test;

/**
 * HSQLDB 触发器 SQL 生成测试。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbTriggerSqlGeneratorTest {

    @Test
    public void testNewTriggerDefaultsToAfterInsert() {
        Assert.assertEquals("AFTER INSERT", new HsqldbTrigger().getPolicy());
        Assert.assertEquals("AFTER INSERT", HsqldbTrigger.newTrigger("OBJECT_TEST").getPolicy());
    }

    @Test
    public void testBeforeTriggerWithDataModificationIsRejected() {
        HsqldbTrigger trigger = HsqldbTrigger.newTrigger("OBJECT_TEST");
        trigger.setName("trigger_before");
        trigger.setPolicy("BEFORE INSERT");
        trigger.setDefinition("INSERT INTO DEMO.TRIGGER_TARGET (REF_ID, ACTION, ACTION_BY) "
                + "VALUES (NEW.ID, 'INSERT', NEW.CODE)");
        try {
            HsqldbTriggerCreateSqlGenerator.generateSqlSingle(trigger, "OBJECT_TEST");
            Assert.fail("BEFORE trigger with data modification should be rejected");
        } catch (IllegalArgumentException ex) {
            Assert.assertEquals(ShellI18nHelper.shellHsqldbBeforeTriggerReadOnly(), ex.getMessage());
        }
    }

    @Test
    public void testAfterTriggerWithDataModificationGeneratesSql() {
        HsqldbTrigger trigger = HsqldbTrigger.newTrigger("OBJECT_TEST");
        trigger.setName("trigger_after");
        trigger.setDefinition("INSERT INTO DEMO.TRIGGER_TARGET (REF_ID, ACTION, ACTION_BY) "
                + "VALUES (NEW.ID, 'AFTER', NEW.CODE)");
        String sql = HsqldbTriggerCreateSqlGenerator.generateSqlSingle(trigger, "OBJECT_TEST");
        Assert.assertTrue(sql, sql.startsWith("CREATE TRIGGER \"trigger_after\" AFTER INSERT ON \"OBJECT_TEST\""));
        Assert.assertTrue(sql, sql.contains("REFERENCING NEW AS NEWROW"));
        Assert.assertTrue(sql, sql.contains("BEGIN ATOMIC INSERT INTO DEMO.TRIGGER_TARGET"));
    }

    @Test
    public void testUpdateTriggerWithNewRowAliasBodyGeneratesRowLevelSql() {
        HsqldbTrigger trigger = HsqldbTrigger.newTrigger("OBJECT_TEST");
        trigger.setName("trigger_23e76");
        trigger.setPolicy("AFTER UPDATE");
        trigger.setDefinition("INSERT INTO DEMO.TRIGGER_TARGET (REF_ID, ACTION, ACTION_BY) "
                + "VALUES (NEWROW.ID, 'UPDATE', NEWROW.CODE)");
        String sql = HsqldbTriggerCreateSqlGenerator.generateSqlSingle(trigger, "OBJECT_TEST");
        Assert.assertTrue(sql, sql.startsWith("CREATE TRIGGER \"trigger_23e76\" AFTER UPDATE ON \"OBJECT_TEST\""));
        Assert.assertTrue(sql, sql.contains("REFERENCING"));
        Assert.assertTrue(sql, sql.contains("NEW AS NEWROW"));
        Assert.assertTrue(sql, sql.contains("FOR EACH ROW"));
    }

    @Test
    public void testBeforeTriggerReadOnlyBodyStillGeneratesSql() {
        HsqldbTrigger trigger = HsqldbTrigger.newTrigger("OBJECT_TEST");
        trigger.setName("trigger_signal");
        trigger.setPolicy("BEFORE INSERT");
        trigger.setDefinition("SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'INSERT INTO blocked'");
        String sql = HsqldbTriggerCreateSqlGenerator.generateSqlSingle(trigger, "OBJECT_TEST");
        Assert.assertTrue(sql, sql.startsWith("CREATE TRIGGER \"trigger_signal\" BEFORE INSERT ON \"OBJECT_TEST\""));
    }
}
