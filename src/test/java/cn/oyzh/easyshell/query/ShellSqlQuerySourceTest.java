package cn.oyzh.easyshell.query;

import cn.oyzh.fx.db.query.DBQuerySource;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class ShellSqlQuerySourceTest {

    @Test
    public void parsesQualifiedSourcesWithCommonQuoteStyles() {
        DBQuerySource postgresql = DBQuerySource.parse(
                "SELECT * FROM \"demo\".\"users\"", null);
        assertEquals("demo", postgresql.schema());
        assertEquals("users", postgresql.name());

        DBQuerySource mysql = DBQuerySource.parse(
                "SELECT * FROM `demo`.`users`", null);
        assertEquals("demo", mysql.schema());
        assertEquals("users", mysql.name());

        DBQuerySource sqlServer = DBQuerySource.parse(
                "SELECT * FROM [demo].[users]", null);
        assertEquals("demo", sqlServer.schema());
        assertEquals("users", sqlServer.name());
    }

    @Test
    public void usesDefaultSchemaForUnqualifiedSource() {
        DBQuerySource source = DBQuerySource.parse(
                "SELECT 'FROM ignored' AS label FROM users WHERE name = 'users'", "demo");

        assertEquals("demo", source.schema());
        assertEquals("users", source.name());
    }

    @Test
    public void ignoresCommentsAndRejectsMultipleSources() {
        DBQuerySource source = DBQuerySource.parse("""
                -- query comment
                SELECT id
                FROM users -- FROM ignored
                WHERE id = 1
                """, "demo");
        assertEquals("users", source.name());

        assertNull(DBQuerySource.parse(
                "SELECT a.id FROM users a JOIN profiles p ON p.id = a.id", null));
        assertNull(DBQuerySource.parse(
                "SELECT a.id FROM users a, profiles p", null));
        assertNull(DBQuerySource.parse(
                "SELECT id FROM (SELECT id FROM users) t", null));
    }

    @Test
    public void keepsSchemaAndNameForThreePartSource() {
        DBQuerySource source = DBQuerySource.parse(
                "SELECT * FROM catalog.schema_name.users", null);

        assertEquals("schema_name", source.schema());
        assertEquals("users", source.name());
    }

    @Test
    public void returnsNullWithoutSource() {
        assertNull(DBQuerySource.parse("SELECT 1", null));
        assertNull(DBQuerySource.parse(null, null));
    }
}
