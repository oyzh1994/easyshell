package cn.oyzh.easyshell.jdbc;

import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.easyshell.jdbc.object.JdbcColumn;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcValueUtil;
import cn.oyzh.fx.db.column.DBColumn;
import org.junit.Test;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Time;
import java.sql.Timestamp;
import java.nio.charset.StandardCharsets;
import java.sql.Types;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * 通用 JDBC 参数值规整测试。
 * <p>
 * 记录页编辑控件返回文本，插入/更新前必须按字段能力还原为 Java 类型，
 * 否则 PostgreSQL 系会把参数按 character varying 发送并在 numeric 等列报错。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class JdbcValueUtilTest {

    /**
     * 构造字段
     *
     * @param type     类型名
     * @param jdbcType JDBC 类型码
     * @return 字段
     */
    private static DBColumn column(String type, int jdbcType) {
        JdbcColumn column = new JdbcColumn(jdbcType);
        column.setName("c");
        column.setType(type);
        return column;
    }

    /**
     * 整数文本还原为 Long/BigInteger，空白归一为 null，非法文本保留原文。
     */
    @Test
    public void normalizeInteger() {
        DBColumn column = column("BIGINT", Types.BIGINT);
        assertEquals(42L, ShellJdbcValueUtil.normalizeValue(column, "42"));
        assertEquals(-7L, ShellJdbcValueUtil.normalizeValue(column, " -7 "));
        assertEquals(new BigInteger("999999999999999999999999"),
                ShellJdbcValueUtil.normalizeValue(column, "999999999999999999999999"));
        assertNull(ShellJdbcValueUtil.normalizeValue(column, "   "));
        assertEquals("12.5", ShellJdbcValueUtil.normalizeValue(column, "12.5"));
        assertEquals(42L, ShellJdbcValueUtil.normalizeValue(column, 42L));
    }

    /**
     * 小数字符串还原为 BigDecimal，空白归一为 null。
     */
    @Test
    public void normalizeDecimal() {
        DBColumn column = column("NUMERIC", Types.NUMERIC);
        assertEquals(new BigDecimal("12.34"), ShellJdbcValueUtil.normalizeValue(column, "12.34"));
        assertEquals(new BigDecimal("-0.50"), ShellJdbcValueUtil.normalizeValue(column, " -0.50 "));
        assertNull(ShellJdbcValueUtil.normalizeValue(column, ""));
        assertEquals("abc", ShellJdbcValueUtil.normalizeValue(column, "abc"));
    }

    /**
     * 布尔文本还原为 Boolean。
     */
    @Test
    public void normalizeBoolean() {
        DBColumn column = column("BOOLEAN", Types.BOOLEAN);
        assertEquals(Boolean.TRUE, ShellJdbcValueUtil.normalizeValue(column, "true"));
        assertEquals(Boolean.TRUE, ShellJdbcValueUtil.normalizeValue(column, "1"));
        assertEquals(Boolean.TRUE, ShellJdbcValueUtil.normalizeValue(column, " TRUE "));
        assertEquals(Boolean.FALSE, ShellJdbcValueUtil.normalizeValue(column, "false"));
        assertEquals(Boolean.FALSE, ShellJdbcValueUtil.normalizeValue(column, "0"));
        assertNull(ShellJdbcValueUtil.normalizeValue(column, " "));
        assertEquals("maybe", ShellJdbcValueUtil.normalizeValue(column, "maybe"));
    }

    /**
     * 日期/时间/日期时间文本还原为 java.sql 类型。
     */
    @Test
    public void normalizeTemporal() {
        DBColumn date = column("DATE", Types.DATE);
        assertEquals(java.sql.Date.valueOf("2026-12-19"), ShellJdbcValueUtil.normalizeValue(date, "2026-12-19"));
        assertNull(ShellJdbcValueUtil.normalizeValue(date, ""));
        assertEquals("2026/12/19", ShellJdbcValueUtil.normalizeValue(date, "2026/12/19"));

        DBColumn time = column("TIME", Types.TIME);
        assertEquals(Time.valueOf("20:46:05"), ShellJdbcValueUtil.normalizeValue(time, "20:46:05"));
        assertEquals(Time.valueOf("20:46:00"), ShellJdbcValueUtil.normalizeValue(time, "20:46"));
        // 带小数秒的时间不能截断，保留原文交给数据库解析
        assertEquals("20:46:05.123", ShellJdbcValueUtil.normalizeValue(time, "20:46:05.123"));

        DBColumn timestamp = column("TIMESTAMP", Types.TIMESTAMP);
        assertEquals(Timestamp.valueOf("2026-12-19 20:46:05.123"),
                ShellJdbcValueUtil.normalizeValue(timestamp, "2026-12-19 20:46:05.123"));
        assertEquals(Timestamp.valueOf("2026-12-19 20:46:05"),
                ShellJdbcValueUtil.normalizeValue(timestamp, "2026-12-19T20:46:05"));
        assertEquals(Timestamp.valueOf("2026-12-19 00:00:00"),
                ShellJdbcValueUtil.normalizeValue(timestamp, "2026-12-19"));
        assertNull(ShellJdbcValueUtil.normalizeValue(timestamp, " "));
        assertEquals("not-a-time", ShellJdbcValueUtil.normalizeValue(timestamp, "not-a-time"));
    }

    /**
     * 年份列：编辑文本/日期对象/数值统一规整为整数年份，避免 MySQL 报 Data truncated。
     */
    @Test
    public void normalizeYear() {
        DBColumn year = column("YEAR", Types.DATE);
        assertTrue(ShellJdbcValueUtil.isYearColumn(year));
        assertTrue(year.isYearType());
        assertEquals(2026, ShellJdbcValueUtil.normalizeValue(year, "2026"));
        assertEquals(2026, ShellJdbcValueUtil.normalizeValue(year, " 2026 "));
        // 旧展示/日期形式兼容
        assertEquals(2026, ShellJdbcValueUtil.normalizeValue(year, "2026-01-01"));
        assertEquals(1999, ShellJdbcValueUtil.normalizeValue(year, java.sql.Date.valueOf("1999-01-01")));
        assertEquals(2025, ShellJdbcValueUtil.normalizeValue(year, BigInteger.valueOf(2025)));
        assertEquals(2024, ShellJdbcValueUtil.normalizeValue(year, 2024L));
        assertNull(ShellJdbcValueUtil.normalizeValue(year, "  "));
        assertEquals("abc", ShellJdbcValueUtil.normalizeValue(year, "abc"));
        // 无类型码时按类型名也能识别
        JdbcColumn noCode = new JdbcColumn();
        noCode.setType("YEAR");
        assertTrue(ShellJdbcValueUtil.isYearColumn(noCode));
        assertEquals(2030, ShellJdbcValueUtil.normalizeValue(noCode, "2030"));
        // 展示文本只保留年份
        assertEquals("2026", cn.oyzh.easyshell.util.jdbc.ShellJdbcDataUtil
                .formatValue(java.sql.Date.valueOf("2026-01-01"), year));
        assertEquals("2026", cn.oyzh.easyshell.util.jdbc.ShellJdbcDataUtil
                .formatValue("2026-01-01", year));
    }

    /**
     * 钱币类型不能按 numeric/double 绑定，统一转为纯数字文本交由数据库解析。
     */
    @Test
    public void normalizeMoney() {
        DBColumn money = column("MONEY", Types.DOUBLE);
        assertTrue(ShellJdbcValueUtil.isMoneyColumn(money));
        assertTrue(money.supportDigits());
        // 驱动按 double 读取出的数值转纯数字文本
        assertEquals("12.34", ShellJdbcValueUtil.normalizeValue(money, 12.34d));
        assertEquals("10000000", ShellJdbcValueUtil.normalizeValue(money, 1.0E7d));
        // 编辑框文本（含货币符号/千分位也保留原文，由数据库 CAST 解析）
        assertEquals("12.34", ShellJdbcValueUtil.normalizeValue(money, "12.34"));
        assertEquals("$1,234.56", ShellJdbcValueUtil.normalizeValue(money, "$1,234.56"));
        assertNull(ShellJdbcValueUtil.normalizeValue(money, null));

        DBColumn smallMoney = column("SMALLMONEY", Types.DOUBLE);
        assertEquals("5.5", ShellJdbcValueUtil.normalizeValue(smallMoney, 5.5f));
    }

    /**
     * JSON 列：编辑控件返回的 JSONObject/JSONArray 转为 JSON 文本，空白归 null。
     */
    @Test
    public void normalizeJson() {
        DBColumn json = column("JSON", Types.LONGVARCHAR);
        assertTrue(json.supportJson());

        JSONObject object = JSONUtil.parseObject("{\"a\":2,\"b\":\"中文\"}");
        Object normalized = ShellJdbcValueUtil.normalizeValue(json, object);
        assertTrue("JSONObject 应转为文本", normalized instanceof String);
        assertEquals("中文", JSONUtil.parseObject((String) normalized).getString("b"));
        assertEquals(2, JSONUtil.parseObject((String) normalized).getIntValue("a"));

        JSONArray array = JSONUtil.parseArray("[1,2,3]");
        Object normalizedArray = ShellJdbcValueUtil.normalizeValue(json, array);
        assertTrue("JSONArray 应转为文本", normalizedArray instanceof String);
        assertEquals(3, JSONUtil.parseArray((String) normalizedArray).size());

        // 文本原样保留，空白归一为 null（空串不是合法 JSON）
        assertSame("{\"a\":1}", ShellJdbcValueUtil.normalizeValue(json, "{\"a\":1}"));
        assertNull(ShellJdbcValueUtil.normalizeValue(json, "   "));
        // 二进制按 UTF-8 解码为文本
        assertEquals("{\"x\":1}", ShellJdbcValueUtil.normalizeValue(json,
                "{\"x\":1}".getBytes(StandardCharsets.UTF_8)));
        assertNull(ShellJdbcValueUtil.normalizeValue(json, null));
    }

    /**
     * 文本字段保持原文，不把数字/空白字符串误转换。
     */
    @Test
    public void normalizeTextKeepsOriginal() {
        DBColumn varchar = column("VARCHAR", Types.VARCHAR);
        assertSame("12.34", ShellJdbcValueUtil.normalizeValue(varchar, "12.34"));
        assertSame("", ShellJdbcValueUtil.normalizeValue(varchar, ""));
        assertSame("true", ShellJdbcValueUtil.normalizeValue(varchar, "true"));

        DBColumn json = column("JSONB", Types.VARCHAR);
        assertTrue(json.supportJson());
        assertSame("{\"a\":1}", ShellJdbcValueUtil.normalizeValue(json, "{\"a\":1}"));
    }
}
