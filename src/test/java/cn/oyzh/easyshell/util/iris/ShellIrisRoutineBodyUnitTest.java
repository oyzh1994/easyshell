package cn.oyzh.easyshell.util.iris;

import cn.oyzh.easyshell.iris.ShellIrisHelper;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * IRIS 存储过程/函数体归一化与批量 SQL 切分单元测试。
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisRoutineBodyUnitTest {

    @Test
    public void testNormalizeRoutineBodyNeverProducesEmptyOrCommentOnlyBlock() {
        assertEquals("BEGIN\n\tSELECT 1;\nEND", ShellIrisHelper.normalizeRoutineBody(null, true));
        assertEquals("BEGIN\n\tSELECT 1;\nEND", ShellIrisHelper.normalizeRoutineBody("", true));
        assertEquals("BEGIN\n\tSELECT 1;\nEND", ShellIrisHelper.normalizeRoutineBody("BEGIN\n\t\nEND\n", true));
        assertEquals("BEGIN\n\tSELECT 1;\nEND", ShellIrisHelper.normalizeRoutineBody("BEGIN\n\t-- comment only\nEND", true));
        assertEquals("BEGIN\n\tSELECT 1;\nEND", ShellIrisHelper.normalizeRoutineBody("/* block */ ;", true));
        assertEquals("BEGIN\n\tRETURN 0;\nEND", ShellIrisHelper.normalizeRoutineBody("", false));
        assertEquals("BEGIN\n\tINSERT INTO T VALUES (1);\nEND",
                ShellIrisHelper.normalizeRoutineBody("INSERT INTO T VALUES (1)", true));
        assertEquals("BEGIN\n\tSELECT 1;\nEND",
                ShellIrisHelper.normalizeRoutineBody("BEGIN\n\tSELECT 1;\nEND", true));
    }

    @Test
    public void testRoutineBodyFromMetadataBlankFallbackIsExecutable() {
        String body = ShellIrisHelper.routineBodyFromMetadata("", true);
        assertTrue(body.contains("SELECT 1;"));
        assertTrue(body.startsWith("BEGIN"));
        assertTrue(body.endsWith("END"));
    }

    @Test
    public void testSplitSqlBatchesKeepsCaseExpressionInsideRoutineIntact() {
        String ddl = "CREATE OR REPLACE PROCEDURE \"S\".\"P\" ()\nBEGIN\n"
                + "INSERT INTO T VALUES (CASE WHEN 1=1 THEN 2 ELSE 3 END);\n"
                + "INSERT INTO T VALUES (4);\nEND";
        List<String> batches = ShellIrisUtil.splitSqlBatches(ddl);
        assertEquals(1, batches.size());
        assertEquals(2, ShellIrisUtil.splitSqlBatches("SELECT 1; SELECT 2;").size());
        assertEquals(2, ShellIrisUtil.splitSqlBatches(
                "BEGIN SELECT 1; END; DROP PROCEDURE \"S\".\"P\"").size());
    }
}
