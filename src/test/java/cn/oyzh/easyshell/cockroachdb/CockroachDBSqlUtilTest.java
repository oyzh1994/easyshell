package cn.oyzh.easyshell.cockroachdb;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * CockroachDB 视图定义解析工具测试。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBSqlUtilTest {

    @Test
    public void parseSimpleWildcardView() {
        CockroachDBSqlUtil.ViewQuery query = CockroachDBSqlUtil.parseSimpleView("SELECT * FROM \"complex_types\"");
        assertNotNull(query);
        assertNull(query.schema());
        assertEquals("complex_types", query.table());
        assertEquals(List.of("*"), query.projections());
        assertTrue(CockroachDBSqlUtil.isWildcardProjection(query.projections().get(0)));
    }

    @Test
    public void parseCockroachDBViewDefinition() {
        String definition = "SELECT id, code, name, status, amount, doubled, parent_id, created_at "
                + "FROM defaultdb.demo.t_item WHERE status != 'CLOSED'";
        CockroachDBSqlUtil.ViewQuery query = CockroachDBSqlUtil.parseSimpleView(definition);
        assertNotNull(query);
        assertEquals("demo", query.schema());
        assertEquals("t_item", query.table());
        assertEquals(8, query.projections().size());
        assertEquals("id", CockroachDBSqlUtil.projectionSourceColumn(query.projections().get(0)));
        assertEquals("code", CockroachDBSqlUtil.projectionSourceColumn("code AS c_code"));
    }

    @Test
    public void parseCockroachDBQualifiedProjectionView() {
        String definition = "SELECT demo.complex_types.id, demo.complex_types.c_smallint, "
                + "demo.complex_types.c_integer, demo.complex_types.c_generated "
                + "FROM defaultdb.demo.complex_types";
        CockroachDBSqlUtil.ViewQuery query = CockroachDBSqlUtil.parseSimpleView(definition);
        assertNotNull(query);
        assertEquals("demo", query.schema());
        assertEquals("complex_types", query.table());
        assertEquals(4, query.projections().size());
        assertEquals("id", CockroachDBSqlUtil.projectionSourceColumn(query.projections().get(0)));
        assertEquals("c_generated", CockroachDBSqlUtil.projectionSourceColumn(query.projections().get(3)));
    }

    @Test
    public void parseSimpleViewWithTableAliasAndQuotedNames() {
        CockroachDBSqlUtil.ViewQuery query = CockroachDBSqlUtil.parseSimpleView(
                "SELECT \"t\".\"id\" AS \"vid\", \"t\".\"name\" \"vname\" "
                        + "FROM \"doc\".\"t\" AS \"t\" WHERE \"t\".\"id\" > 0");
        assertNotNull(query);
        assertEquals("doc", query.schema());
        assertEquals("t", query.table());
        assertEquals(2, query.projections().size());
        assertEquals("id", CockroachDBSqlUtil.projectionSourceColumn(query.projections().get(0)));
        assertEquals("name", CockroachDBSqlUtil.projectionSourceColumn(query.projections().get(1)));
    }

    @Test
    public void resolveProjectionSourceColumn() {
        assertEquals("id", CockroachDBSqlUtil.projectionSourceColumn("\"id\""));
        assertEquals("id", CockroachDBSqlUtil.projectionSourceColumn("\"id\" AS \"vid\""));
        assertEquals("id", CockroachDBSqlUtil.projectionSourceColumn("\"t\".\"id\" AS \"vid\""));
        assertEquals("c_smallint", CockroachDBSqlUtil.projectionSourceColumn("demo.complex_types.c_smallint"));
        assertNull(CockroachDBSqlUtil.projectionSourceColumn("\"id\" + 1 AS \"next\""));
        assertNull(CockroachDBSqlUtil.projectionSourceColumn("count(*)"));
        assertNull(CockroachDBSqlUtil.projectionSourceColumn("\"name\" || 'x' \"label\""));
    }

    @Test
    public void rejectComplexViewDefinitions() {
        assertNull(CockroachDBSqlUtil.parseSimpleView("SELECT a.id, b.name FROM a JOIN b ON a.id = b.id"));
        assertNull(CockroachDBSqlUtil.parseSimpleView("SELECT id FROM a UNION ALL SELECT id FROM b"));
        assertNull(CockroachDBSqlUtil.parseSimpleView("SELECT id, count(*) FROM a GROUP BY id"));
        assertNull(CockroachDBSqlUtil.parseSimpleView("SELECT DISTINCT id FROM a"));
        assertNull(CockroachDBSqlUtil.parseSimpleView("SELECT id FROM a, b"));
        assertNull(CockroachDBSqlUtil.parseSimpleView("SELECT id FROM (SELECT id FROM a) x"));
        assertNull(CockroachDBSqlUtil.parseSimpleView("WITH x AS (SELECT id FROM a) SELECT id FROM x"));
        assertNull(CockroachDBSqlUtil.parseSimpleView("SELECT 1"));
    }

    @Test
    public void wildcardProjectionPattern() {
        assertTrue(CockroachDBSqlUtil.isWildcardProjection("*"));
        assertTrue(CockroachDBSqlUtil.isWildcardProjection("t.*"));
        assertTrue(CockroachDBSqlUtil.isWildcardProjection("\"t\".*"));
        assertFalse(CockroachDBSqlUtil.isWildcardProjection("id"));
        assertFalse(CockroachDBSqlUtil.isWildcardProjection("*, id"));
    }
}
