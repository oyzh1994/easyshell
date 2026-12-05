package cn.oyzh.easyshell.postgresql;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class PostgresqlFunctionDefinitionTest {

    /**
     * 执行removes默认值ReturnExpressionFor输出参数处理
     */
    @Test
    public void removesDefaultReturnExpressionForOutputParams() {
        String definition = """
                BEGIN
                    -- Routine body goes here...

                    RETURN '';
                END;
                """;

        assertEquals("""
                BEGIN
                    -- Routine body goes here...

                    RETURN;
                END;
                """, ShellPostgresqlHelper.normalizeFunctionBody(definition, true));
    }

    /**
     * 执行keepsCustom内容For输出参数处理
     */
    @Test
    public void keepsCustomBodyForOutputParams() {
        String definition = """
                BEGIN
                    c := 'value';
                    RETURN;
                END;
                """;

        assertEquals(definition, ShellPostgresqlHelper.normalizeFunctionBody(definition, true));
    }

    /**
     * 执行keepsReturnExpressionWithout输出参数处理
     */
    @Test
    public void keepsReturnExpressionWithoutOutputParams() {
        String definition = """
                BEGIN
                    -- Routine body goes here...

                    RETURN '';
                END;
                """;

        assertEquals(definition, ShellPostgresqlHelper.normalizeFunctionBody(definition, false));
    }
}
