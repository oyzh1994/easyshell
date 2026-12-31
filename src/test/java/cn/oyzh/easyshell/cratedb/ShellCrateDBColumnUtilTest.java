package cn.oyzh.easyshell.cratedb;

import cn.oyzh.easyshell.util.cratedb.ShellCrateDBColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnBase;
import cn.oyzh.fx.db.util.DBNodeUtil;
import javafx.scene.paint.Color;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * CrateDB 字段类型工具测试。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellCrateDBColumnUtilTest {

    @Test
    public void normalizeDriverType() {
        assertEquals("SMALLINT", ShellCrateDBColumnUtil.normalizeDriverType("int2"));
        assertEquals("INTEGER", ShellCrateDBColumnUtil.normalizeDriverType("int4"));
        assertEquals("BIGINT", ShellCrateDBColumnUtil.normalizeDriverType("int8"));
        assertEquals("REAL", ShellCrateDBColumnUtil.normalizeDriverType("float4"));
        assertEquals("DOUBLE PRECISION", ShellCrateDBColumnUtil.normalizeDriverType("float8"));
        assertEquals("NUMERIC", ShellCrateDBColumnUtil.normalizeDriverType("numeric"));
        assertEquals("CHARACTER", ShellCrateDBColumnUtil.normalizeDriverType("bpchar"));
        assertEquals("VARCHAR", ShellCrateDBColumnUtil.normalizeDriverType("varchar"));
        assertEquals("BOOLEAN", ShellCrateDBColumnUtil.normalizeDriverType("bool"));
        assertEquals("DATE", ShellCrateDBColumnUtil.normalizeDriverType("date"));
        assertEquals("TIMESTAMP WITHOUT TIME ZONE", ShellCrateDBColumnUtil.normalizeDriverType("timestamp"));
        assertEquals("TIMESTAMP WITH TIME ZONE", ShellCrateDBColumnUtil.normalizeDriverType("timestamptz"));
        assertEquals("OBJECT", ShellCrateDBColumnUtil.normalizeDriverType("json"));
        assertEquals("GEO_POINT", ShellCrateDBColumnUtil.normalizeDriverType("point"));
        assertEquals("ARRAY(INTEGER)", ShellCrateDBColumnUtil.normalizeDriverType("_int4"));
        assertEquals("ARRAY(VARCHAR)", ShellCrateDBColumnUtil.normalizeDriverType("_varchar"));
    }

    @Test
    public void driverTypeBackground() {
        ShellCrateDBColumnUtil.init();
        assertEquals(Color.valueOf("#D7EED0"), background("int2"));
        assertEquals(Color.valueOf("#D7EED0"), background("int4"));
        assertEquals(Color.valueOf("#D7EED0"), background("int8"));
        assertEquals(Color.valueOf("#CDECFA"), background("float4"));
        assertEquals(Color.valueOf("#CDECFA"), background("float8"));
        assertEquals(Color.valueOf("#CDECFA"), background("numeric"));
        assertEquals(Color.valueOf("#A1C9D1"), background("bpchar"));
        assertEquals(Color.valueOf("#A1C9D1"), background("varchar"));
        assertEquals(Color.valueOf("#FAE1E4"), background("bool"));
        assertEquals(Color.valueOf("#F1E1F5"), background("date"));
        assertEquals(Color.valueOf("#F1E1F5"), background("timestamp"));
        assertEquals(Color.valueOf("#F1E1F5"), background("timestamptz"));
        assertEquals(Color.valueOf("#C9E4E8"), background("json"));
        assertEquals(Color.valueOf("#D4E8D0"), background("point"));
        assertEquals(Color.valueOf("#FDE5CF"), background("_int4"));
    }

    private static Color background(String driverType) {
        DBColumnBase column = new DBColumnBase(DBDialect.CRATEDB);
        column.setType(ShellCrateDBColumnUtil.normalizeDriverType(driverType));
        return DBNodeUtil.getNodeBackground(column);
    }
}
