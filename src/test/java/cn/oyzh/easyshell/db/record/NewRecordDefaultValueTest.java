package cn.oyzh.easyshell.db.record;

import cn.oyzh.fx.db.DBDialect;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;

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
