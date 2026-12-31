package cn.oyzh.easyshell.hsqldb;

import cn.oyzh.easyshell.data.hsqldb.file.ShellHsqldbDataFormatter;
import cn.oyzh.easyshell.hsqldb.generator.record.HsqldbRecordSqlGenerator;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRecord;
import cn.oyzh.easyshell.util.hsqldb.ShellHsqldbDataUtil;
import cn.oyzh.fx.db.record.DBRecordData;
import org.junit.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Hsqldb 记录写入绑定值测试。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellHsqldbRecordValueTest {

    @Test
    public void normalizesRecordBindingValues() {
        HsqldbColumn timestamp = column("ts", "TIMESTAMP");
        HsqldbColumn date = column("d", "DATE");
        HsqldbColumn integer = column("i", "INTEGER");
        HsqldbColumn bool = column("b", "BOOLEAN");
        assertNull(ShellHsqldbDataUtil.jdbcValue(timestamp, ""));
        assertNull(ShellHsqldbDataUtil.jdbcValue(timestamp, "   "));
        assertEquals("2026-12-31", ShellHsqldbDataUtil.jdbcValue(date, "2026-12-31 12:34:56"));
        assertEquals(5L, ShellHsqldbDataUtil.jdbcValue(integer, " 5 "));
        assertEquals(Boolean.TRUE, ShellHsqldbDataUtil.jdbcValue(bool, "1"));
    }

    @Test
    public void skipsUnresolvedDefaultExpressionOnInsert() {
        HsqldbColumn timestamp = column("ts", "TIMESTAMP");
        timestamp.setDefaultValue("CURRENT_TIMESTAMP");
        HsqldbRecord record = new HsqldbRecord(List.of(timestamp));
        record.putValue(timestamp, "CURRENT_TIMESTAMP");
        DBRecordData data = record.getRecordData();
        assertTrue(data.isEmpty());
    }

    @Test
    public void formatsUuidLiteralsAsQuotedStrings() {
        HsqldbColumn uuid = column("U", "UUID");
        UUID value = UUID.fromString("00000000-0000-0000-0000-000000000000");
        assertEquals("INSERT INTO \"T\" (\"U\") VALUES ('00000000-0000-0000-0000-000000000000');",
                HsqldbRecordSqlGenerator.insertWithTypes("T", List.of(uuid), Map.of("U", value)));
        assertEquals("'00000000-0000-0000-0000-000000000000'",
                new ShellHsqldbDataFormatter().parameterizedSql(uuid, value, null));
    }

    private HsqldbColumn column(String name, String type) {
        HsqldbColumn column = new HsqldbColumn(name);
        column.setType(type);
        return column;
    }
}
