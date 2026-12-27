package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.generator.function.DamengFunctionAlertSqlGenerator;
import cn.oyzh.easyshell.dameng.object.DamengFunction;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import org.junit.Test;

import java.lang.reflect.Method;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import cn.oyzh.fx.db.generator.DBFunctionAlertSqlGenerator;

/**
 * 达梦例程体提取回归测试。
 *
 * <p>用户日志：设计页保存函数时生成
 * {@code ... AS\nCREATE OR REPLACE FUNCTION fn_label...}，达梦报「CREATE 附近语法分析出错」。
 * 根因是 {@code DBMS_METADATA} 对行尾 AS 版式的 DDL 无法被旧正则匹配，
 * 导致整条 CREATE 语句被当成函数体。本测试覆盖行尾 AS、独占一行 AS、IS 及引号/注释干扰。</p>
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class DamengRoutineBodyTest {

    @Test
    public void inlineAsSeparator() throws Exception {
        String ddl = """
                CREATE OR REPLACE FUNCTION fn_label(a VARCHAR(32)) RETURN VARCHAR(32) AS BEGIN     RETURN UPPER(a); END;
                """;
        assertEquals("BEGIN     RETURN UPPER(a); END;", routineBody(ddl));
    }

    @Test
    public void standaloneAsSeparator() throws Exception {
        String ddl = """
                CREATE OR REPLACE  FUNCTION "test"."func1" (
                )
                RETURN CHAR
                AS
                BEGIN
                    -- Routine body goes here...

                    RETURN 0;
                END;
                """;
        String body = routineBody(ddl);
        assertEquals("BEGIN\n    -- Routine body goes here...\n\n    RETURN 0;\nEND;", body);
    }

    @Test
    public void inlineIsSeparator() throws Exception {
        String ddl = "CREATE OR REPLACE FUNCTION f RETURN INT IS\nBEGIN\n RETURN 1;\nEND;";
        assertEquals("BEGIN\n RETURN 1;\nEND;", routineBody(ddl));
    }

    @Test
    public void skipsQuotedAndCommentedKeywords() throws Exception {
        String ddl = """
                CREATE OR REPLACE FUNCTION "AS" (
                    p_is VARCHAR(32) DEFAULT 'IS')
                RETURN INT /* AS */
                AS
                BEGIN
                    RETURN 1;
                END;
                """;
        String body = routineBody(ddl);
        assertFalse(body, body.contains("CREATE"));
        assertEquals("BEGIN\n    RETURN 1;\nEND;", body);
    }

    @Test
    public void generatedAlertSqlHasOnlyOneCreate() throws Exception {
        String ddl = """
                CREATE OR REPLACE FUNCTION "DEMO"."FN_LABEL" ("A" IN VARCHAR(32), "b" OUT INT, "c" IN OUT INT)
                RETURN VARCHAR(32) AS
                BEGIN
                    RETURN UPPER("A");
                END;
                """;
        DamengFunction function = new DamengFunction();
        function.setSchema("DEMO");
        function.setName("FN_LABEL");
        function.setDefinition(routineBody(ddl));
        function.setSecurityType("DEFINER");

        DBFunctionAlertParam<DamengFunction> param = new DBFunctionAlertParam<>(null, "DEMO");
        param.setSchema("DEMO");
        param.setFunction(function);
        String sql = DBFunctionAlertSqlGenerator.generateSqlSingle(param, DamengFunctionAlertSqlGenerator.class);

        assertFalse(sql, sql.contains("AS\nCREATE"));
        assertEquals("生成 SQL 只能有一处 CREATE", 1, countIgnoreCase(sql, "CREATE OR REPLACE FUNCTION"));
    }

    private static String routineBody(String ddl) throws Exception {
        Method method = ShellDamengClient.class.getDeclaredMethod("routineBody", String.class);
        method.setAccessible(true);
        return (String) method.invoke(null, ddl);
    }

    private static int countIgnoreCase(String text, String pattern) {
        String lower = text.toLowerCase();
        String target = pattern.toLowerCase();
        int count = 0;
        int index = 0;
        while ((index = lower.indexOf(target, index)) >= 0) {
            count++;
            index += target.length();
        }
        return count;
    }
}
