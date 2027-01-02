package cn.oyzh.easyshell.trino;

import cn.oyzh.easyshell.util.trino.ShellTrinoViewUtil;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Trino 视图解析工具测试。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellTrinoViewUtilTest {

    @Test
    public void parseWildcardView() {
        ShellTrinoViewUtil.ViewQuery query = ShellTrinoViewUtil.parseSimpleView("SELECT * FROM p9");
        assertNotNull(query);
        assertNull(query.catalog());
        assertNull(query.schema());
        assertEquals("p9", query.table());
        assertEquals(List.of("*"), query.projections());
        assertTrue(ShellTrinoViewUtil.isWildcardProjection(query.projections().get(0)));
    }

    @Test
    public void parseExpandedProjectionView() {
        ShellTrinoViewUtil.ViewQuery query = ShellTrinoViewUtil.parseSimpleView(
                "SELECT \"t\".\"a\", \"t\".\"b\" FROM \"memory\".\"default\".\"t\"");
        assertNotNull(query);
        assertEquals("memory", query.catalog());
        assertEquals("default", query.schema());
        assertEquals("t", query.table());
        assertEquals(2, query.projections().size());
        assertEquals("a", ShellTrinoViewUtil.projectionSourceColumn(query.projections().get(0)));
        assertEquals("b", ShellTrinoViewUtil.projectionSourceColumn(query.projections().get(1)));
        assertFalse(ShellTrinoViewUtil.isWildcardProjection(query.projections().get(0)));
    }

    @Test
    public void parseAliasAndFilterView() {
        ShellTrinoViewUtil.ViewQuery query = ShellTrinoViewUtil.parseSimpleView(
                "SELECT a AS x, b y FROM default.p9 WHERE a > 0 ORDER BY b LIMIT 5;");
        assertNotNull(query);
        assertEquals("default", query.schema());
        assertEquals("p9", query.table());
        assertEquals(2, query.projections().size());
        assertEquals("a", ShellTrinoViewUtil.projectionSourceColumn(query.projections().get(0)));
        assertEquals("b", ShellTrinoViewUtil.projectionSourceColumn(query.projections().get(1)));
    }

    @Test
    public void parseTableAliasWildcardView() {
        ShellTrinoViewUtil.ViewQuery query = ShellTrinoViewUtil.parseSimpleView(
                "SELECT p.* FROM \"memory\".\"default\".\"p9\" AS p WHERE p.a IS NOT NULL");
        assertNotNull(query);
        assertEquals("memory", query.catalog());
        assertEquals("default", query.schema());
        assertEquals("p9", query.table());
        assertTrue(ShellTrinoViewUtil.isWildcardProjection(query.projections().get(0)));
    }

    @Test
    public void parseCreateViewHeader() {
        ShellTrinoViewUtil.ViewQuery query = ShellTrinoViewUtil.parseSimpleView(
                "CREATE VIEW \"memory\".\"default\".\"v1\" SECURITY DEFINER AS SELECT \"a\" FROM \"memory\".\"default\".\"p9\"");
        assertNotNull(query);
        assertEquals("memory", query.catalog());
        assertEquals("default", query.schema());
        assertEquals("p9", query.table());
        assertEquals("a", ShellTrinoViewUtil.projectionSourceColumn(query.projections().get(0)));
    }

    @Test
    public void parseQuotedKeywordColumn() {
        ShellTrinoViewUtil.ViewQuery query = ShellTrinoViewUtil.parseSimpleView(
                "SELECT \"group\" FROM \"memory\".\"default\".\"t\" -- tail comment");
        assertNotNull(query);
        assertEquals("t", query.table());
        assertEquals("group", ShellTrinoViewUtil.projectionSourceColumn(query.projections().get(0)));
    }

    @Test
    public void rejectComplexViews() {
        assertNull(ShellTrinoViewUtil.parseSimpleView(
                "SELECT a.id, b.name FROM t1 a JOIN t2 b ON a.id = b.id"));
        assertNull(ShellTrinoViewUtil.parseSimpleView(
                "SELECT id, count(*) AS total FROM t GROUP BY id"));
        assertNull(ShellTrinoViewUtil.parseSimpleView("SELECT DISTINCT a FROM t"));
        assertNull(ShellTrinoViewUtil.parseSimpleView("SELECT a FROM t WHERE a IN (SELECT x FROM u)"));
        assertNull(ShellTrinoViewUtil.parseSimpleView("SELECT a FROM t1, t2"));
        assertNull(ShellTrinoViewUtil.parseSimpleView("SELECT a FROM t; SELECT b FROM t"));
        assertNull(ShellTrinoViewUtil.parseSimpleView("SELECT a FROM t UNION ALL SELECT b FROM u"));
        assertNull(ShellTrinoViewUtil.parseSimpleView("SELECT a FROM t JOIN u ON t.id = u.id"));
    }

    @Test
    public void parseStringsWithSingleQuoteEscapes() {
        ShellTrinoViewUtil.ViewQuery query = ShellTrinoViewUtil.parseSimpleView(
                "SELECT a AS x, 'it''s; FROM t' AS y FROM \"memory\".\"default\".\"t\" WHERE a <> 'q''q'");
        assertNotNull(query);
        assertEquals("memory", query.catalog());
        assertEquals("default", query.schema());
        assertEquals("t", query.table());
        assertEquals("a", ShellTrinoViewUtil.projectionSourceColumn(query.projections().get(0)));
        assertNull(ShellTrinoViewUtil.projectionSourceColumn(query.projections().get(1)));
    }

    @Test
    public void rejectExpressionProjection() {
        ShellTrinoViewUtil.ViewQuery query = ShellTrinoViewUtil.parseSimpleView(
                "SELECT a + 1 AS x, b FROM t");
        assertNotNull(query);
        assertNull(ShellTrinoViewUtil.projectionSourceColumn(query.projections().get(0)));
        assertEquals("b", ShellTrinoViewUtil.projectionSourceColumn(query.projections().get(1)));
        assertNull(ShellTrinoViewUtil.projectionSourceColumn("count(*)"));
        assertNull(ShellTrinoViewUtil.projectionSourceColumn("'literal' AS x"));
    }
}
