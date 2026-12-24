package cn.oyzh.easyshell.util.db;

import cn.oyzh.fx.db.DBDialect;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * 存储例程参数模式选项测试。
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class ShellDBParamModeUtilTest {

    @Test
    public void mysqlAndMariadbProceduresSupportOut() {
        assertEquals(List.of("IN", "OUT", "INOUT"),
                ShellDBParamModeUtil.items(DBDialect.MYSQL, false, false));
        assertEquals(List.of("IN", "OUT", "INOUT"),
                ShellDBParamModeUtil.items(DBDialect.MARIADB, false, false));
    }

    @Test
    public void mysqlAndMariadbFunctionsOnlySupportIn() {
        assertEquals(List.of("IN"), ShellDBParamModeUtil.items(DBDialect.MYSQL, true, true));
        assertEquals(List.of("IN"), ShellDBParamModeUtil.items(DBDialect.MARIADB, true, true));
    }

    @Test
    public void postgresqlAndKingbaseProceduresOnlySupportInAndInout() {
        assertEquals(List.of("IN", "INOUT"),
                ShellDBParamModeUtil.items(DBDialect.POSTGRESQL, false, false));
        assertEquals(List.of("IN", "INOUT"),
                ShellDBParamModeUtil.items(DBDialect.KINGBASE, false, false));
    }

    @Test
    public void postgresqlAndKingbaseFunctionsSupportOut() {
        assertEquals(List.of("IN", "OUT", "INOUT"),
                ShellDBParamModeUtil.items(DBDialect.POSTGRESQL, true, false));
        assertEquals(List.of("IN", "OUT", "INOUT"),
                ShellDBParamModeUtil.items(DBDialect.KINGBASE, true, false));
    }

    @Test
    public void normalizeUnsupportedProcedureOutToInout() {
        assertEquals("INOUT",
                ShellDBParamModeUtil.normalizeProcedureMode(DBDialect.KINGBASE, "OUT"));
        assertEquals("INOUT",
                ShellDBParamModeUtil.normalizeProcedureMode(DBDialect.POSTGRESQL, " out "));
        assertEquals("INOUT",
                ShellDBParamModeUtil.normalizeProcedureMode(DBDialect.KINGBASE, "IN OUT"));
        assertEquals("IN",
                ShellDBParamModeUtil.normalizeProcedureMode(DBDialect.KINGBASE, "IN"));
    }

    @Test
    public void otherDialectsKeepExistingModes() {
        assertEquals(List.of("IN", "OUT"),
                ShellDBParamModeUtil.items(DBDialect.SQLSERVER, false, false));
        assertEquals(List.of("IN"),
                ShellDBParamModeUtil.items(DBDialect.SQLSERVER, true, true));
        assertEquals(List.of("IN", "OUT", "IN/OUT"),
                ShellDBParamModeUtil.items(DBDialect.ORACLE, false, false));
        assertEquals(List.of("IN", "OUT", "IN/OUT"),
                ShellDBParamModeUtil.items(null, false, false));
    }
}
