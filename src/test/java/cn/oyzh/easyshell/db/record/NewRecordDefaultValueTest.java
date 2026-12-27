package cn.oyzh.easyshell.db.record;

import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerDataUtil;
import cn.oyzh.fx.db.DBDialect;
import org.junit.Test;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 新建数据行默认值归一化契约。
 *
 * <p>达梦/Oracle 等方言的数据字典把字符型默认值回读成带引号的 SQL 字面量（如 {@code 'aaa'}）。
 * 新增行若把这个原文直接填入单元格，INSERT 绑定参数会把引号当数据写进库，真实值变成
 * {@code 'aaa'}。新增行填充必须先按方言去掉成对首尾引号。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class NewRecordDefaultValueTest {

    /**
     * 达梦带引号字符默认值还原为实际值
     */
    @Test
    public void damengQuotedStringIsUnwrapped() {
        assertEquals("aaa",
                ShellRecordUtil.normalizeNewRecordDefault("'aaa'", DBDialect.DAMENG));
    }

    /**
     * Oracle 带引号字符默认值还原为实际值
     */
    @Test
    public void oracleQuotedStringIsUnwrapped() {
        assertEquals("aaa",
                ShellRecordUtil.normalizeNewRecordDefault("'aaa'", DBDialect.ORACLE));
    }

    /**
     * 数字默认值不受影响
     */
    @Test
    public void numericDefaultIsUntouched() {
        assertEquals(12,
                ShellRecordUtil.normalizeNewRecordDefault(12, DBDialect.DAMENG));
        assertEquals("12",
                ShellRecordUtil.normalizeNewRecordDefault("12", DBDialect.DAMENG));
    }

    /**
     * 函数/关键字默认值（无引号）不受影响
     */
    @Test
    public void functionDefaultIsUntouched() {
        assertEquals("CURRENT_TIMESTAMP",
                ShellRecordUtil.normalizeNewRecordDefault("CURRENT_TIMESTAMP", DBDialect.DAMENG));
    }

    /**
     * 普通字符串（无成对引号）不被误伤
     */
    @Test
    public void plainStringIsUntouched() {
        assertEquals("abc",
                ShellRecordUtil.normalizeNewRecordDefault("abc", DBDialect.MYSQL));
    }

    /**
     * 空值保持为空
     */
    @Test
    public void nullDefaultRemainsNull() {
        assertNull(ShellRecordUtil.normalizeNewRecordDefault(null, DBDialect.DAMENG));
    }

    /**
     * 空字符串字面量还原为空串而非 null
     */
    @Test
    public void emptyStringLiteralBecomesEmptyString() {
        assertEquals("",
                ShellRecordUtil.normalizeNewRecordDefault("''", DBDialect.DAMENG));
    }

    /**
     * SQL Server 数值默认值从完整定义还原为可绑定数值
     */
    @Test
    public void sqlServerNumericDefaultIsUnwrapped() {
        assertEquals(0L, ShellRecordUtil.normalizeNewRecordDefault("((0))", DBDialect.SQLSERVER));
        assertEquals(-3L, ShellRecordUtil.normalizeNewRecordDefault("((-3))", DBDialect.SQLSERVER));
        assertEquals(new BigDecimal("12.50"),
                ShellRecordUtil.normalizeNewRecordDefault("((12.50))", DBDialect.SQLSERVER));
    }

    /**
     * SQL Server 字符串默认值去掉 N 前缀与引号
     */
    @Test
    public void sqlServerStringDefaultIsUnwrapped() {
        assertEquals("NEW",
                ShellRecordUtil.normalizeNewRecordDefault("(N'NEW')", DBDialect.SQLSERVER));
        assertEquals("abc'def",
                ShellRecordUtil.normalizeNewRecordDefault("(N'abc''def')", DBDialect.SQLSERVER));
        assertEquals("",
                ShellRecordUtil.normalizeNewRecordDefault("('')", DBDialect.SQLSERVER));
    }

    /**
     * SQL Server 函数/表达式默认值无法客户端求值，返回 null 交由数据库计算
     */
    @Test
    public void sqlServerExpressionDefaultIsUnresolved() {
        assertNull(ShellRecordUtil.normalizeNewRecordDefault("(SYSUTCDATETIME())", DBDialect.SQLSERVER));
        assertNull(ShellRecordUtil.normalizeNewRecordDefault("(getdate())", DBDialect.SQLSERVER));
        assertNull(ShellRecordUtil.normalizeNewRecordDefault(
                "(NEXT VALUE FOR [dbo].[SEQ_OBJECT])", DBDialect.SQLSERVER));
        assertNull(ShellRecordUtil.normalizeNewRecordDefault("(NULL)", DBDialect.SQLSERVER));
        assertTrue(ShellSqlServerDataUtil.isUnresolvedDefault("(SYSUTCDATETIME())"));
        assertFalse(ShellSqlServerDataUtil.isUnresolvedDefault("((0))"));
    }

    /**
     * SQL Server 二进制默认值还原为字节数组
     */
    @Test
    public void sqlServerBinaryDefaultIsUnwrapped() {
        assertArrayEquals(new byte[]{1, 2},
                (byte[]) ShellRecordUtil.normalizeNewRecordDefault("(0x0102)", DBDialect.SQLSERVER));
    }

    /**
     * 新增行逻辑确实调用了归一化（源码级断言，剔除注释）
     */
    @Test
    public void addRecordUsesNormalization() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/tabs/db/record/ShellDBRecordTabController.java"));
        String stripped = source.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("(?m)//.*$", "");
        assertTrue(stripped, stripped.contains("ShellRecordUtil.normalizeNewRecordDefault("));
        assertFalse(stripped, stripped.contains("Object value = column.supportDefaultValue() ? column.getDefaultValue()"));
    }
}
