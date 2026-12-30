package cn.oyzh.easyshell.util.iris;

import cn.oyzh.easyshell.iris.ShellIrisHelper;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.fx.db.DBDialect;
import org.junit.Test;

import java.time.LocalDate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * IRIS 时间值清洗与默认值归一化单元测试。
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisTemporalDefaultUnitTest {

    @Test
    public void testCleanDefaultValueMapsIrisInternalExpressions() {
        assertEquals("CURRENT_TIMESTAMP", ShellIrisHelper.cleanDefaultValue("##class(%Library.PosixTime).CurrentTimeStamp(0)", "TIMESTAMP"));
        assertEquals("CURRENT_TIMESTAMP", ShellIrisHelper.cleanDefaultValue("##class(%Library.PosixTime).CurrentTimeStamp(3)", "TIMESTAMP"));
        assertEquals("CURRENT_DATE", ShellIrisHelper.cleanDefaultValue("+$h", "DATE"));
        assertEquals("CURRENT_TIME", ShellIrisHelper.cleanDefaultValue("$p($h,\",\",2)", "TIME"));
        assertEquals("'2026-12-30'", ShellIrisHelper.cleanDefaultValue("67934", "DATE"));
        assertEquals("67934", ShellIrisHelper.cleanDefaultValue("67934", "TIMESTAMP"));
        assertEquals("'2026-12-30 12:34:56'", ShellIrisHelper.cleanDefaultValue("\"2026-12-30 12:34:56\"", "TIMESTAMP"));
        assertEquals("'12:34:56'", ShellIrisHelper.cleanDefaultValue("\"12:34:56\"", "TIME"));
        assertNull(ShellIrisHelper.cleanDefaultValue("$i(^||IRIS.##$default$User.Temporal.ID)", "INTEGER"));
        assertEquals("67934", ShellIrisHelper.cleanDefaultValue("67934", null));
    }

    @Test
    public void testDefaultValueSqlRemainsValidAfterCleaning() {
        assertEquals(" DEFAULT CURRENT_TIMESTAMP", ShellIrisHelper.defaultValueSql(column("TIMESTAMP", "CURRENT_TIMESTAMP")));
        assertEquals(" DEFAULT CURRENT_DATE", ShellIrisHelper.defaultValueSql(column("DATE", "CURRENT_DATE")));
        assertEquals(" DEFAULT CURRENT_TIME", ShellIrisHelper.defaultValueSql(column("TIME", "CURRENT_TIME")));
        assertEquals(" DEFAULT '2026-12-30'", ShellIrisHelper.defaultValueSql(column("DATE", "'2026-12-30'")));
        assertEquals(" DEFAULT '2026-12-30 12:34:56'", ShellIrisHelper.defaultValueSql(column("TIMESTAMP", "'2026-12-30 12:34:56'")));
    }

    @Test
    public void testCleanTemporalTextStripsOdbcEscapesAndQuotes() {
        assertEquals("2026-12-30 12:34:56", ShellIrisDataUtil.cleanTemporalText("{ts '2026-12-30 12:34:56'}"));
        assertEquals("2026-12-30", ShellIrisDataUtil.cleanTemporalText("{d '2026-12-30'}"));
        assertEquals("12:34:56", ShellIrisDataUtil.cleanTemporalText("{T '12:34:56'}"));
        assertEquals("2026-12-30 12:34:56", ShellIrisDataUtil.cleanTemporalText("'2026-12-30 12:34:56'"));
        assertEquals("2026-12-30", ShellIrisDataUtil.cleanTemporalText("  2026-12-30  "));
        assertEquals("", ShellIrisDataUtil.cleanTemporalText(null));
    }

    @Test
    public void testHorologDateAndDialectSanity() {
        assertEquals(LocalDate.of(2026, 12, 30), ShellIrisHelper.horologDate(67934L));
        assertNull(ShellIrisHelper.horologDate(0L));
        assertNull(ShellIrisHelper.horologDate(3000001L));
        assertEquals(DBDialect.IRIS, column("DATE", null).getDialect());
    }

    private static IrisColumn column(String type, Object defaultValue) {
        IrisColumn column = new IrisColumn();
        column.setType(type);
        column.setDefaultValue(defaultValue);
        return column;
    }
}
