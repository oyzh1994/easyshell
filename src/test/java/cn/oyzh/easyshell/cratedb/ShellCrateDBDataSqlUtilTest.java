package cn.oyzh.easyshell.cratedb;

import cn.oyzh.easyshell.data.cratedb.ShellCrateDBDataSqlUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnBase;
import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;

/**
 * CrateDB 数据 SQL 字面量测试。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellCrateDBDataSqlUtilTest {

    private static DBColumn column(String name, String type) {
        DBColumnBase column = new DBColumnBase(DBDialect.CRATEDB);
        column.setName(name);
        column.setType(type);
        return column;
    }

    @Test
    public void complexLiteralUsesCrateDbSyntax() {
        Map<String, Object> point = new LinkedHashMap<>();
        point.put("type", "Point");
        point.put("coordinates", List.of(1.0, 2.0));
        assertEquals("{\"type\" = 'Point', \"coordinates\" = [1.0, 2.0]}",
                ShellCrateDBDataSqlUtil.literal(point, column("gs", "GEO_SHAPE INDEX USING GEOHASH")));
        assertEquals("{\"type\" = 'Point', \"coordinates\" = [1.0, 2.0]}",
                ShellCrateDBDataSqlUtil.literal(point, column("obj", "OBJECT(DYNAMIC)")));
        assertEquals("{\"type\" = 'Point', \"coordinates\" = [1.0, 2.0]}",
                ShellCrateDBDataSqlUtil.literal("{\"type\":\"Point\",\"coordinates\":[1.0,2.0]}",
                        column("gs", "GEO_SHAPE INDEX USING GEOHASH")));
        assertEquals("'POINT (1.0 2.0)'",
                ShellCrateDBDataSqlUtil.literal("(1.0,2.0)", column("gp", "GEO_POINT")));
    }
}
