package cn.oyzh.easyshell.db2;

import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.sql.DBDb2Pagination;
import cn.oyzh.fx.db.util.DBDataUtil;
import cn.oyzh.fx.db.util.DBUtil;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * DB2 方言基础能力测试
 * <p>
 * 覆盖标识符引用、字面量转义、二进制字面量与分页语法。
 *
 * @since 2026-11-29
 *
 * @author oyzh
 */
public class Db2DialectBasicsTest {

    /**
     * DB2 使用双引号引用标识符
     */
    @Test
    public void testQuoteIdentifier() {
        assertEquals("\"DEMO\"", DBUtil.wrap("DEMO", DBDialect.DB2));
        assertEquals("\"DEMO\".\"EMP\"", DBUtil.wrap("DEMO", "EMP", DBDialect.DB2));
        // 内嵌双引号需要双写转义
        assertEquals("\"A\"\"B\"", DBUtil.wrap("A\"B", DBDialect.DB2));
    }

    /**
     * DB2 字符串字面量使用单引号，单引号双写
     */
    @Test
    public void testEscapeQuotes() {
        // escapeQuotes 只做内部单引号转义，不负责包裹引号
        assertEquals("O''Brien", DBDataUtil.escapeQuotes("O'Brien", DBDialect.DB2));
        assertEquals("abc", DBDataUtil.escapeQuotes("abc", DBDialect.DB2));
        // 完整字面量由 wrapData 完成
        assertEquals("'O''Brien'", DBUtil.wrapData("O'Brien", DBDialect.DB2));
    }

    /**
     * DB2 二进制字面量使用 X'...'，不使用 MySQL 的 0x 前缀
     */
    @Test
    public void testBinaryLiteral() {
        // 需要先注册 DB2 的字段类型定义，BLOB 才具备二进制能力
        ShellDb2ColumnUtil.init();
        Db2Column column = new Db2Column("DATA");
        column.setType("BLOB");
        Object literal = DBDataUtil.parameterizedForSql(column,
                new byte[]{0x0A, 0x0B, (byte) 0xFF}, DBDialect.DB2);
        assertTrue("二进制字面量应为 X'..' 形式，实际：" + literal, literal.toString().startsWith("X'"));
        assertTrue(literal.toString().endsWith("'"));
        assertFalse("DB2 不使用 0x 前缀", literal.toString().startsWith("0x"));
        assertTrue(literal.toString(), literal.toString().contains("0A0BFF"));
    }

    /**
     * DB2 9.7 及以上版本支持 OFFSET n ROWS FETCH NEXT m ROWS ONLY
     */
    @Test
    public void testOffsetFetchPagination() {
        assertTrue(DBDb2Pagination.supportsOffsetFetch("DB2/LINUXX8664 SQL110509"));
        assertTrue(DBDb2Pagination.supportsOffsetFetch(null));
        assertFalse(DBDb2Pagination.supportsOffsetFetch("DB2 v9.5.0"));

        String sql = DBDb2Pagination.paginate("SELECT * FROM DEMO.EMP ORDER BY EMP_ID", 20, 10,
                "DB2/LINUXX8664 SQL110509");
        assertTrue(sql, sql.contains("OFFSET 20 ROWS"));
        assertTrue(sql, sql.contains("FETCH NEXT 10 ROWS ONLY"));
    }

    /**
     * 旧版本回退到 ROW_NUMBER 包装
     */
    @Test
    public void testRowNumberFallback() {
        String sql = DBDb2Pagination.paginate("SELECT * FROM DEMO.EMP", 10, 5, "DB2 v9.5.0");
        assertTrue(sql, sql.contains("\"EASYSHELL_ROW_NUMBER\""));
        assertTrue(sql, sql.contains("> 10"));
        assertTrue(sql, sql.contains("<= 15"));
    }

    /**
     * 分页参数化：返回带两个绑定参数的SQL
     */
    @Test
    public void testParameterizedPagination() {
        String sql = DBDb2Pagination.paginateWithParameters(
                "SELECT * FROM DEMO.EMP ORDER BY EMP_ID", "DB2/LINUXX8664 SQL110509");
        assertTrue(sql, sql.contains("OFFSET ? ROWS"));
        assertTrue(sql, sql.contains("FETCH NEXT ? ROWS ONLY"));

        Object[] values = DBDb2Pagination.parameterValues(20, 10);
        assertEquals(2, values.length);
        assertEquals(20L, values[0]);
        assertEquals(10L, values[1]);

        Object[] fallback = DBDb2Pagination.fallbackParameterValues(20, 10);
        assertEquals(2, fallback.length);
    }
}
