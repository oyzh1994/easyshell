package cn.oyzh.easyshell.cratedb;

import cn.oyzh.easyshell.cratedb.object.CrateDBColumn;
import cn.oyzh.easyshell.util.cratedb.ShellCrateDBColumnUtil;
import cn.oyzh.fx.db.util.DBNodeUtil;
import javafx.scene.paint.Color;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * CrateDB 字段类型能力测试。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class CrateDBColumnTest {

    @Test
    public void numericTypesRecognizedAsNumbers() {
        ShellCrateDBColumnUtil.init();

        CrateDBColumn byteColumn = column("BYTE");
        assertTrue("BYTE 应识别为整数", byteColumn.supportInteger());
        assertFalse("BYTE 不应识别为字符串", byteColumn.supportString());
        assertEquals(Color.valueOf("#D7EED0"), DBNodeUtil.getNodeBackground(byteColumn));

        CrateDBColumn smallintColumn = column("SMALLINT");
        assertTrue("SMALLINT 应识别为整数", smallintColumn.supportInteger());
        assertFalse("SMALLINT 不应识别为字符串", smallintColumn.supportString());

        CrateDBColumn bigintColumn = column("BIGINT");
        assertTrue("BIGINT 应识别为整数", bigintColumn.supportInteger());
        assertTrue("BIGINT 应识别为长整数", bigintColumn.supportBigInteger());
        assertFalse("BIGINT 不应识别为字符串", bigintColumn.supportString());

        for (String type : new String[]{"REAL", "DOUBLE PRECISION", "NUMERIC(18, 6)", "NUMERIC(18, 6)(18)"}) {
            CrateDBColumn column = column(type);
            assertTrue(type + " 应识别为小数", column.supportDigits());
            assertFalse(type + " 不应识别为字符串", column.supportString());
            assertEquals(type + " 背景色应为小数值颜色",
                    Color.valueOf("#CDECFA"), DBNodeUtil.getNodeBackground(column));
        }
    }

    private static CrateDBColumn column(String type) {
        CrateDBColumn column = new CrateDBColumn("c");
        column.setType(type);
        return column;
    }
}
