package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlUtil;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

/**
 * PostgresqlInsertBatchSqlTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-12
 */
public class PostgresqlInsertBatchSqlTest {

    /**
     * 执行parsesQualified插入目标处理
     */
    @Test
    public void parsesQualifiedInsertTarget() {
        assertArrayEquals(new String[]{"demo4", "t2"},
                ShellPostgresqlUtil.parseInsertTarget(
                        "INSERT INTO \"demo4\".\"t2\" (\"id\", \"name\") VALUES (5, 'a3')"));
    }

    /**
     * 执行addsOverridingSystem值Before值列表处理
     */
    @Test
    public void addsOverridingSystemValueBeforeValues() {
        assertEquals(
                "INSERT INTO \"demo4\".\"t2\" (\"id\", \"name\") OVERRIDING SYSTEM VALUE VALUES (5, 'a3')",
                ShellPostgresqlUtil.addOverridingSystemValue(
                        "INSERT INTO \"demo4\".\"t2\" (\"id\", \"name\") VALUES (5, 'a3')"));
    }

    /**
     * 执行keepsExistingOverrideClause处理
     */
    @Test
    public void keepsExistingOverrideClause() {
        String sql = "INSERT INTO t2 (id) OVERRIDING SYSTEM VALUE VALUES (5)";
        assertEquals(sql, ShellPostgresqlUtil.addOverridingSystemValue(sql));
    }

    /**
     * 执行keeps默认值值列表插入处理
     */
    @Test
    public void keepsDefaultValuesInsert() {
        String sql = "INSERT INTO t2 DEFAULT VALUES";
        assertEquals(sql, ShellPostgresqlUtil.addOverridingSystemValue(sql));
    }
}
