package cn.oyzh.easyshell.db.record;

import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlDefaultValueUtil;
import cn.oyzh.fx.db.DBDialect;
import org.junit.Test;

import java.math.BigDecimal;
import java.sql.Time;
import java.sql.Timestamp;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * PostgreSQL 默认值归一化契约。
 *
 * <p>pg_get_expr 返回的是完整 SQL 默认表达式，例如 {@code 'NEW'::character varying}。
 * 新建行直接把它填入单元格并绑定参数，会把整段表达式字符串写进 varchar(16) 列，
 * 报 value too long for type character varying(16)。新增行必须剥离类型转换并还原字面量；
 * 函数/表达式/复合类型默认值返回 null，插入时省略该列交由数据库计算。</p>
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class PostgresqlDefaultValueTest {

    /**
     * varchar 默认值：剥离 ::character varying 并还原字面量
     */
    @Test
    public void pgVarcharDefaultIsUnwrapped() {
        assertEquals("NEW", ShellRecordUtil.normalizeNewRecordDefault(
                "'NEW'::character varying", DBDialect.POSTGRESQL));
        assertEquals("O'Brien", ShellPostgresqlDefaultValueUtil.defaultValueData(
                "'O''Brien'::character varying"));
        assertEquals("", ShellPostgresqlDefaultValueUtil.defaultValueData("''::text"));
        assertFalse(ShellPostgresqlDefaultValueUtil.isUnresolvedDefault("''::character varying"));
    }

    /**
     * 数值默认值：剥离类型转换并还原为数值
     */
    @Test
    public void pgNumericDefaultIsUnwrapped() {
        assertEquals(-1L, ShellPostgresqlDefaultValueUtil.defaultValueData("'-1'::integer"));
        assertEquals(12L, ShellPostgresqlDefaultValueUtil.defaultValueData("12"));
        assertEquals(new BigDecimal("1.25"),
                ShellPostgresqlDefaultValueUtil.defaultValueData("1.25"));
        assertEquals(new BigDecimal("12.50"),
                ShellPostgresqlDefaultValueUtil.defaultValueData("'12.50'::numeric(10,2)"));
        assertFalse(ShellPostgresqlDefaultValueUtil.isUnresolvedDefault("'-1'::integer"));
    }

    /**
     * 布尔、日期时间、二进制默认值还原为可绑定类型
     */
    @Test
    public void pgTypedDefaultIsUnwrapped() {
        assertEquals(Boolean.TRUE, ShellPostgresqlDefaultValueUtil.defaultValueData("true"));
        assertEquals(Boolean.FALSE,
                ShellPostgresqlDefaultValueUtil.defaultValueData("'f'::boolean"));
        assertEquals(java.sql.Date.valueOf("2020-01-01"),
                ShellPostgresqlDefaultValueUtil.defaultValueData("'2020-01-01'::date"));
        assertEquals(Timestamp.valueOf("2020-01-01 12:30:00"),
                ShellPostgresqlDefaultValueUtil.defaultValueData(
                        "'2020-01-01 12:30:00'::timestamp without time zone"));
        assertEquals(Time.valueOf("12:30:00"),
                ShellPostgresqlDefaultValueUtil.defaultValueData("'12:30:00'::time without time zone"));
        assertArrayEquals(new byte[]{1, 2},
                (byte[]) ShellPostgresqlDefaultValueUtil.defaultValueData("'\\x0102'::bytea"));
    }

    /**
     * 函数/表达式/复合类型默认值无法安全绑定，返回 null 交由数据库计算
     */
    @Test
    public void pgExpressionDefaultIsUnresolved() {
        assertNull(ShellPostgresqlDefaultValueUtil.defaultValueData("now()"));
        assertNull(ShellPostgresqlDefaultValueUtil.defaultValueData("gen_random_uuid()"));
        assertNull(ShellPostgresqlDefaultValueUtil.defaultValueData(
                "nextval('tmp.t_id_seq'::regclass)"));
        assertNull(ShellPostgresqlDefaultValueUtil.defaultValueData("ARRAY[1, 2]"));
        assertNull(ShellPostgresqlDefaultValueUtil.defaultValueData("'{}'::jsonb"));
        assertNull(ShellPostgresqlDefaultValueUtil.defaultValueData(
                "'00000000-0000-0000-0000-000000000000'::uuid"));
        assertNull(ShellPostgresqlDefaultValueUtil.defaultValueData("'a'::text || 'b'::text"));
        assertNull(ShellPostgresqlDefaultValueUtil.defaultValueData("NULL::character varying"));
        assertTrue(ShellPostgresqlDefaultValueUtil.isUnresolvedDefault("now()"));
        assertTrue(ShellPostgresqlDefaultValueUtil.isUnresolvedDefault("'{}'::jsonb"));
    }

    /**
     * 其它方言行为不受 PostgreSQL 专用解析影响
     */
    @Test
    public void otherDialectsUnaffected() {
        assertEquals("aaa", ShellRecordUtil.normalizeNewRecordDefault("'aaa'", DBDialect.ORACLE));
        assertEquals("abc", ShellRecordUtil.normalizeNewRecordDefault("abc", DBDialect.MYSQL));
    }
}
