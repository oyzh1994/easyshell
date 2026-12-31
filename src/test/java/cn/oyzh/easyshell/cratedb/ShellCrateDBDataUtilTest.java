package cn.oyzh.easyshell.cratedb;

import cn.oyzh.easyshell.util.cratedb.ShellCrateDBDataUtil;
import org.junit.Test;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * CrateDB 数据值转换测试。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellCrateDBDataUtilTest {

    @Test
    public void dateValueConvertsByColumnType() {
        Date date = Date.from(LocalDateTime.of(2026, 8, 1, 12, 0).atZone(ZoneId.systemDefault()).toInstant());

        Object timestamptz = ShellCrateDBDataUtil.toJdbcValue(date, "TIMESTAMP WITH TIME ZONE");
        assertTrue(timestamptz instanceof Timestamp);
        assertEquals(date.getTime(), ((Timestamp) timestamptz).getTime());

        Object timestamp = ShellCrateDBDataUtil.toJdbcValue(date, "TIMESTAMP WITHOUT TIME ZONE");
        assertTrue(timestamp instanceof LocalDateTime);
        assertEquals(LocalDateTime.of(2026, 8, 1, 12, 0), timestamp);

        Object localDate = ShellCrateDBDataUtil.toJdbcValue(date, "DATE");
        assertTrue(localDate instanceof LocalDate);
        assertEquals(LocalDate.of(2026, 8, 1), localDate);

        assertTrue(ShellCrateDBDataUtil.toJdbcValue(date) instanceof Timestamp);
    }

    @Test
    public void timestampValueKeepsWallTimeForTimestampWithoutTimeZone() {
        Timestamp timestamp = Timestamp.valueOf("2026-08-01 12:30:00");
        Object value = ShellCrateDBDataUtil.toJdbcValue(timestamp, "TIMESTAMP WITHOUT TIME ZONE");
        assertTrue(value instanceof LocalDateTime);
        assertEquals(LocalDateTime.of(2026, 8, 1, 12, 30), value);
        assertTrue(ShellCrateDBDataUtil.toJdbcValue(timestamp, "DATE") instanceof LocalDate);
    }

    @Test
    public void geoPointTextConvertsToWkt() {
        assertEquals("POINT (1.0 2.0)", ShellCrateDBDataUtil.toJdbcValue("(1.0,2.0)", "GEO_POINT"));
        assertEquals("POINT (3.5 4.5)", ShellCrateDBDataUtil.toJdbcValue("(3.5, 4.5)", "GEO_POINT"));
        assertEquals("POINT (5.0 6.0)", ShellCrateDBDataUtil.toJdbcValue("[5.0, 6.0]", "GEO_POINT"));
        assertEquals("POINT (7 8)", ShellCrateDBDataUtil.toJdbcValue("POINT (7 8)", "GEO_POINT"));
        assertEquals("(1.0,2.0)", ShellCrateDBDataUtil.toJdbcValue("(1.0,2.0)", "VARCHAR"));
    }
}
