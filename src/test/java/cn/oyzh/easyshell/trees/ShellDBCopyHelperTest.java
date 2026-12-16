package cn.oyzh.easyshell.trees;

import cn.oyzh.easyshell.util.db.ShellDBCopyHelper;
import cn.oyzh.fx.db.DBDialect;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * 数据库树节点复制限定名称构建测试。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellDBCopyHelperTest {

    @Test
    public void qualifiedNameWrapsSegmentsByDialect() {
        assertEquals("`db`.`tbl`.`col`",
                ShellDBCopyHelper.qualifiedName(DBDialect.MYSQL, "db", null, "tbl", "col"));
        assertEquals("\"db\".\"public\".\"tbl\".\"col\"",
                ShellDBCopyHelper.qualifiedName(DBDialect.POSTGRESQL, "db", "public", "tbl", "col"));
        assertEquals("[db].[dbo].[tbl].[col]",
                ShellDBCopyHelper.qualifiedName(DBDialect.SQLSERVER, "db", "dbo", "tbl", "col"));
        assertEquals("\"PUBLIC\".\"TBL\"",
                ShellDBCopyHelper.qualifiedName(DBDialect.H2, null, "PUBLIC", "TBL"));
        assertEquals("\"LEDGER\".\"T_A\"",
                ShellDBCopyHelper.qualifiedName(DBDialect.ORACLE, "LEDGER", " ", null, "T_A"));
    }

    @Test
    public void qualifiedNameEscapesQuoteCharacters() {
        assertEquals("`a``b`", ShellDBCopyHelper.qualifiedName(DBDialect.MYSQL, "a`b"));
        assertEquals("\"a\"\"b\"", ShellDBCopyHelper.qualifiedName(DBDialect.POSTGRESQL, "a\"b"));
        assertEquals("[a]]b]", ShellDBCopyHelper.qualifiedName(DBDialect.SQLSERVER, "a]b"));
    }

    @Test
    public void qualifiedNameIgnoresBlankSegments() {
        assertEquals("", ShellDBCopyHelper.qualifiedName(DBDialect.MYSQL));
        assertEquals("", ShellDBCopyHelper.qualifiedName(DBDialect.MYSQL, null, "", "  "));
    }
}
