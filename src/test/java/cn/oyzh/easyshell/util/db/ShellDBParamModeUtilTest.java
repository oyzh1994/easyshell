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
        assertEquals(List.of("IN", "OUT", "INOUT"), ShellDBParamModeUtil.items(DBDialect.MYSQL, false));
        assertEquals(List.of("IN", "OUT", "INOUT"), ShellDBParamModeUtil.items(DBDialect.MARIADB, false));
    }

    @Test
    public void mysqlAndMariadbFunctionsOnlySupportIn() {
        assertEquals(List.of("IN"), ShellDBParamModeUtil.items(DBDialect.MYSQL, true));
        assertEquals(List.of("IN"), ShellDBParamModeUtil.items(DBDialect.MARIADB, true));
    }

    @Test
    public void postgresqlProceduresSupportOut() {
        assertEquals(List.of("IN", "OUT", "INOUT"), ShellDBParamModeUtil.items(DBDialect.POSTGRESQL, false));
    }

    @Test
    public void otherDialectsKeepExistingModes() {
        assertEquals(List.of("IN", "OUT"), ShellDBParamModeUtil.items(DBDialect.SQLSERVER, false));
        assertEquals(List.of("IN"), ShellDBParamModeUtil.items(DBDialect.SQLSERVER, true));
        assertEquals(List.of("IN", "OUT", "IN/OUT"), ShellDBParamModeUtil.items(DBDialect.ORACLE, false));
        assertEquals(List.of("IN", "OUT", "IN/OUT"), ShellDBParamModeUtil.items(null, false));
    }
}
