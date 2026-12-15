package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.generator.table.DamengTableAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.object.DamengCheck;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;

/**
 * 达梦检查约束修改 SQL 回归测试。
 *
 * <p>达梦 DDL 隐式提交、rollback 无法回滚；旧实现「先 DROP 旧约束 → ADD 新约束」，
 * 一旦已有数据不满足新条件，ADD 抛「违反CHECK约束」，旧约束已被永久删除（检查丢失）。
 * 修复为「先建后删」：先用临时名 ADD（数据校验在此，失败则旧约束完好）→
 * DROP 旧约束 → RENAME 临时名为目标名。本测试锁定该安全顺序。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class DamengCheckAlterSqlTest {

    /**
     * 同名改条件：ADD 临时名 → DROP 旧 → RENAME，且 ADD 在 DROP 之前
     */
    @Test
    public void changedClauseAddsBeforeDrop() {
        DamengCheck check = checkWithClause("ck_age", "age > 0", "age > 10");
        List<String> sqlList = generate(check);
        String sql = String.join("\n", sqlList);

        assertEquals("改条件应生成 ADD/DROP/RENAME 三条语句，实际:\n" + sql, 3, sqlList.size());
        assertTrue(sql, sql.contains("ADD CONSTRAINT \"ck_age__EASYSHELL_VERIFY\" CHECK (age > 10)"));
        assertTrue(sql, sql.contains("DROP CONSTRAINT \"ck_age\";"));
        assertTrue(sql, sql.contains("RENAME CONSTRAINT \"ck_age__EASYSHELL_VERIFY\" TO \"ck_age\""));

        int addIdx = indexOf(sqlList, "ADD CONSTRAINT");
        int dropIdx = indexOf(sqlList, "DROP CONSTRAINT");
        int renameIdx = indexOf(sqlList, "RENAME CONSTRAINT");
        assertTrue("数据校验(ADD)必须发生在 DROP 之前，实际:\n" + sql, addIdx >= 0 && addIdx < dropIdx);
        assertTrue("RENAME 必须在 DROP 之后，实际:\n" + sql, dropIdx < renameIdx);
    }

    /**
     * 改名：新旧名不同，直接用新名 ADD 校验 → DROP 旧名（2 条，无需 RENAME）
     */
    @Test
    public void renamedCheckAddsBeforeDrop() {
        DamengCheck check = checkRenamed("ck_age", "ck_age2", "age > 0");
        List<String> sqlList = generate(check);
        String sql = String.join("\n", sqlList);

        assertEquals("改名应生成 ADD/DROP 两条语句，实际:\n" + sql, 2, sqlList.size());
        assertTrue(sql, sql.contains("ADD CONSTRAINT \"ck_age2\" CHECK (age > 0)"));
        assertTrue(sql, sql.contains("DROP CONSTRAINT \"ck_age\";"));
        assertFalse(sql, sql.contains("RENAME CONSTRAINT"));
        assertTrue("ADD 必须在 DROP 之前", indexOf(sqlList, "ADD CONSTRAINT") < indexOf(sqlList, "DROP CONSTRAINT"));
    }

    /**
     * 新增检查：只有一条 ADD，不产生 DROP/RENAME
     */
    @Test
    public void createdCheckOnlyAdds() {
        DamengCheck check = new DamengCheck("ck_new");
        check.setClause("age > 0");
        check.setCreated(true);
        List<String> sqlList = generate(check);
        String sql = String.join("\n", sqlList);

        assertEquals(1, sqlList.size());
        assertTrue(sql, sql.contains("ADD CONSTRAINT \"ck_new\" CHECK (age > 0)"));
        assertFalse(sql, sql.contains("DROP CONSTRAINT"));
        assertFalse(sql, sql.contains("RENAME CONSTRAINT"));
    }

    /**
     * 删除检查：只有一条 DROP
     */
    @Test
    public void deletedCheckOnlyDrops() {
        DamengCheck check = new DamengCheck("ck_old");
        check.setClause("age > 0");
        check.initStatus();
        check.setDeleted(true);
        List<String> sqlList = generate(check);
        String sql = String.join("\n", sqlList);

        assertEquals(1, sqlList.size());
        assertTrue(sql, sql.contains("DROP CONSTRAINT \"ck_old\";"));
        assertFalse(sql, sql.contains("ADD CONSTRAINT"));
        assertFalse(sql, sql.contains("RENAME CONSTRAINT"));
    }

    /**
     * 混合场景：删除 + 新增 + 变更各自独立，变更仍满足 ADD→DROP→RENAME 顺序
     */
    @Test
    public void mixedChecksKeepSafeOrder() {
        DamengCheck deleted = new DamengCheck("ck_del");
        deleted.setClause("age > 0");
        deleted.initStatus();
        deleted.setDeleted(true);

        DamengCheck created = new DamengCheck("ck_new");
        created.setClause("age > 5");
        created.setCreated(true);

        DamengCheck changed = checkWithClause("ck_age", "age > 0", "age > 10");

        List<String> sqlList = generate(List.of(deleted, created, changed));
        String sql = String.join("\n", sqlList);

        assertTrue(sql, sql.contains("DROP CONSTRAINT \"ck_del\";"));
        assertTrue(sql, sql.contains("ADD CONSTRAINT \"ck_new\" CHECK (age > 5)"));
        int addIdx = indexOf(sqlList, "ADD CONSTRAINT \"ck_age__EASYSHELL_VERIFY\"");
        int dropIdx = indexOf(sqlList, "DROP CONSTRAINT \"ck_age\";");
        assertTrue("混合场景中变更检查的 ADD 仍须在 DROP 之前，实际:\n" + sql,
                addIdx >= 0 && dropIdx >= 0 && addIdx < dropIdx);
    }

    private static List<String> generate(DamengCheck check) {
        return generate(List.of(check));
    }

    private static List<String> generate(List<DamengCheck> checks) {
        DamengTable table = new DamengTable();
        table.setSchema("DEMO");
        table.setName("t1");
        DBTableAlertParam<DamengTable> param = new DBTableAlertParam<>(table);
        param.setChecks(DBChecks.of(checks));
        return DBTableAlertSqlGenerator.generateSql(param, DamengTableAlertSqlGenerator.class);
    }

    private static DamengCheck checkWithClause(String name, String originalClause, String newClause) {
        DamengCheck check = new DamengCheck(name);
        check.setClause(originalClause);
        check.initStatus();
        check.setClause(newClause);
        check.setChanged(true);
        return check;
    }

    private static DamengCheck checkRenamed(String originalName, String newName, String clause) {
        DamengCheck check = new DamengCheck(originalName);
        check.setClause(clause);
        check.initStatus();
        check.setName(newName);
        check.setChanged(true);
        return check;
    }

    private static int indexOf(List<String> sqlList, String token) {
        for (int i = 0; i < sqlList.size(); i++) {
            if (sqlList.get(i).contains(token)) {
                return i;
            }
        }
        return -1;
    }
}
