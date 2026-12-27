package cn.oyzh.easyshell.db.table;

import cn.oyzh.easyshell.dameng.generator.table.DamengTableAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.object.DamengCheck;
import cn.oyzh.easyshell.dameng.object.DamengForeignKey;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.dameng.object.DamengTrigger;
import cn.oyzh.easyshell.oracle.generator.table.OracleTableAlertSqlGenerator;
import cn.oyzh.easyshell.oracle.object.OracleCheck;
import cn.oyzh.easyshell.oracle.object.OracleForeignKey;
import cn.oyzh.easyshell.oracle.object.OracleTable;
import cn.oyzh.easyshell.oracle.object.OracleTrigger;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.trigger.DBTriggers;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;

/**
 * 隐式提交方言（达梦/Oracle）对象修改的「先建后删」安全顺序回归测试。
 *
 * <p>达梦 DDL 隐式提交、rollback 无法回滚；Oracle 同理。约束/触发器修改若「先 DROP 旧 →
 * 建新」，一旦建新因数据或语法失败，旧对象永久丢失。修复后：
 * <ul>
 *   <li>检查约束：同名改条件用「临时名 ADD → DROP 旧 → RENAME」，改名的用「新名 ADD → DROP 旧」；</li>
 *   <li>外键：保持 DROP 旧 → ADD 新（达梦同列双 FK 会自动替换旧 FK，无法先建后删）；</li>
 *   <li>触发器：CREATE OR REPLACE 覆盖同名，变更场景不再先 DROP（改名则建新后才删旧）。</li>
 * </ul>
 * 本测试锁定这些安全顺序。DB2/PG/SQLServer/MySQL/MariaDB 不在范围（DDL 可回滚或单条原子）。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ConstraintAlterSafeOrderTest {

    // ==================== 达梦 ====================

    @Test
    public void damengChangedTriggerDoesNotDropBeforeCreate() {
        DamengTrigger t = new DamengTrigger("trg_audit");
        t.setDefinition("PRINT 'x'");
        t.initStatus();
        t.setDefinition("PRINT 'y'");
        t.setChanged(true);

        List<String> sql = generateDameng(null, null, List.of(t));
        String all = String.join("\n", sql);
        assertTrue(all, all.contains("CREATE OR REPLACE TRIGGER"));
        assertFalse("同名变更不应先 DROP 触发器（否则建失败会丢失），实际:\n" + all,
                all.contains("DROP TRIGGER"));
    }

    @Test
    public void damengRenamedTriggerCreatesNewBeforeDroppingOld() {
        DamengTrigger t = new DamengTrigger("trg_old");
        t.setDefinition("PRINT 'x'");
        t.initStatus();
        t.setName("trg_new");
        t.setChanged(true);

        List<String> sql = generateDameng(null, null, List.of(t));
        assertTrue(sql.toString(), sql.stream().anyMatch(s -> s.contains("CREATE OR REPLACE TRIGGER") && s.contains("trg_new")));
        int createIdx = indexOf(sql, "CREATE OR REPLACE TRIGGER");
        int dropIdx = indexOf(sql, "DROP TRIGGER");
        assertTrue("改名触发器必须先建新后删旧，实际:\n" + String.join("\n", sql),
                createIdx >= 0 && dropIdx > createIdx);
    }

    @Test
    public void damengDeletedTriggerStillDrops() {
        DamengTrigger t = new DamengTrigger("trg_old");
        t.setDefinition("PRINT 'x'");
        t.initStatus();
        t.setDeleted(true);

        List<String> sql = generateDameng(null, null, List.of(t));
        assertTrue(sql.toString(), sql.stream().anyMatch(s -> s.contains("DROP TRIGGER") && s.contains("trg_old")));
        assertFalse(sql.toString(), sql.stream().anyMatch(s -> s.contains("CREATE OR REPLACE")));
    }

    @Test
    public void damengChangedForeignKeyUsesTempNameAddThenRename() {
        // 达梦 DDL 隐式提交，先 DROP 旧外键再 ADD 新外键会存在旧外键永久丢失风险，
        // 因此修改外键改为「临时名 ADD（先校验数据）→ RENAME 临时名→目标名」，
        // 同列外键由达梦在临时名 ADD 时自动替换旧外键，无需也不能再 DROP 旧名。
        DamengForeignKey fk = damengFk("fk_pid");
        fk.initStatus();
        fk.setDeletePolicy("CASCADE");
        fk.setChanged(true);

        List<String> sql = generateDameng(null, List.of(fk), null);
        String all = String.join("\n", sql);
        assertTrue(all, all.contains("ADD CONSTRAINT \"fk_pid__EASYSHELL_VERIFY\""));
        assertTrue(all, all.contains("RENAME CONSTRAINT \"fk_pid__EASYSHELL_VERIFY\" TO \"fk_pid\""));
        assertFalse("同列外键临时名 ADD 已自动替换旧外键，不应再显式 DROP 旧外键，实际:\n" + all,
                all.contains("DROP CONSTRAINT \"fk_pid\""));
        int addIdx = indexOf(sql, "ADD CONSTRAINT");
        int renameIdx = indexOf(sql, "RENAME CONSTRAINT");
        assertTrue("外键应先临时名 ADD 再 RENAME，实际:\n" + all, addIdx >= 0 && addIdx < renameIdx);
    }
    // ==================== Oracle ====================

    @Test
    public void oracleChangedCheckAddsBeforeDrop() {
        OracleCheck c = new OracleCheck("ck_age");
        c.setClause("age > 0");
        c.initStatus();
        c.setClause("age > 10");
        c.setChanged(true);

        List<String> sql = generateOracle(List.of(c), null, null);
        String all = String.join("\n", sql);
        assertTrue(all, all.contains("ADD CONSTRAINT \"ck_age__EASYSHELL_VERIFY\""));
        assertTrue(all, all.contains("DROP CONSTRAINT \"ck_age\""));
        assertTrue(all, all.contains("RENAME CONSTRAINT \"ck_age__EASYSHELL_VERIFY\" TO \"ck_age\""));
        assertTrue("Oracle 检查 ADD 必须在 DROP 之前", indexOf(sql, "ADD CONSTRAINT") < indexOf(sql, "DROP CONSTRAINT"));
    }

    @Test
    public void oracleChangedTriggerDoesNotDropBeforeCreate() {
        OracleTrigger t = new OracleTrigger("trg_audit");
        t.setDefinition("BEGIN NULL; END;");
        t.initStatus();
        t.setDefinition("BEGIN PRINT 'y'; END;");
        t.setChanged(true);

        List<String> sql = generateOracle(null, null, List.of(t));
        String all = String.join("\n", sql);
        assertTrue(all, all.contains("CREATE OR REPLACE TRIGGER"));
        assertFalse("Oracle 同名变更不应先 DROP 触发器，实际:\n" + all, all.contains("DROP TRIGGER"));
    }

    @Test
    public void oracleChangedForeignKeyKeepsDropThenAdd() {
        // 无 Oracle 真机验证同列多 FK/RENAME 行为，且外键策略变更不校验已有数据，
        // 保持 DROP 旧 → ADD 新（与检查约束的先建后删区分对待）。
        OracleForeignKey fk = oracleFk("fk_pid");
        fk.initStatus();
        fk.setDeletePolicy("CASCADE");
        fk.setChanged(true);

        List<String> sql = generateOracle(null, List.of(fk), null);
        String all = String.join("\n", sql);
        assertTrue(all, all.contains("DROP CONSTRAINT \"fk_pid\""));
        assertTrue(all, all.contains("ADD CONSTRAINT \"fk_pid\""));
        assertFalse("外键不应使用临时名，实际:\n" + all, all.contains("__EASYSHELL_VERIFY"));
        int dropIdx = indexOf(sql, "DROP CONSTRAINT");
        int addIdx = indexOf(sql, "ADD CONSTRAINT");
        assertTrue("Oracle 外键应保持 DROP 在前 ADD 在后", dropIdx >= 0 && dropIdx < addIdx);
    }

    // ==================== helpers ====================

    private static DamengForeignKey damengFk(String name) {
        DamengForeignKey fk = new DamengForeignKey();
        fk.setName(name);
        fk.setSchema("DEMO");
        fk.setTableName("child");
        fk.setReferencedDatabase("DEMO");
        fk.setReferencedTable("parent");
        fk.setDeletePolicy("NO ACTION");
        fk.setUpdatePolicy("NO ACTION");
        fk.addColumn("pid");
        fk.addReferencedColumn("id");
        return fk;
    }

    private static OracleForeignKey oracleFk(String name) {
        OracleForeignKey fk = new OracleForeignKey();
        fk.setName(name);
        fk.setSchema("DEMO");
        fk.setTableName("child");
        fk.setReferencedDatabase("DEMO");
        fk.setReferencedTable("parent");
        fk.setDeletePolicy("NO ACTION");
        fk.setUpdatePolicy("NO ACTION");
        fk.addColumn("pid");
        fk.addReferencedColumn("id");
        return fk;
    }

    private static List<String> generateDameng(List<DamengCheck> checks, List<DamengForeignKey> fks, List<DamengTrigger> triggers) {
        DamengTable table = new DamengTable();
        table.setSchema("DEMO");
        table.setName("child");
        DBTableAlertParam<DamengTable> p = new DBTableAlertParam<>(table);
        if (checks != null) p.setChecks(DBChecks.of(checks));
        if (fks != null) p.setForeignKeys(DBForeignKeys.of(fks));
        if (triggers != null) p.setTriggers(DBTriggers.of(triggers));
        return DBTableAlertSqlGenerator.generateSql(p, DamengTableAlertSqlGenerator.class);
    }

    private static List<String> generateOracle(List<OracleCheck> checks, List<OracleForeignKey> fks, List<OracleTrigger> triggers) {
        OracleTable table = new OracleTable();
        table.setSchema("DEMO");
        table.setName("child");
        DBTableAlertParam<OracleTable> p = new DBTableAlertParam<>(table);
        if (checks != null) p.setChecks(DBChecks.of(checks));
        if (fks != null) p.setForeignKeys(DBForeignKeys.of(fks));
        if (triggers != null) p.setTriggers(DBTriggers.of(triggers));
        return DBTableAlertSqlGenerator.generateSql(p, OracleTableAlertSqlGenerator.class);
    }

    private static int indexOf(List<String> sqlList, String token) {
        for (int i = 0; i < sqlList.size(); i++) {
            if (sqlList.get(i).contains(token)) return i;
        }
        return -1;
    }
}
