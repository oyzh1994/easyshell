package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecord;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecordProperty;
import cn.oyzh.easyshell.data.postgresql.file.ShellPostgresqlDataImportHelper;
import cn.oyzh.fx.db.record.DBRecordData;
import org.junit.Test;

import java.util.List;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlDataUtil;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * PostgresqlGeneratedColumnTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-21
 */
public class PostgresqlGeneratedColumnTest {

    /**
     * 执行generated列IsReadonlyExcludedFrom记录数据处理
     */
    @Test
    public void generatedColumnIsReadonlyAndExcludedFromRecordData() {
        PostgresqlColumn text = column("c_text", 1);
        PostgresqlColumn upper = column("c_upper", 2);
        upper.setGenerated(true);
        DBColumns<PostgresqlColumn> columns = new DBColumns<>(List.of(text, upper));
        PostgresqlRecord record = new PostgresqlRecord(columns);
        record.putValue(text, "hello");
        PostgresqlRecordProperty property = record.putValue(upper, "HELLO");

        assertFalse(text.isGenerated());
        assertTrue(upper.isGenerated());
        assertTrue(property.isReadonly());
        assertFalse(upper.supportDefaultValue());

        DBRecordData recordData = record.getRecordData();
        assertTrue(recordData.columns().contains("c_text"));
        assertFalse(recordData.columns().contains("c_upper"));
    }

    /**
     * 复制PreservesGenerated列标志
     */
    @Test
    public void copyPreservesGeneratedColumnFlag() {
        PostgresqlColumn source = column("c_upper", 1);
        source.setGenerated(true);
        PostgresqlColumn target = new PostgresqlColumn();

        target.copy(source);

        assertTrue(target.isGenerated());
    }

    /**
     * 执行serializesJSON映射AsJSON文本处理
     */
    @Test
    public void serializesJsonMapAsJsonText() {
        java.util.Map<String, Object> json = new java.util.LinkedHashMap<>();
        json.put("id", 10);
        json.put("name", "row10");
        json.put("tags", List.of("a", "b"));

        String text = ShellPostgresqlDataUtil.toJsonText(json);

        assertTrue(text, text.contains("\"id\":10"));
        assertTrue(text, text.contains("\"name\":\"row10\""));
    }

    /**
     * 将converts字节数组转换为Bit文本Using列长度
     */
    @Test
    public void convertsByteArrayToBitTextUsingColumnLength() {
        PostgresqlColumn bit = column("c_bit", 1);
        bit.setType("BIT");
        bit.setSize(1);
        PostgresqlColumn varbit = column("c_varbit", 2);
        varbit.setType("BIT VARYING");
        varbit.setSize(4);

        String bitText = ShellPostgresqlDataUtil.toBitText(
                bit, new byte[]{1});
        String varbitText = ShellPostgresqlDataUtil.toBitText(
                varbit, new byte[]{10});

        assertTrue(bitText, bitText.equals("1"));
        assertTrue(varbitText, varbitText.equals("1010"));
    }

    /**
     * 将clipsBitOne文本转换为Declared长度
     */
    @Test
    public void clipsBitOneTextToDeclaredLength() {
        PostgresqlColumn bit = column("c_bit", 1);
        bit.setType("BIT");
        bit.setSize(1);

        String text = ShellPostgresqlDataUtil.toBitText(
                bit, "00000001");

        assertTrue(text, text.equals("1"));
    }

    /**
     * 执行keepsFixedBit长度InParameterCast处理
     */
    @Test
    public void keepsFixedBitLengthInParameterCast() {
        PostgresqlColumn bit = column("c_bit", 1);
        bit.setType("BIT");
        bit.setSize(8);

        assertEquals("?::BIT(8)", ShellPostgresqlClient.valuePlaceholder(bit));
    }

    /**
     * character(n) 的参数占位符必须补回长度，否则 PostgreSQL 按 character(1) 截断。
     */
    @Test
    public void keepsFixedCharacterLengthInParameterCast() {
        PostgresqlColumn character = column("c_char4", 1);
        character.setType("character");
        character.setSize(4);
        assertEquals("?::character(4)", ShellPostgresqlClient.valuePlaceholder(character));

        PostgresqlColumn upper = column("c_char_upper", 2);
        upper.setType("CHAR");
        upper.setSize(10);
        assertEquals("?::character(10)", ShellPostgresqlClient.valuePlaceholder(upper));
    }

    /**
     * character varying / text 不带长度时本身就是无限制，不应被补成 (n)。
     */
    @Test
    public void keepsVarcharParameterCastUnchanged() {
        PostgresqlColumn varchar = column("c_varchar", 1);
        varchar.setType("character varying");
        varchar.setSize(30);
        assertEquals("?::character varying", ShellPostgresqlClient.valuePlaceholder(varchar));
    }

    /**
     * 执行excludesGeneratedColumnsFromDump插入SQL处理
     */
    @Test
    public void excludesGeneratedColumnsFromDumpInsertSql() {
        PostgresqlColumn text = column("c_text", 1);
        PostgresqlColumn upper = column("c_upper", 2);
        upper.setGenerated(true);
        DBColumns<PostgresqlColumn> columns = new DBColumns<>(List.of(text, upper));
        PostgresqlRecord record = new PostgresqlRecord(columns);
        record.putValue(text, "demo");
        record.putValue(upper, "DEMO");

        List<String> sqlList = ShellPostgresqlDataImportHelper.toInsertSql(
                columns, List.of(record), "demo4");

        assertEquals(1, sqlList.size());
        assertTrue(sqlList.get(0), sqlList.get(0).contains("\"c_text\""));
        assertFalse(sqlList.get(0), sqlList.get(0).contains("\"c_upper\""));
    }

    /**
     * 获取列
     *
     * @param name 名称
     * @param position 位置
     * @return 处理结果
     */
    private static PostgresqlColumn column(String name, int position) {
        PostgresqlColumn column = new PostgresqlColumn();
        column.setName(name);
        column.setType("TEXT");
        column.setPosition(position);
        column.setSchema("demo");
        column.setTableName("dt_demo_text");
        return column;
    }
}
