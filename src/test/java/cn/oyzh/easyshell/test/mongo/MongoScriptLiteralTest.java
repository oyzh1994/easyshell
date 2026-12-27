package cn.oyzh.easyshell.test.mongo;

import cn.oyzh.easyshell.util.mongo.ShellMongoDataUtil;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Mongo JavaScript 字面量测试。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class MongoScriptLiteralTest {

    /**
     * 执行escapesMultiline代码ForScriptLiteral处理
     */
    @Test
    public void escapesMultilineCodeForScriptLiteral() {
        String script = ShellMongoDataUtil.toCodeScript(
                "function func(){\n    return 'value';\n}");

        assertEquals("Code('function func(){\\n    return \\'value\\';\\n}')", script);
    }

    /**
     * 执行escapesJavaScript行Separators处理
     */
    @Test
    public void escapesJavaScriptLineSeparators() {
        String script = ShellMongoDataUtil.toCodeScript("function func(){\u2028}");

        assertEquals("Code('function func(){\\u2028}')", script);
    }
}
