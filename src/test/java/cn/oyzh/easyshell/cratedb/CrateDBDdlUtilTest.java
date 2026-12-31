package cn.oyzh.easyshell.cratedb;

import cn.oyzh.easyshell.cratedb.generator.CrateDBDdlUtil;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

/**
 * CrateDB DDL 工具测试。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class CrateDBDdlUtilTest {

    @Test
    public void objectColumnTypeKeepsSingleLine() {
        String ddl = """
                CREATE TABLE IF NOT EXISTS "demo"."object_test" (
                   "id" INTEGER NOT NULL,
                   "metadata" OBJECT(DYNAMIC) AS (
                      "level" BIGINT,
                      "label" TEXT,
                      "note" TEXT,
                      "empty" BOOLEAN
                   ),
                   "created_at" TIMESTAMP WITH TIME ZONE DEFAULT current_timestamp,
                   PRIMARY KEY ("id")
                )""";
        String type = CrateDBDdlUtil.parseColumns(ddl).get("metadata").type();
        assertFalse("字段类型不能包含换行符", type.contains("\n"));
        assertEquals("OBJECT(DYNAMIC) AS ( \"level\" BIGINT, \"label\" TEXT, \"note\" TEXT, \"empty\" BOOLEAN )", type);
    }
}
