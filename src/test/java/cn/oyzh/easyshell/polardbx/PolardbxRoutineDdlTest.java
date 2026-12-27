package cn.oyzh.easyshell.polardbx;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * 过程/函数 DDL 去掉库限定名的单元测试。
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class PolardbxRoutineDdlTest {

    @Test
    public void stripsQualifiedProcedureNameFromPolardbxDdl() {
        String ddl = "CREATE PROCEDURE `demo`.`sp_noop` ()\nSELECT 1";
        String expected = "CREATE PROCEDURE `sp_noop` ()\nSELECT 1";
        assertEquals(expected, ShellPolardbxHelper.unqualifyRoutineDdl(ddl));
    }

    @Test
    public void stripsQualifiedFunctionNameWithDefiner() {
        String ddl = "CREATE DEFINER=`root`@`%` FUNCTION `demo`.`fn_add`(a INT, b INT)\n"
                + "RETURNS INT\nRETURN a + b";
        String expected = "CREATE DEFINER=`root`@`%` FUNCTION `fn_add`(a INT, b INT)\n"
                + "RETURNS INT\nRETURN a + b";
        assertEquals(expected, ShellPolardbxHelper.unqualifyRoutineDdl(ddl));
    }

    @Test
    public void stripsMultilinePolardbxFunctionDdl() {
        String ddl = "CREATE FUNCTION `demo`.`fn_add` (\n\ta INT, \n\tb INT\n)\nRETURNS INT\nRETURN a + b";
        String expected = "CREATE FUNCTION `fn_add` (\n\ta INT, \n\tb INT\n)\nRETURNS INT\nRETURN a + b";
        assertEquals(expected, ShellPolardbxHelper.unqualifyRoutineDdl(ddl));
    }

    @Test
    public void keepsUnqualifiedMySqlDdlUnchanged() {
        String ddl = "CREATE PROCEDURE `p_echo`(IN x INT)\nBEGIN SELECT x; END";
        assertEquals(ddl, ShellPolardbxHelper.unqualifyRoutineDdl(ddl));
    }

    @Test
    public void onlyStripsRoutineNameNotBodyReferences() {
        String ddl = "CREATE PROCEDURE `demo`.`sp_x`()\nBEGIN UPDATE `demo`.`object_test` SET `status` = 'NEW'; END";
        String expected = "CREATE PROCEDURE `sp_x`()\nBEGIN UPDATE `demo`.`object_test` SET `status` = 'NEW'; END";
        assertEquals(expected, ShellPolardbxHelper.unqualifyRoutineDdl(ddl));
    }

    @Test
    public void stripsUnquotedQualifiedNameIgnoringCase() {
        String ddl = "create procedure demo.sp_x() select 1";
        assertEquals("create procedure sp_x() select 1", ShellPolardbxHelper.unqualifyRoutineDdl(ddl));
    }

    @Test
    public void blankDdlReturnedAsIs() {
        assertNull(ShellPolardbxHelper.unqualifyRoutineDdl(null));
        assertEquals("", ShellPolardbxHelper.unqualifyRoutineDdl(""));
    }

    @Test
    public void sameRoutineDdlIgnoresDatabaseQualifier() {
        String demoDdl = "CREATE FUNCTION `demo`.`fn_add`(a INT, b INT)\nRETURNS INT\nRETURN a + b";
        String testDdl = "CREATE FUNCTION `test`.`fn_add`(a INT, b INT)\nRETURNS INT\nRETURN a + b";
        assertEquals(true, ShellPolardbxHelper.sameRoutineDdl(demoDdl, testDdl));
    }

    @Test
    public void sameRoutineDdlDetectsDifferentBody() {
        String ddl1 = "CREATE FUNCTION `demo`.`fn_add`(a INT, b INT)\nRETURNS INT\nRETURN a + b";
        String ddl2 = "CREATE FUNCTION `test`.`fn_add`(a INT, b INT)\nRETURNS INT\nRETURN a - b";
        assertEquals(false, ShellPolardbxHelper.sameRoutineDdl(ddl1, ddl2));
        assertEquals(false, ShellPolardbxHelper.sameRoutineDdl(ddl1, null));
    }
}