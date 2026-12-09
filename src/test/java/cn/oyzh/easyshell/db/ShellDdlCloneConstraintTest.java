package cn.oyzh.easyshell.db;

import cn.oyzh.easyshell.dameng.object.DamengCheck;
import cn.oyzh.fx.db.DBDialect;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 克隆表时建表语句内嵌约束的改名与去重测试。
 * <p>
 * 达梦/Oracle 的 GET_DDL 会把 CHECK 连同原始名字内嵌进建表语句，约束名 schema 内唯一，
 * 因此克隆必须把内嵌约束名与对象列表改成同一个克隆后缀，且不再通过 ALTER 重复添加。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class ShellDdlCloneConstraintTest {

    private static final String SUFFIX = "_clone_87e22";

    /**
     * 带引号与不带引号的命名约束都改成同一个后缀
     */
    @Test
    public void renamesNamedConstraintsInCreateDefinition() {
        String ddl = """
                CREATE TABLE "DEMO"."t1_clone" (
                "id" INT IDENTITY(1, 1) NOT NULL,
                "age1" INT,
                NOT CLUSTER PRIMARY KEY("id"),
                CONSTRAINT "check_d8bd5" CHECK(age1 > 1)
                ,CONSTRAINT check_d0d5d CHECK(age1 > 11)) STORAGE(ON "MAIN", CLUSTERBTR) ;
                """;
        String renamed = ShellDdlHelper.renameTableConstraints(ddl, SUFFIX, DBDialect.DAMENG);
        assertTrue("quoted constraint must be renamed",
                renamed.contains("CONSTRAINT \"check_d8bd5" + SUFFIX + "\" CHECK(age1 > 1)"));
        assertTrue("unquoted constraint must be renamed",
                renamed.contains("CONSTRAINT \"check_d0d5d" + SUFFIX + "\" CHECK(age1 > 11)"));
        assertTrue("pk must not be touched", renamed.contains("NOT CLUSTER PRIMARY KEY(\"id\")"));
        assertTrue("table name must not be touched", renamed.contains("\"DEMO\".\"t1_clone\""));
    }

    /**
     * 已内嵌在建表语句里的约束不再通过 ALTER 重复添加；未内嵌的保留
     */
    @Test
    public void filtersConstraintsAlreadyInCreateDefinition() {
        DamengCheck embedded = new DamengCheck("check_d8bd5" + SUFFIX);
        DamengCheck notEmbedded = new DamengCheck("check_only_via_alter" + SUFFIX);
        String ddl = "CREATE TABLE \"t\" (CONSTRAINT \"check_d8bd5" + SUFFIX + "\" CHECK(age1 > 1))";
        List<DamengCheck> result = ShellDdlHelper.filterConstraintsAlreadyInTableSql(
                List.of(embedded, notEmbedded), ddl);
        assertEquals(1, result.size());
        assertEquals("check_only_via_alter" + SUFFIX, result.get(0).getName());
    }

    /**
     * 内嵌约束过滤大小写不敏感，空语句不过滤任何约束
     */
    @Test
    public void filterIsCaseInsensitiveAndBlankSafe() {
        DamengCheck check = new DamengCheck("check_src_1" + SUFFIX);
        String ddl = "CONSTRAINT \"CHECK_SRC_1" + SUFFIX + "\" CHECK(age1 > 1)";
        assertTrue(ShellDdlHelper.filterConstraintsAlreadyInTableSql(List.of(check), ddl).isEmpty());
        assertEquals(1,
                ShellDdlHelper.filterConstraintsAlreadyInTableSql(List.of(check), "").size());
        assertEquals(0,
                ShellDdlHelper.filterConstraintsAlreadyInTableSql(null, ddl).size());
    }

    /**
     * 克隆名称拼接：原名 + 后缀，空名回落为后缀
     */
    @Test
    public void cloneObjectNameAppendsSuffix() {
        assertEquals("check_d8bd5" + SUFFIX, ShellDdlHelper.cloneObjectName("check_d8bd5", SUFFIX));
        assertEquals(SUFFIX, ShellDdlHelper.cloneObjectName("", SUFFIX));
    }
}
