package cn.oyzh.easyshell.hive;

import cn.oyzh.easyshell.util.hive.ShellHiveViewUtil;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Hive 视图解析工具测试。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellHiveViewUtilTest {

    @Test
    public void parseWildcardView() {
        ShellHiveViewUtil.ViewQuery query = ShellHiveViewUtil.parseSimpleView("SELECT * FROM p9");
        assertNotNull(query);
        assertNull(query.database());
        assertEquals("p9", query.table());
        assertEquals(List.of("*"), query.projections());
        assertTrue(ShellHiveViewUtil.isWildcardProjection(query.projections().get(0)));
    }

    @Test
    public void parseExpandedProjectionView() {
        ShellHiveViewUtil.ViewQuery query = ShellHiveViewUtil.parseSimpleView(
                "SELECT `p9`.`a`, `p9`.`b` FROM `default`.`p9`");
        assertNotNull(query);
        assertEquals("default", query.database());
        assertEquals("p9", query.table());
        assertEquals(2, query.projections().size());
        assertEquals("a", ShellHiveViewUtil.projectionSourceColumn(query.projections().get(0)));
        assertEquals("b", ShellHiveViewUtil.projectionSourceColumn(query.projections().get(1)));
        assertFalse(ShellHiveViewUtil.isWildcardProjection(query.projections().get(0)));
    }

    @Test
    public void parseAliasAndFilterView() {
        ShellHiveViewUtil.ViewQuery query = ShellHiveViewUtil.parseSimpleView(
                "SELECT a AS x, b y FROM default.p9 WHERE a > 0 ORDER BY b LIMIT 5;");
        assertNotNull(query);
        assertEquals("default", query.database());
        assertEquals("p9", query.table());
        assertEquals(2, query.projections().size());
        assertEquals("a", ShellHiveViewUtil.projectionSourceColumn(query.projections().get(0)));
        assertEquals("b", ShellHiveViewUtil.projectionSourceColumn(query.projections().get(1)));
    }

    @Test
    public void parseTableAliasWildcardView() {
        ShellHiveViewUtil.ViewQuery query = ShellHiveViewUtil.parseSimpleView(
                "SELECT p.* FROM default.p9 AS p WHERE p.a IS NOT NULL");
        assertNotNull(query);
        assertEquals("default", query.database());
        assertEquals("p9", query.table());
        assertTrue(ShellHiveViewUtil.isWildcardProjection(query.projections().get(0)));
    }

    @Test
    public void parseCreateViewHeader() {
        ShellHiveViewUtil.ViewQuery query = ShellHiveViewUtil.parseSimpleView(
                "CREATE VIEW `default`.`v1` AS SELECT `a` FROM `default`.`p9`");
        assertNotNull(query);
        assertEquals("default", query.database());
        assertEquals("p9", query.table());
        assertEquals("a", ShellHiveViewUtil.projectionSourceColumn(query.projections().get(0)));
    }

    @Test
    public void parseQuotedKeywordColumn() {
        ShellHiveViewUtil.ViewQuery query = ShellHiveViewUtil.parseSimpleView(
                "SELECT `group` FROM `default`.`t` -- tail comment");
        assertNotNull(query);
        assertEquals("t", query.table());
        assertEquals("group", ShellHiveViewUtil.projectionSourceColumn(query.projections().get(0)));
    }

    @Test
    public void rejectComplexViews() {
        assertNull(ShellHiveViewUtil.parseSimpleView(
                "SELECT a.id, b.name FROM t1 a JOIN t2 b ON a.id = b.id"));
        assertNull(ShellHiveViewUtil.parseSimpleView(
                "SELECT id, count(*) AS total FROM t GROUP BY id"));
        assertNull(ShellHiveViewUtil.parseSimpleView("SELECT DISTINCT a FROM t"));
        assertNull(ShellHiveViewUtil.parseSimpleView("SELECT a FROM t WHERE a IN (SELECT x FROM u)"));
        assertNull(ShellHiveViewUtil.parseSimpleView("SELECT a FROM t1, t2"));
        assertNull(ShellHiveViewUtil.parseSimpleView("SELECT a FROM t; SELECT b FROM t"));
        assertNull(ShellHiveViewUtil.parseSimpleView("SELECT a FROM t LATERAL VIEW explode(arr) v AS x"));
        assertNull(ShellHiveViewUtil.parseSimpleView("SELECT a FROM t UNION ALL SELECT b FROM u"));
    }

    @Test
    public void rejectExpressionProjection() {
        ShellHiveViewUtil.ViewQuery query = ShellHiveViewUtil.parseSimpleView(
                "SELECT a + 1 AS x, b FROM t");
        assertNotNull(query);
        assertNull(ShellHiveViewUtil.projectionSourceColumn(query.projections().get(0)));
        assertEquals("b", ShellHiveViewUtil.projectionSourceColumn(query.projections().get(1)));
        assertNull(ShellHiveViewUtil.projectionSourceColumn("count(*)"));
        assertNull(ShellHiveViewUtil.projectionSourceColumn("'literal' AS x"));
    }
}
