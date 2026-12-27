package cn.oyzh.easyshell.jdbc;

import cn.oyzh.easyshell.jdbc.object.JdbcColumn;
import cn.oyzh.easyshell.jdbc.object.JdbcRecord;
import cn.oyzh.easyshell.jdbc.object.JdbcRecordPrimaryKey;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcDefaultValueUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.record.DBRecordData;
import org.junit.Test;

import java.sql.Types;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 通用 JDBC 记录默认值处理测试。
 * <p>
 * 覆盖序列默认值表达式解析、主键表达式占位值归一以及 INSERT 跳过未求值默认值表达式。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class JdbcRecordDefaultTest {

    /**
     * 构造字段
     *
     * @param name      字段名
     * @param type      类型名
     * @param jdbcType  JDBC 类型码
     * @param primaryKey 是否主键
     * @return 字段
     */
    private static JdbcColumn column(String name, String type, int jdbcType, boolean primaryKey) {
        JdbcColumn column = new JdbcColumn(jdbcType);
        column.setName(name);
        column.setType(type);
        column.setPrimaryKey(primaryKey);
        return column;
    }

    /**
     * 序列默认值表达式参数解析
     */
    @Test
    public void nextvalArgumentIsParsed() {
        assertTrue(ShellJdbcDefaultValueUtil.isNextval("nextval('seq_demo'::regclass)"));
        assertEquals("'seq_demo'::regclass",
                ShellJdbcDefaultValueUtil.nextvalArgument("nextval('seq_demo'::regclass)"));
        assertEquals("'demo.seq_demo'",
                ShellJdbcDefaultValueUtil.nextvalArgument("nextval('demo.seq_demo')"));
        assertEquals("'seq_demo'::regclass",
                ShellJdbcDefaultValueUtil.nextvalArgument("(nextval('seq_demo'::regclass))"));
        assertEquals("('seq_demo'::text)::regclass",
                ShellJdbcDefaultValueUtil.nextvalArgument("NEXTVAL (('seq_demo'::text)::regclass)"));
        assertFalse(ShellJdbcDefaultValueUtil.isNextval("CURRENT_TIMESTAMP"));
        assertFalse(ShellJdbcDefaultValueUtil.isNextval("0"));
        assertFalse(ShellJdbcDefaultValueUtil.isNextval("nextval()"));
        assertNull(ShellJdbcDefaultValueUtil.nextvalArgument(null));
    }

    /**
     * 主键单元格中的默认值表达式占位文本不能当成真实主键值
     */
    @Test
    public void primaryKeyDefaultExpressionIsNotAKeyValue() {
        JdbcColumn id = column("id", "BIGINT", Types.BIGINT, true);
        id.setAutoIncrement(true);
        id.setDefaultValue("nextval('seq_demo'::regclass)");
        JdbcRecord record = new JdbcRecord(List.<DBColumn>of(id));
        record.putValue(id, "nextval('seq_demo'::regclass)");

        JdbcRecordPrimaryKey key = new JdbcRecordPrimaryKey();
        key.init(id, record);
        assertNull("表达式占位文本不应成为主键值", key.getData());
        assertNull(key.data());
        assertTrue("序列默认值主键应回读生成值", key.shouldReturnData());
    }

    /**
     * 驱动未标记自增时，序列默认值主键同样应回读生成值
     */
    @Test
    public void sequenceDefaultPrimaryKeyReturnsDataEvenWithoutAutoIncrement() {
        JdbcColumn id = column("id", "BIGINT", Types.BIGINT, true);
        id.setAutoIncrement(false);
        id.setDefaultValue("nextval('demo.seq_demo')");
        JdbcRecord record = new JdbcRecord(List.<DBColumn>of(id));
        record.putValue(id, "nextval('demo.seq_demo')");

        JdbcRecordPrimaryKey key = new JdbcRecordPrimaryKey();
        key.init(id, record);
        assertNull(key.getData());
        assertTrue(key.shouldReturnData());
    }

    /**
     * 用户显式填写的主键值保持不变，不应触发生成值回读
     */
    @Test
    public void explicitPrimaryKeyValueIsKept() {
        JdbcColumn id = column("id", "BIGINT", Types.BIGINT, true);
        id.setAutoIncrement(true);
        id.setDefaultValue("nextval('seq_demo'::regclass)");
        JdbcRecord record = new JdbcRecord(List.<DBColumn>of(id));
        record.putValue(id, 42L);

        JdbcRecordPrimaryKey key = new JdbcRecordPrimaryKey();
        key.init(id, record);
        assertEquals(42L, key.getData());
        assertFalse(key.shouldReturnData());
        DBRecordData data = record.getRecordData();
        assertTrue(data.columns().contains("id"));
        assertEquals(42L, data.value("id"));
    }

    /**
     * INSERT 数据跳过未求值的默认值表达式字段，保留真实数据字段
     */
    @Test
    public void recordDataSkipsUnresolvedDefaultExpressions() {
        JdbcColumn id = column("id", "BIGINT", Types.BIGINT, true);
        id.setAutoIncrement(true);
        id.setDefaultValue("nextval('seq_demo'::regclass)");
        JdbcColumn code = column("code", "VARCHAR", Types.VARCHAR, false);
        JdbcColumn createdAt = column("created_at", "TIMESTAMP", Types.TIMESTAMP, false);
        createdAt.setDefaultValue("CURRENT_TIMESTAMP");

        JdbcRecord record = new JdbcRecord(List.<DBColumn>of(id, code, createdAt));
        record.putValue(id, "nextval('seq_demo'::regclass)");
        record.putValue(code, "C1");
        record.putValue(createdAt, "CURRENT_TIMESTAMP");
        DBRecordData data = record.getRecordData();

        assertFalse("序列默认值主键不应写入 INSERT", data.columns().contains("id"));
        assertFalse("时间默认值表达式不应写入 INSERT", data.columns().contains("created_at"));
        assertTrue(data.columns().contains("code"));
        assertEquals("C1", data.value("code"));
    }

    /**
     * 序列默认值主键单元格为空时同样交由数据库生成主键
     */
    @Test
    public void recordDataSkipsNullSequenceDefaultPrimaryKey() {
        JdbcColumn id = column("id", "BIGINT", Types.BIGINT, true);
        id.setAutoIncrement(false);
        id.setDefaultValue("nextval('seq_demo'::regclass)");
        JdbcColumn code = column("code", "VARCHAR", Types.VARCHAR, false);
        JdbcRecord record = new JdbcRecord(List.<DBColumn>of(id, code));
        record.putValue(id, null);
        record.putValue(code, "C1");
        DBRecordData data = record.getRecordData();
        assertFalse("序列默认值主键为空时不应显式写入 NULL", data.columns().contains("id"));
        assertTrue(data.columns().contains("code"));
    }
}
