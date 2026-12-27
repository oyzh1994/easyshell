package cn.oyzh.easyshell.db2;

import org.junit.Test;

import java.sql.SQLWarning;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * DB2 DDL 警告提示文案测试。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class Db2DdlWarningMessageTest {

    @Test
    public void formatsDuplicateIndexDefinitionWarning() {
        SQLWarning warning = new SQLWarning(
                "DB2 SQL Warning: SQLCODE=605, SQLSTATE=01550, SQLERRMC=DEMO.index_1f6bf11, DRIVER=4.38.7",
                "01550", 605);
        String message = ShellDb2Client.db2DdlWarningMessage(warning);
        assertTrue(message, message.contains("DEMO.index_1f6bf11"));
        assertTrue(message, message.contains("SQL0605W"));
        assertFalse(message, message.contains("SqlWarning"));
        assertFalse("不应显示嵌套异常类名", message.contains("ShellException"));
    }
}
