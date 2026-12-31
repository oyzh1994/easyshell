package cn.oyzh.easyshell.cratedb;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * CrateDB 视图定义解析工具测试。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class CrateDBSqlUtilTest {

    @Test
    public void parseSimpleWildcardView() {
        CrateDBSqlUtil.ViewQuery query = CrateDBSqlUtil.parseSimpleView("SELECT *\nFROM \"complex_types\"\n");
        assertNotNull(query);
        assertNull(query.schema());
        assertEquals("complex_types", query.table());
        assertEquals(List.of("*"), query.projections());
        assertTrue(CrateDBSqlUtil.isWildcardProjection(query.projections().get(0)));
    }

    @Test
    public void parseSimpleProjectionView() {
        String definition = "SELECT\n \"id\" \"vid\"\n, \"name\" || 'x' \"label\"\n, \"score\"\n"
                + "FROM \"doc\".\"__t_vp\"\nWHERE \"id\" > 0\nORDER BY \"id\" ASC\n";
        CrateDBSqlUtil.ViewQuery query = CrateDBSqlUtil.parseSimpleView(definition);
        assertNotNull(query);
        assertEquals("doc", query.schema());
        assertEquals("__t_vp", query.table());
        assertEquals(3, query.projections().size());
        assertEquals("id", CrateDBSqlUtil.projectionSourceColumn(query.projections().get(0)));
        assertNull(CrateDBSqlUtil.projectionSourceColumn(query.projections().get(1)));
        assertEquals("score", CrateDBSqlUtil.projectionSourceColumn(query.projections().get(2)));
    }

    @Test
    public void parseSimpleViewWithTableAlias() {
        CrateDBSqlUtil.ViewQuery query = CrateDBSqlUtil.parseSimpleView(
                "SELECT \"t\".\"id\" AS \"vid\", \"t\".\"name\" \"vname\" FROM \"doc\".\"t\" t WHERE \"t\".\"id\" > 0");
        assertNotNull(query);
        assertEquals("t", query.table());
        assertEquals(2, query.projections().size());
        assertEquals("id", CrateDBSqlUtil.projectionSourceColumn(query.projections().get(0)));
        assertEquals("name", CrateDBSqlUtil.projectionSourceColumn(query.projections().get(1)));
    }

    @Test
    public void rejectComplexViewDefinitions() {
        assertNull(CrateDBSqlUtil.parseSimpleView("SELECT a.id, b.name FROM a JOIN b ON a.id = b.id"));
        assertNull(CrateDBSqlUtil.parseSimpleView("SELECT id FROM a UNION ALL SELECT id FROM b"));
        assertNull(CrateDBSqlUtil.parseSimpleView("SELECT id, count(*) FROM a GROUP BY id"));
        assertNull(CrateDBSqlUtil.parseSimpleView("SELECT DISTINCT id FROM a"));
        assertNull(CrateDBSqlUtil.parseSimpleView("SELECT id FROM a, b"));
        assertNull(CrateDBSqlUtil.parseSimpleView("SELECT id FROM (SELECT id FROM a) x"));
        assertNull(CrateDBSqlUtil.parseSimpleView("WITH x AS (SELECT id FROM a) SELECT id FROM x"));
        assertNull(CrateDBSqlUtil.parseSimpleView("SELECT 1"));
    }

    @Test
    public void resolveProjectionSourceColumn() {
        assertEquals("id", CrateDBSqlUtil.projectionSourceColumn("\"id\""));
        assertEquals("id", CrateDBSqlUtil.projectionSourceColumn("\"id\" AS \"vid\""));
        assertEquals("id", CrateDBSqlUtil.projectionSourceColumn("\"id\" \"vid\""));
        assertEquals("id", CrateDBSqlUtil.projectionSourceColumn("\"t\".\"id\""));
        assertEquals("id", CrateDBSqlUtil.projectionSourceColumn("\"t\".\"id\" AS \"vid\""));
        assertNull(CrateDBSqlUtil.projectionSourceColumn("\"id\" + 1 AS \"next\""));
        assertNull(CrateDBSqlUtil.projectionSourceColumn("count(*)"));
        assertNull(CrateDBSqlUtil.projectionSourceColumn("\"name\" || 'x' \"label\""));
        assertNull(CrateDBSqlUtil.projectionSourceColumn("a + b"));
    }

    @Test
    public void qualifyUnqualifiedRelations() {
        assertEquals("SELECT * FROM \"demo\".\"complex_types\"",
                CrateDBSqlUtil.qualifyRelations("SELECT * FROM \"complex_types\"", "demo"));
        assertEquals("SELECT * FROM \"demo\".a, \"demo\".b JOIN \"other\".c ON a.id = c.id WHERE a.id IN (SELECT id FROM \"demo\".d)",
                CrateDBSqlUtil.qualifyRelations(
                        "SELECT * FROM a, b JOIN \"other\".c ON a.id = c.id WHERE a.id IN (SELECT id FROM d)", "demo"));
        assertEquals("SELECT EXTRACT(YEAR FROM ts) FROM \"demo\".t",
                CrateDBSqlUtil.qualifyRelations("SELECT EXTRACT(YEAR FROM ts) FROM t", "demo"));
        assertEquals("SELECT * FROM (SELECT * FROM \"demo\".t) x",
                CrateDBSqlUtil.qualifyRelations("SELECT * FROM (SELECT * FROM t) x", "demo"));
        String cte = "WITH x AS (SELECT * FROM t) SELECT * FROM x";
        assertEquals(cte, CrateDBSqlUtil.qualifyRelations(cte, "demo"));
    }

    @Test
    public void wildcardProjectionPattern() {
        assertTrue(CrateDBSqlUtil.isWildcardProjection("*"));
        assertTrue(CrateDBSqlUtil.isWildcardProjection("t.*"));
        assertTrue(CrateDBSqlUtil.isWildcardProjection("\"t\".*"));
        assertFalse(CrateDBSqlUtil.isWildcardProjection("id"));
        assertFalse(CrateDBSqlUtil.isWildcardProjection("*, id"));
    }
}
