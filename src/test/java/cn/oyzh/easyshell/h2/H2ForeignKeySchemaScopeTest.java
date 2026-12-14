package cn.oyzh.easyshell.h2;

import cn.oyzh.easyshell.h2.object.H2ColumnDefinitionParser;
import cn.oyzh.easyshell.h2.object.H2ForeignKey;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * H2 外键引用模式作用域回归测试。
 *
 * <p>设计页的“引用库/模式”列对 H2 隐藏，但该列实际承载引用表所属模式。
 * 新增外键时必须按当前表所在模式回退，否则引用表下拉只会查连接默认模式；
 * 同时 DDL 必须按显式模式限定引用表，避免跨模式同名表歧义。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class H2ForeignKeySchemaScopeTest {

    /**
     * 未显式写引用模式时回退到外键所属模式。
     */
    @Test
    public void referencedDatabaseFallsBackToOwningSchema() {
        H2ForeignKey foreignKey = new H2ForeignKey("fk_scope");
        foreignKey.setDbName("DEMO");
        assertEquals("DEMO", foreignKey.getReferencedDatabase());
        assertNull("回退不应污染显式模式快照", foreignKey.explicitReferencedSchema());
    }

    /**
     * 显式引用模式必须被保留。
     */
    @Test
    public void referencedDatabaseSetterRetainsExplicitSchema() {
        H2ForeignKey foreignKey = new H2ForeignKey("fk_scope");
        foreignKey.setDbName("DEMO");
        foreignKey.setReferencedDatabase("OTHER");
        assertEquals("OTHER", foreignKey.getReferencedDatabase());
        assertEquals("OTHER", foreignKey.explicitReferencedSchema());
    }

    /**
     * 外键 DDL 按引用模式限定引用表。
     */
    @Test
    public void constraintSqlQualifiesReferencedTable() {
        H2ForeignKey foreignKey = this.foreignKey("DEMO");
        String sql = foreignKey.toConstraintSql();
        assertTrue("外键 DDL 未限定引用模式: " + sql,
                sql.contains("REFERENCES \"DEMO\".\"PARENT\""));
    }

    /**
     * SHOW CREATE 中已写模式的引用表不能被回退覆盖。
     */
    @Test
    public void parserKeepsQualifiedReferencedSchema() {
        String createSql = "CREATE TABLE \"DEMO\".\"CHILD\" (\n"
                + "  \"PARENT_ID\" INTEGER,\n"
                + "  CONSTRAINT \"fk_scope\" FOREIGN KEY (\"PARENT_ID\") "
                + "REFERENCES \"OTHER\".\"PARENT\" (\"ID\")\n"
                + ")";
        List<H2ForeignKey> parsed = H2ColumnDefinitionParser.foreignKeys(createSql);
        assertEquals(1, parsed.size());
        H2ForeignKey foreignKey = parsed.get(0);
        assertEquals("OTHER", foreignKey.explicitReferencedSchema());
        assertEquals("PARENT", foreignKey.getReferencedTable());
        assertTrue("解析后 DDL 丢失引用模式: " + foreignKey.toConstraintSql(),
                foreignKey.toConstraintSql().contains("REFERENCES \"OTHER\".\"PARENT\""));
    }

    /**
     * 未闭合的引号约束名不得让外键正则回溯爆栈。
     */
    @Test
    public void parserDoesNotOverflowOnUnclosedQuotedName() {
        String createSql = "CREATE TABLE \"DEMO\".\"CHILD\" (\n"
                + "  CONSTRAINT \"" + "A".repeat(20000) + "\n"
                + ")";
        List<H2ForeignKey> parsed = H2ColumnDefinitionParser.foreignKeys(createSql);
        assertTrue(parsed.isEmpty());
    }

    private H2ForeignKey foreignKey(String schema) {
        H2ForeignKey foreignKey = new H2ForeignKey("fk_scope");
        foreignKey.setDbName(schema);
        foreignKey.setColumns(List.of("PARENT_ID"));
        foreignKey.setReferencedTable("PARENT");
        foreignKey.setReferencedColumns(List.of("ID"));
        return foreignKey;
    }
}
